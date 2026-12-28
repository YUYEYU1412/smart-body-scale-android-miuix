package com.example.dianzicheng.data.sync

import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.Headers
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import kotlin.random.Random

/**
 * 小米账号有状态登录会话（移植自 better-mi-fitness-sync，MIT）。
 *
 * 完整支持小米的验证码交互：
 * - 图形验证码：login → CaptchaRequired → refreshCaptcha / submitCaptcha
 * - 短信/邮箱 OTP：login → OtpRequired（自动发码）→ resendOtp / verifyOtp
 *
 * 所有步骤复用同一个 [OkHttpClient] + [MemoryCookieJar]，验证码 ick、
 * identity_session、step1Token、设备信任都绑定在这个会话上，绝不中途重建。
 *
 * 行为与源项目逐项对齐，以下几点是关键：
 * - 客户端 followRedirects=false（重定向由业务手动 hop），与 Ktor 配置一致
 * - CookieJar 按 url 匹配过滤（对应 Ktor AcceptAllCookiesStorage 的 matches 语义）
 * - 身份验证/验证码页面使用设备 locale（国内手机发中文短信，而不是英文）
 * - OTP 校验通过后：follow location → loginStep2 绑定设备 → 重走密码登录 → passToken 刷新
 */
internal class MiFitnessAuth(initialDeviceId: String = "") {

    companion object {
        private const val SID = "miothealth"
        private const val USER_AGENT = "APP/com.xiaomi.miwatch.pro APPV/3.49.1 " +
            "iosPassportSDK/4.2.64 iOS/18.7.8 MK/aVBob25lMTQsMw== " +
            "DEVT/aVBob25l DEVS/aU9T BRA/QXBwbGU= L/en_US miHSTS"
        private const val DEFAULT_CALLBACK = "https://sts-hlth.io.mi.com/healthapp/sts"
        private val DEVICE_LOCALE: String = normalizeLocaleTag(Locale.getDefault().toLanguageTag())

        fun generateDeviceId(): String = "wb_" + buildString(32) {
            repeat(32) { append("0123456789abcdef"[Random.nextInt(16)]) }
        }

        fun resolveRegion(code: String): String = when (code.uppercase()) {
            "CN" -> "cn"
            "IN" -> "i2"
            "RU" -> "ru"
            "US", "BR", "CA", "MX" -> "us"
            "DE", "GB", "FR", "IT", "ES", "NL", "PL", "SE", "NO", "DK", "FI", "AT", "CH", "BE" -> "de"
            else -> "sg"
        }

        /** 设备语言标签 → 小米 identity 页面的 `language_REGION` 格式（如 zh_CN）。 */
        private fun normalizeLocaleTag(raw: String): String {
            val parts = raw.replace('-', '_').split('_').filter { it.isNotBlank() }
            if (parts.isEmpty()) return "en_US"
            val language = parts[0].lowercase()
            val region = parts.drop(1).firstOrNull { it.length == 2 }?.uppercase()
            return if (region == null) language else "${language}_$region"
        }
    }

    /**
     * 内存 CookieJar，语义对齐 Ktor 的 AcceptAllCookiesStorage：
     * - loadForRequest 只返回对当前 url 生效（domain/path 匹配）且未过期的 cookie
     * - saveFromResponse 同名且对当前 url 生效的旧 cookie 被覆盖
     */
    private class MemoryCookieJar : CookieJar {
        private val cookies = mutableListOf<Cookie>()

        override fun saveFromResponse(url: HttpUrl, list: List<Cookie>) {
            for (c in list) {
                if (c.value.isBlank() || c.value.equals("expired", true) || c.value == "-") continue
                cookies.removeAll { it.name == c.name && it.matches(url) }
                cookies.add(c)
            }
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            val now = System.currentTimeMillis()
            return cookies.filter {
                (it.expiresAt > now || it.expiresAt == Long.MAX_VALUE) && it.matches(url)
            }
        }
    }

    private var jar = MemoryCookieJar()
    private var client = buildClient(jar)
    private var deviceId = initialDeviceId.ifBlank { generateDeviceId() }
    private var account = ""
    private var password = ""
    private var meta = MetaTriplet("", "?sid=$SID&_json=true", DEFAULT_CALLBACK)
    private var captchaUrl = ""
    private var notificationUrl = ""
    private var otpChannel = OtpChannel.Email
    private var sessionWarmed = false
    private var cachedChannels: List<OtpChannel>? = null
    /** 当前图形验证码是否属于「发 OTP 前」的门禁，用于提交后回到 OTP 流程。 */
    private var captchaForOtpSend = false

    private data class MetaTriplet(val sign: String, val qs: String, val callback: String)

    enum class OtpChannel(val flag: Int, val sendPath: String, val verifyPath: String) {
        Phone(4, "sendPhoneTicket", "verifyPhone"),
        Email(8, "sendEmailTicket", "verifyEmail"),
    }

    sealed interface LoginOutcome {
        data class Success(val credentials: MiFitCredentials) : LoginOutcome
        /** 图形验证码：显示 [imageBytes]，用户输入后调 [submitCaptcha]。 */
        data class CaptchaRequired(val imageBytes: ByteArray, val ick: String, val message: String) : LoginOutcome
        /** 短信/邮箱验证码：已自动发送，用户输入后调 [verifyOtp]。 */
        data class OtpRequired(val maskedTarget: String, val channel: OtpChannel, val message: String) : LoginOutcome
        data class Failure(val message: String) : LoginOutcome
    }

    /** 使用稳定的设备标识（与源项目 ensureDeviceId 一致，可减少小米二次验证）。 */
    fun setDeviceId(id: String) {
        if (id.isNotBlank()) deviceId = id
    }

    private fun buildClient(cookieJar: CookieJar): OkHttpClient =
        OkHttpClient.Builder()
            .cookieJar(cookieJar)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()

    private fun resetSession() {
        close()
        jar = MemoryCookieJar()
        client = buildClient(jar)
        sessionWarmed = false
        cachedChannels = null
        captchaUrl = ""
        notificationUrl = ""
        captchaForOtpSend = false
        otpChannel = OtpChannel.Email
        meta = MetaTriplet("", "?sid=$SID&_json=true", DEFAULT_CALLBACK)
    }

    fun close() {
        runCatching { client.dispatcher.executorService.shutdown() }
    }

    // ── 第一步：账号密码登录 ──────────────────────────────────────────────────

    /** 账号密码登录。可能直接成功，或要求图形验证码 / 短信验证码。 */
    fun login(emailInput: String, passwordInput: String): LoginOutcome {
        resetSession()
        account = emailInput.trim()
        password = passwordInput
        seedDeviceCookie()
        return try {
            val m = fetchMeta() ?: return LoginOutcome.Failure("无法连接小米账号服务器，请检查网络")
            meta = m
            routeAuthResponse(postPassword())
        } catch (e: Exception) {
            LoginOutcome.Failure("登录异常：${e.message}")
        }
    }

    /** GET serviceLogin 拿三元组；字段缺失时与源项目一样回退到合成值。 */
    private fun fetchMeta(): MetaTriplet? {
        val body = get("https://account.xiaomi.com/pass/serviceLogin?sid=$SID&_json=true")
            ?: return null
        val m = runCatching { JSONObject(strip(body)) }.getOrNull()
        val sign = m?.jStr("_sign").orEmpty()
        val qs = m?.jStr("qs").orEmpty().ifBlank { "?sid=$SID&_json=true" }
        val callback = m?.jStr("callback").orEmpty().ifBlank { DEFAULT_CALLBACK }
        return MetaTriplet(sign, qs, callback)
    }

    private fun postPassword(captCode: String = "", ick: String = ""): JSONObject {
        if (ick.isNotBlank()) seedIckCookie(ick)
        val form = FormBody.Builder()
            .add("sid", SID)
            .add("hash", MiFitnessCrypto.hashPassword(password))
            .apply { if (captCode.isNotBlank()) add("captCode", captCode) }
            .add("callback", meta.callback)
            .add("qs", meta.qs)
            .add("user", account)
            .add("_json", "true")
            .apply { if (meta.sign.isNotEmpty()) add("_sign", meta.sign) }
            .add("_locale", "en")
            .build()
        val str = post("https://account.xiaomi.com/pass/serviceLoginAuth2", form)
            ?: throw Exception("无法连接小米账号服务器")
        return JSONObject(strip(str))
    }

    private fun routeAuthResponse(auth: JSONObject, allowSendOtp: Boolean = true): LoginOutcome {
        val code = auth.optInt("code", -1)
        if (code != 0) {
            val desc = auth.jStr("desc").ifBlank { auth.jStr("description").ifBlank { "登录失败" } }
            val path = auth.jStr("captchaUrl").takeIf { it.isNotBlank() && !it.equals("null", true) }.orEmpty()
            if (path.isNotBlank() && (code == 87001 || code == 70016)) {
                captchaForOtpSend = false
                captchaUrl = absCaptchaUrl(path)
                val img = fetchCaptchaImageRaw(captchaUrl)
                return if (img != null) {
                    LoginOutcome.CaptchaRequired(img.first, img.second, "请输入图形验证码")
                } else {
                    LoginOutcome.Failure("获取图形验证码失败：$desc")
                }
            }
            return LoginOutcome.Failure(when (code) {
                70016, 22003 -> "账号或密码错误"
                70022 -> "操作过于频繁，请稍后再试"
                else -> "小米登录失败：$desc（code=$code）"
            })
        }
        val securityStatus = auth.optInt("securityStatus", 0)
        val notification = auth.jStr("notificationUrl")
        if (securityStatus != 0 || notification.isNotBlank()) {
            notificationUrl = absUrl(notification)
            if (!allowSendOtp) return LoginOutcome.Failure("需要安全验证")
            return enterOtpChallenge()
        }
        return finishWithLocation(auth)
    }

    // ── 图形验证码 ────────────────────────────────────────────────────────────

    private fun fetchCaptchaImageRaw(path: String): Pair<ByteArray, String>? {
        var url = absCaptchaUrl(path)
        var ick = ""
        repeat(6) { hop ->
            val req = Request.Builder().url(url).header("User-Agent", USER_AGENT).get().build()
            client.newCall(req).execute().use { resp ->
                setCookieValue(resp.headers("Set-Cookie"), "ick")?.let { ick = it }
                resp.header("ick")?.takeIf { it.isNotBlank() }?.let { ick = it }
                val loc = resp.header("Location")
                if (resp.code in 300..399 && !loc.isNullOrBlank() && hop < 5) {
                    url = absCaptchaUrl(loc)
                    return@use
                }
                val bytes = resp.body?.bytes() ?: ByteArray(0)
                if (bytes.isEmpty()) return null
                if (ick.isBlank()) ick = findCookie("ick") ?: ""
                return bytes to ick
            }
        }
        return null
    }

    fun refreshCaptcha(): LoginOutcome {
        if (captchaUrl.isBlank()) return LoginOutcome.Failure("验证码会话已失效，请重新登录")
        val img = fetchCaptchaImageRaw(captchaUrl) ?: return LoginOutcome.Failure("获取验证码失败，请重试")
        return LoginOutcome.CaptchaRequired(img.first, img.second, "请输入图形验证码")
    }

    fun submitCaptcha(code: String, ick: String): LoginOutcome {
        if (code.isBlank()) return LoginOutcome.Failure("请输入图形验证码")
        if (captchaForOtpSend) {
            // 发 OTP 前的图形验证码：带 ick 重试发送，成功则进入 OTP 输入
            return when (val sent = sendOtp(otpChannel, icode = code.trim(), ick = ick)) {
                is SendResult.Sent -> LoginOutcome.OtpRequired(
                    inferMaskedTarget(account), otpChannel, "验证码已发送至 ${inferMaskedTarget(account)}"
                )
                is SendResult.CaptchaRequired -> {
                    val img = fetchCaptchaImageRaw(sent.captchaUrl)
                    if (img != null) LoginOutcome.CaptchaRequired(img.first, img.second, "验证码不正确，请重新输入")
                    else LoginOutcome.Failure("获取图形验证码失败")
                }
                is SendResult.Fail -> LoginOutcome.Failure(sent.message)
            }
        }
        return try {
            routeAuthResponse(postPassword(code.trim(), ick))
        } catch (e: Exception) {
            LoginOutcome.Failure("验证失败：${e.message}")
        }
    }

    // ── 短信 / 邮箱 OTP ───────────────────────────────────────────────────────

    private fun enterOtpChallenge(): LoginOutcome {
        if (notificationUrl.isBlank()) return LoginOutcome.Failure("需要浏览器完成安全验证，请稍后重试")
        warmVerificationSession()
        val channels = availableChannels()
        otpChannel = if (OtpChannel.Email in channels) OtpChannel.Email else channels.firstOrNull() ?: OtpChannel.Email
        val target = inferMaskedTarget(account)
        return when (val sent = sendOtp(otpChannel)) {
            is SendResult.Sent -> LoginOutcome.OtpRequired(target, otpChannel, "验证码已发送至 $target")
            is SendResult.CaptchaRequired -> {
                captchaForOtpSend = true
                val img = fetchCaptchaImageRaw(sent.captchaUrl)
                if (img != null) LoginOutcome.CaptchaRequired(img.first, img.second, "发送验证码前请先输入图形验证码")
                else LoginOutcome.Failure("获取图形验证码失败")
            }
            is SendResult.Fail -> LoginOutcome.Failure(sent.message)
        }
    }

    private sealed interface SendResult {
        data object Sent : SendResult
        data class CaptchaRequired(val captchaUrl: String) : SendResult
        data class Fail(val message: String) : SendResult
    }

    private fun identityListUrl(context: String): String =
        "https://account.xiaomi.com/identity/list?sid=$SID&supportedMask=0" +
            "&_locale=$DEVICE_LOCALE&context=$context"

    private fun warmVerificationSession() {
        if (sessionWarmed || notificationUrl.isBlank()) return
        sessionWarmed = true
        runCatching { get(notificationUrl) }
        val context = parseContext(notificationUrl)
        if (context.isNotEmpty()) {
            runCatching { get(identityListUrl(context), referer = notificationUrl) }
                .getOrNull()?.let { cachedChannels = parseIdentityOptions(it) }
        }
    }

    private fun warmChannelMask(channel: OtpChannel) {
        runCatching {
            get(
                "https://account.xiaomi.com/identity/auth/${channel.verifyPath}?_flag=${channel.flag}&_json=true",
                referer = notificationUrl
            )
        }
    }

    private fun availableChannels(): List<OtpChannel> =
        cachedChannels?.takeIf { it.isNotEmpty() } ?: listOf(OtpChannel.Email)

    private fun identityAuthUrl(path: String, flag: Int? = null): String {
        val context = parseContext(notificationUrl)
        val flagParam = flag?.let { "&_flag=$it" }.orEmpty()
        return "https://account.xiaomi.com/identity/auth/$path" +
            "?_dc=${System.currentTimeMillis()}&sid=$SID&context=$context&mask=0&_locale=$DEVICE_LOCALE$flagParam"
    }

    private fun verifyPageUrl(channel: OtpChannel): String = notificationUrl
        .replace("/identity/authStart", "/identity/${channel.verifyPath}")
        .replace("/fe/service/identity/authStart", "/fe/service/identity/${channel.verifyPath}")

    private fun sendOtp(channel: OtpChannel, icode: String = "", ick: String = ""): SendResult {
        if (notificationUrl.isBlank()) return SendResult.Fail("没有验证会话，请重新登录")
        warmVerificationSession()
        if (icode.isBlank()) warmChannelMask(channel)
        if (ick.isNotBlank()) seedIckCookie(ick)
        val form = FormBody.Builder()
            .add("retry", "0").add("icode", icode).add("_json", "true")
            .apply {
                val formIck = ick.ifBlank { findCookie("ick").orEmpty() }
                if (formIck.isNotBlank()) add("ick", formIck)
            }
            .build()
        val str = post(identityAuthUrl(channel.sendPath), form, referer = verifyPageUrl(channel), xhr = true)
            ?: return SendResult.Fail("无法连接小米验证服务器")
        val obj = runCatching { JSONObject(strip(str)) }.getOrNull()
            ?: return SendResult.Fail("验证服务返回异常")
        val code = obj.optInt("code", -1)
        if (code == 0) return SendResult.Sent
        val desc = obj.jStr("desc").ifBlank { obj.jStr("description").ifBlank { "发送失败" } }
        if (code == 87001 || code == 20031) {
            val path = obj.jStr("captchaUrl").ifBlank {
                obj.jStr("info").takeIf { it.startsWith("/") || it.startsWith("http") }.orEmpty()
            }
            if (path.isNotBlank()) return SendResult.CaptchaRequired(absCaptchaUrl(path))
        }
        return SendResult.Fail(when (code) {
            70022 -> "发送验证码过于频繁，请稍后再试"
            else -> "发送验证码失败：$desc（code=$code）"
        })
    }

    fun resendOtp(): LoginOutcome = when (val r = sendOtp(otpChannel)) {
        is SendResult.Sent -> LoginOutcome.OtpRequired(inferMaskedTarget(account), otpChannel, "验证码已重新发送")
        is SendResult.CaptchaRequired -> {
            captchaForOtpSend = true
            val img = fetchCaptchaImageRaw(r.captchaUrl)
            if (img != null) LoginOutcome.CaptchaRequired(img.first, img.second, "请输入图形验证码后重发")
            else LoginOutcome.Failure("获取图形验证码失败")
        }
        is SendResult.Fail -> LoginOutcome.Failure(r.message)
    }

    fun verifyOtp(codeInput: String): LoginOutcome {
        val code = codeInput.trim()
        if (code.isBlank()) return LoginOutcome.Failure("请输入验证码")
        val channel = otpChannel
        val form = FormBody.Builder()
            .add("_flag", channel.flag.toString())
            .add("ticket", code)
            .add("trust", "true")
            .add("_json", "true")
            .apply { findCookie("ick")?.let { add("ick", it) } }
            .build()
        val (body, headers) = postWithHeaders(
            identityAuthUrl(channel.verifyPath, channel.flag), form,
            referer = verifyPageUrl(channel), xhr = true,
        ) ?: return LoginOutcome.Failure("无法连接小米验证服务器")
        val obj = runCatching { JSONObject(strip(body)) }.getOrNull()
            ?: return LoginOutcome.Failure("验证服务返回异常")
        val vCode = obj.optInt("code", -1)
        if (vCode != 0) {
            return LoginOutcome.Failure("验证码错误或已过期：${obj.jStr("desc").ifBlank { "请重试" }}")
        }

        // 1) 验证通过后的 location：完成身份跳转并收集 serviceToken（与源项目一致）
        val loc = obj.jStr("location")
        if (loc.isNotBlank()) {
            runCatching { followSts(buildClient(jar), absUrl(loc)) }
        } else {
            runCatching {
                val ctx = parseContext(notificationUrl)
                if (ctx.isNotEmpty()) get(identityListUrl(ctx), referer = notificationUrl)
            }
        }

        // 2) 设备信任绑定材料：step1Token + 验证响应下发的新三元组
        val step1Token = setCookieValue(headers.values("Set-Cookie"), "step1Token")
            ?: headers["step1Token"]?.takeIf { it.isNotBlank() }
            ?: findCookie("step1Token").orEmpty()
        val freshSign = obj.jStr("_sign")
        val freshQs = obj.jStr("qs")
        val freshCallback = obj.jStr("callback")
        val freshMeta = if (freshSign.isNotBlank() && freshQs.isNotBlank() && freshCallback.isNotBlank()) {
            MetaTriplet(freshSign, freshQs, freshCallback)
        } else null
        val userIdInline = obj.jStr("userId")
        val passInline = obj.jStr("passToken")
        if (userIdInline.isNotBlank() && passInline.isNotBlank()) {
            seedCookie("userId", userIdInline)
            seedCookie("passToken", passInline)
        }

        // 3) loginStep2：把已验证的 OTP 绑定到这台设备
        if (step1Token.isNotBlank() && freshMeta != null) {
            try {
                seedCookie("step1Token", step1Token)
                val step2Form = FormBody.Builder()
                    .add("user", userIdInline.ifBlank { account })
                    .add("code", code)
                    .add("_sign", freshMeta.sign)
                    .add("qs", freshMeta.qs)
                    .add("callback", freshMeta.callback)
                    .add("trust", "true")
                    .add("sid", SID)
                    .add("_json", "true")
                    .add("_locale", "en")
                    .build()
                val step2Str = post("https://account.xiaomi.com/pass/loginStep2", step2Form)
                val step2 = step2Str?.let { runCatching { JSONObject(strip(it)) }.getOrNull() }
                if (step2 != null && step2.optInt("code", -1) == 0) {
                    val r = finishWithLocation(step2)
                    if (r is LoginOutcome.Success) return r
                }
            } catch (_: Exception) {
                // 绑定失败不致命，继续走下面的兜底路径
            }
        }

        // 4) 重新走账号密码登录（重新拉取 meta 三元组，对齐源项目 passwordLoginStep）
        try {
            val m = fetchMeta()
            if (m != null) {
                meta = m
                when (val r = routeAuthResponse(postPassword(), allowSendOtp = false)) {
                    is LoginOutcome.Success -> return r
                    is LoginOutcome.CaptchaRequired -> return r
                    else -> Unit
                }
            }
        } catch (_: Exception) {
        }

        // 5) 用 passToken cookie 刷新会话（设备已信任，对齐源项目 loginWithPassTokenCookies）
        try {
            loginWithPassTokenCookies()?.let { return it }
        } catch (_: Exception) {
        }

        return LoginOutcome.Failure("验证已通过，但会话建立失败，请重试")
    }

    /** passToken + userId cookie 走 serviceLogin 换 location 再取 serviceToken。 */
    private fun loginWithPassTokenCookies(): LoginOutcome? {
        val userId = findCookie("userId")?.takeIf { it.isNotBlank() } ?: return null
        val passToken = findCookie("passToken")?.takeIf { it.isNotBlank() } ?: return null
        seedDeviceCookie()
        seedCookie("userId", userId)
        seedCookie("passToken", passToken)
        val url = "https://account.xiaomi.com/pass/serviceLogin?sid=$SID&_json=true" +
            "&callback=${encode(DEFAULT_CALLBACK)}&d=${encode(deviceId)}"
        val body = get(url) ?: return null
        val obj = runCatching { JSONObject(strip(body)) }.getOrNull() ?: return null
        if (obj.optInt("code", -1) != 0) return null
        if (obj.optInt("securityStatus", 0) != 0) return null
        return finishWithLocation(obj).takeIf { it is LoginOutcome.Success }
    }

    // ── 换取最终凭据 ──────────────────────────────────────────────────────────

    private fun finishWithLocation(auth: JSONObject): LoginOutcome {
        val location = auth.jStr("location")
        if (location.isBlank()) return LoginOutcome.Failure("登录成功但未返回会话地址，请重试")
        val userId = auth.jStr("userId").ifBlank { findCookie("userId").orEmpty() }
        val ssecurity = auth.jStr("ssecurity")
        val passToken = auth.jStr("passToken").ifBlank { findCookie("passToken").orEmpty() }
        val cUserId = auth.jStr("cUserId").ifBlank { auth.jStr("encryptedUserId") }
            .ifBlank { findCookie("cUserId").orEmpty() }
        val nonce = auth.jStr("nonce")
        if (passToken.isBlank()) return LoginOutcome.Failure("登录成功但未返回 passToken，请重试")

        val stsClient = buildClient(jar)
        val stsStart = absUrl(location)
        val signed = if (ssecurity.isNotBlank() && nonce.isNotBlank()) {
            val p = encode(MiFitnessCrypto.clientSign(nonce, ssecurity))
            val sep = if (stsStart.contains('?')) '&' else '?'
            "$stsStart${sep}clientSign=$p&_userIdNeedEncrypt=true"
        } else stsStart
        var pair = followSts(stsClient, signed)
        if (pair.first.isBlank()) pair = followSts(stsClient, stsStart)
        if (pair.first.isBlank()) return LoginOutcome.Failure("未能获取 serviceToken，请重试")
        return LoginOutcome.Success(
            MiFitCredentials(userId, ssecurity, pair.first, passToken, deviceId, resolveRegion(pair.second), cUserId)
        )
    }

    private fun followSts(c: OkHttpClient, startUrl: String): Pair<String, String> {
        var url = startUrl
        var token = ""
        var region = ""
        repeat(12) {
            val req = Request.Builder().url(url).header("User-Agent", USER_AGENT).get().build()
            c.newCall(req).execute().use { resp ->
                for (cookie in resp.headers("Set-Cookie")) extractServiceToken(cookie)?.let { token = it }
                resp.header("serviceToken")?.takeIf { it.isNotBlank() }?.let { token = it }
                resp.header("${SID}_serviceToken")?.takeIf { it.isNotBlank() }?.let { token = it }
                Regex("[?&]p_ur=([^&]+)").find(url)?.groupValues?.getOrNull(1)?.let { region = it }
                if (token.isNotBlank()) return token to region
                val loc = resp.header("Location") ?: return@use
                if (resp.code !in 300..399) return@use
                url = absUrl(loc)
            }
        }
        return token to region
    }

    private fun extractServiceToken(cookie: String): String? {
        val prefixed = "${SID}_serviceToken="
        val key = if (cookie.contains(prefixed)) prefixed else "serviceToken="
        return if (cookie.contains(key)) cookie.substringAfter(key).substringBefore(";").takeIf { it.isNotBlank() }
        else null
    }

    // ── HTTP / Cookie / 工具 ──────────────────────────────────────────────────

    private fun seedDeviceCookie() {
        seedCookie("deviceId", deviceId)
        seedCookie("PassportDeviceId", deviceId)
        // 源项目也会给 sts 域名单独 seed 一份 deviceId（STS 跳转需要）
        seedStsCookie("deviceId", deviceId)
        seedStsCookie("PassportDeviceId", deviceId)
    }

    private fun seedIckCookie(ick: String) = seedCookie("ick", ick)

    /** 写入 account 域会发送的 cookie（domain=xiaomi.com 覆盖所有子域）。 */
    private fun seedCookie(name: String, value: String) {
        if (value.isBlank()) return
        val cookie = Cookie.Builder().name(name).value(value).domain("xiaomi.com").path("/").build()
        jar.saveFromResponse("https://account.xiaomi.com/".toHttpUrl(), listOf(cookie))
    }

    private fun seedStsCookie(name: String, value: String) {
        if (value.isBlank()) return
        val cookie = Cookie.Builder().name(name).value(value).domain("sts-hlth.io.mi.com").path("/").build()
        jar.saveFromResponse("https://sts-hlth.io.mi.com/".toHttpUrl(), listOf(cookie))
    }

    private fun findCookie(name: String): String? =
        jar.loadForRequest("https://account.xiaomi.com/".toHttpUrl())
            .firstOrNull { it.name == name }?.value?.takeIf { it.isNotBlank() }

    private fun setCookieValue(headers: List<String>, name: String): String? {
        for (header in headers) {
            for (cookie in header.split(Regex(""",\s*(?=[A-Za-z0-9!#$%&'*+\-.^_`|~]+=)"""))) {
                val pair = cookie.substringBefore(';').trim()
                val eq = pair.indexOf('=')
                if (eq <= 0) continue
                if (!pair.substring(0, eq).trim().equals(name, true)) continue
                if (Regex("""max-age\s*=\s*0(\D|$)""", RegexOption.IGNORE_CASE).containsMatchIn(cookie)) continue
                val v = pair.substring(eq + 1).trim().trim('"')
                if (v.isBlank() || v.equals("expired", true) || v == "-") continue
                return v
            }
        }
        return null
    }

    private fun parseContext(url: String): String =
        Regex("[?&]context=([^&]+)").find(url)?.groupValues?.getOrNull(1).orEmpty()

    private fun parseIdentityOptions(body: String): List<OtpChannel> {
        val obj = runCatching { JSONObject(strip(body)) }.getOrNull() ?: return emptyList()
        val arr = obj.optJSONArray("options") ?: return emptyList()
        val flags = (0 until arr.length()).mapNotNull {
            arr.opt(it)?.toString()?.toIntOrNull()
        }.toSet()
        return OtpChannel.entries.filter { it.flag in flags }
    }

    private fun inferMaskedTarget(account: String): String {
        val parts = account.split("@")
        if (parts.size == 2 && parts[0].length >= 3) return "${parts[0].take(3)}***@${parts[1]}"
        if (account.length >= 7) return "${account.take(3)}****${account.takeLast(4)}"
        return account
    }

    private fun get(url: String, referer: String = ""): String? =
        try {
            val b = Request.Builder().url(url).header("User-Agent", USER_AGENT)
                .apply { if (referer.isNotBlank()) header("Referer", referer) }.get().build()
            client.newCall(b).execute().use { it.body?.string() }
        } catch (_: Exception) { null }

    private fun post(url: String, form: FormBody, referer: String = "", xhr: Boolean = false): String? =
        try {
            val b = Request.Builder().url(url).header("User-Agent", USER_AGENT)
                .apply {
                    if (referer.isNotBlank()) header("Referer", referer)
                    if (xhr) header("X-Requested-With", "XMLHttpRequest")
                }.post(form).build()
            client.newCall(b).execute().use { it.body?.string() }
        } catch (_: Exception) { null }

    private fun postWithHeaders(
        url: String,
        form: FormBody,
        referer: String = "",
        xhr: Boolean = false,
    ): Pair<String, Headers>? =
        try {
            val b = Request.Builder().url(url).header("User-Agent", USER_AGENT)
                .apply {
                    if (referer.isNotBlank()) header("Referer", referer)
                    if (xhr) header("X-Requested-With", "XMLHttpRequest")
                }.post(form).build()
            client.newCall(b).execute().use { resp ->
                (resp.body?.string().orEmpty()) to resp.headers
            }
        } catch (_: Exception) { null }

    private fun strip(s: String): String = s.removePrefix("&&&START&&&").trim()

    private fun JSONObject.jStr(name: String): String {
        val v = opt(name) ?: return ""
        if (v === JSONObject.NULL) return ""
        return v.toString().let { if (it == "null") "" else it }
    }

    private fun absUrl(url: String): String = when {
        url.isEmpty() -> ""
        url.startsWith("http") -> url
        url.startsWith("/") -> "https://account.xiaomi.com$url"
        else -> "https://account.xiaomi.com/$url"
    }

    private fun absCaptchaUrl(url: String): String = absUrl(url)

    private fun encode(s: String): String = URLEncoder.encode(s, "UTF-8")
}
