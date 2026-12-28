package com.example.dianzicheng.data.sync

import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Base64
import kotlin.random.Random

/**
 * 小米运动健康（Mi Fitness / com.mi.health）云协议客户端。
 *
 * 协议逆向自 Mi Fitness APK 与开源项目 better-mi-fitness-sync（MIT），
 * 仅使用 Android 标准的 OkHttp + java.security，不引入额外依赖。
 *
 * 加密传输（MiCloudSigner）：
 * ```
 * nonce         = 8 随机字节 + bigEndian(unix_sec / 60)  → base64
 * signedNonce   = base64( SHA-256( decode(ssecurity) + decode(nonce) ) )
 * rc4Key        = decode(signedNonce)
 * rc4_hash__    = base64( rc4( SHA-1("POST&path&data=plain&signedNonce") ) )
 * data          = base64( rc4( plaintext ) )
 * signature     = base64( SHA-1("POST&path&data=data&rc4_hash__=hash&signedNonce") )
 * ```
 * RC4 使用小米变体：丢弃前 1024 字节密钥流。响应体同样用 signedNonce 解密。
 */
internal object MiFitnessCrypto {

    fun buildEncryptedRequest(path: String, ssecurity: String, plaintext: String): Encrypted {
        val nonce = generateNonce()
        val signedNonce = computeSignedNonce(ssecurity, nonce)
        val preHashInput = "POST&$path&data=$plaintext&$signedNonce"
        val rc4HashPlain = b64(sha1(preHashInput.toByteArray()))
        val rc4HashEncrypted = b64(rc4(signedNonce, rc4HashPlain.toByteArray()))
        val encryptedData = b64(rc4(signedNonce, plaintext.toByteArray()))
        val signatureInput = "POST&$path&data=$encryptedData&rc4_hash__=$rc4HashEncrypted&$signedNonce"
        val signature = b64(sha1(signatureInput.toByteArray()))
        return Encrypted(nonce, encryptedData, rc4HashEncrypted, signature, signedNonce)
    }

    fun decryptResponse(signedNonce: String, responseBase64: String): ByteArray =
        rc4(signedNonce, unb64(responseBase64))

    /** UPPER(HEX(MD5(password))) */
    fun hashPassword(password: String): String =
        md5(password.toByteArray()).joinToString("") { "%02x".format(it.toInt() and 0xFF) }.uppercase()

    /** Base64(SHA1("nonce=<nonce>&" + ssecurity))，用于 STS clientSign */
    fun clientSign(nonce: String, ssecurity: String): String =
        b64(sha1("nonce=$nonce&$ssecurity".toByteArray()))

    private fun generateNonce(): String {
        val buf = ByteArray(12)
        Random.nextBytes(buf, 0, 8)
        val minutes = (System.currentTimeMillis() / 1000 / 60).toInt()
        buf[8] = (minutes shr 24).toByte()
        buf[9] = (minutes shr 16).toByte()
        buf[10] = (minutes shr 8).toByte()
        buf[11] = minutes.toByte()
        return b64(buf)
    }

    private fun computeSignedNonce(ssecurityBase64: String, nonceBase64: String): String =
        b64(sha256(unb64(ssecurityBase64) + unb64(nonceBase64)))

    private fun rc4(signedNonceBase64: String, input: ByteArray): ByteArray =
        SkippedRC4(unb64(signedNonceBase64)).process(input)

    private fun sha1(bytes: ByteArray): ByteArray = MessageDigest.getInstance("SHA-1").digest(bytes)
    private fun sha256(bytes: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(bytes)
    private fun md5(bytes: ByteArray): ByteArray = MessageDigest.getInstance("MD5").digest(bytes)
    private fun b64(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)
    private fun unb64(s: String): ByteArray = Base64.getDecoder().decode(s)

    data class Encrypted(
        val nonce: String,
        val data: String,
        val rc4Hash: String,
        val signature: String,
        val signedNonce: String,
    )

    /** RC4 流密码，丢弃前 1024 字节密钥流（小米变体）。 */
    private class SkippedRC4(key: ByteArray) {
        private val state = IntArray(256)
        private var i = 0
        private var j = 0

        init {
            for (k in 0 until 256) state[k] = k
            var swap = 0
            for (k in 0 until 256) {
                swap = (swap + state[k] + (key[k % key.size].toInt() and 0xFF)) and 0xFF
                val t = state[k]; state[k] = state[swap]; state[swap] = t
            }
            repeat(1024) { nextByte() }
        }

        fun process(input: ByteArray): ByteArray {
            val out = ByteArray(input.size)
            for (idx in input.indices) out[idx] = (input[idx].toInt() xor nextByte()).toByte()
            return out
        }

        private fun nextByte(): Int {
            i = (i + 1) and 0xFF
            j = (j + state[i]) and 0xFF
            val t = state[i]; state[i] = state[j]; state[j] = t
            return state[(state[i] + state[j]) and 0xFF]
        }
    }
}

/** 小米运动健康云会话凭据。 */
data class MiFitCredentials(
    val userId: String,
    val ssecurity: String,
    val serviceToken: String,
    val passToken: String,
    val deviceId: String,
    val region: String,
    val cUserId: String = "",
) {
    val isUsable: Boolean get() = ssecurity.isNotBlank() && serviceToken.isNotBlank() && userId.isNotBlank()

    val healthHost: String
        get() = if (region == "cn") "hlth.io.mi.com" else "$region.hlth.io.mi.com"
}

/** 小米账号公开资料（昵称与头像）。 */
data class MiFitProfile(
    val name: String,
    val iconUrl: String?,
)

/** 小米云上传结果。 */
internal sealed interface MiFitUploadResult {
    data object Accepted : MiFitUploadResult
    data class AcceptedWithoutComposition(val reason: String) : MiFitUploadResult
    data class Rejected(val message: String) : MiFitUploadResult
}

/**
 * 小米运动健康加密 API 客户端（仅负责传输与体重上传）。
 */
internal class MiFitnessCloudClient(
    private val creds: MiFitCredentials,
    private val client: OkHttpClient = OkHttpClient(),
) {
    companion object {
        private const val AUTH_KEY = "rwelJuWBFJxmbMKD"
        private const val USER_AGENT = "APP/com.xiaomi.miwatch.pro APPV/3.49.1 " +
            "iosPassportSDK/4.2.64 iOS/18.7.8 MK/aVBob25lMTQsMw== " +
            "DEVT/aVBob25l DEVS/aU9T BRA/QXBwbGU= L/en_US miHSTS"
    }

    /** 加密 POST，返回解密后的 JSONObject。 */
    fun encryptedPost(
        path: String,
        payload: String,
        host: String = creds.healthHost,
        signPath: String = path,
    ): JSONObject {
        val enc = MiFitnessCrypto.buildEncryptedRequest(signPath, creds.ssecurity, payload)
        val body = FormBody.Builder()
            .add("_nonce", enc.nonce)
            .add("data", enc.data)
            .add("rc4_hash__", enc.rc4Hash)
            .add("signature", enc.signature)
            .build()
        val identity = if (creds.cUserId.isNotBlank()) "cUserId=${creds.cUserId}" else "userId=${creds.userId}"
        val cookie = listOf(
            "serviceToken=${creds.serviceToken}",
            identity,
            "PassportDeviceId=${creds.deviceId}",
            "locale=en",
            "auth_key=$AUTH_KEY",
        ).joinToString("; ")
        val request = Request.Builder()
            .url("https://$host$path")
            .header("User-Agent", USER_AGENT)
            .header("Cookie", cookie)
            .post(body)
            .build()
        client.newCall(request).execute().use { resp ->
            val respStr = resp.body?.string()?.trim().orEmpty()
            if (resp.code == 401 || resp.code == 403) {
                throw MiFitAuthExpired("小米云会话已过期(HTTP ${resp.code})")
            }
            if (resp.code == 429) throw MiFitApiException("小米云限流(HTTP 429)，请稍后重试")
            if (!resp.isSuccessful) throw MiFitApiException("小米云 HTTP ${resp.code}: ${respStr.take(120)}")
            val decrypted = try {
                MiFitnessCrypto.decryptResponse(enc.signedNonce, respStr)
            } catch (e: Exception) {
                if (respStr.startsWith("<") || respStr.contains("login", ignoreCase = true)) {
                    throw MiFitAuthExpired("小米云会话可能已过期，响应无法解密")
                }
                throw MiFitApiException("小米云响应解密失败", e)
            }
            return try {
                JSONObject(String(decrypted, Charsets.UTF_8))
            } catch (e: Exception) {
                throw MiFitApiException("小米云响应 JSON 解析失败", e)
            }
        }
    }

    /**
     * 拉取小米运动健康账号资料（昵称、头像 URL）。
     * 接口 HTTP 路径带 `/healthapp` 前缀，但签名路径为 `/user/get_miot_user_profile`。
     */
    fun fetchProfile(): MiFitProfile? {
        val obj = encryptedPost(
            path = "/healthapp/user/get_miot_user_profile",
            payload = "{}",
            signPath = "/user/get_miot_user_profile",
        )
        val result = obj.optJSONObject("result") ?: obj.optJSONObject("data") ?: return null
        val name = result.optString("name").trim()
            .ifBlank { result.optString("nickName").trim() }
            .ifBlank { result.optString("nickname").trim() }
        val icon = result.optString("icon").trim()
            .takeIf { it.startsWith("http") }
            ?.replaceFirst("http://", "https://")
        return MiFitProfile(name = name, iconUrl = icon)
    }

    /**
     * 上传一条体重+体成分测量到小米运动健康。
     * 接口：POST /app/v1/data/up_fitness_data，sid=xiaomiwear_app_manually，key=weight。
     * 若小米拒绝体成分字段，自动降级为只传体重。
     */
    fun uploadWeight(m: MiFitWeightMeasurement): MiFitUploadResult {
        val payload = buildUploadPayload(m, includeComposition = true)
        val result = try {
            encryptedPost("/app/v1/data/up_fitness_data", payload)
        } catch (e: MiFitApiException) {
            if (e is MiFitAuthExpired) throw e
            if (!hasComposition(m)) throw e
            return retryWeightOnly(m, e.message.orEmpty())
        }
        if (hasComposition(m) && !isAccepted(result)) {
            return retryWeightOnly(m, "code=${result.opt("code")} ${result.optString("message", result.optString("msg"))}")
        }
        return if (isAccepted(result)) MiFitUploadResult.Accepted
        else MiFitUploadResult.Rejected("code=${result.opt("code")} ${result.optString("message", result.optString("msg"))}")
    }

    private fun retryWeightOnly(m: MiFitWeightMeasurement, reason: String): MiFitUploadResult {
        val result = encryptedPost("/app/v1/data/up_fitness_data", buildUploadPayload(m, includeComposition = false))
        return if (isAccepted(result)) MiFitUploadResult.AcceptedWithoutComposition(reason)
        else MiFitUploadResult.Rejected("code=${result.opt("code")} ${result.optString("message", result.optString("msg"))}")
    }

    private fun buildUploadPayload(m: MiFitWeightMeasurement, includeComposition: Boolean): String {
        val value = JSONObject().apply {
            put("weight", m.weightKg)
            put("time", m.timestampSec)
            m.tzIn15Min?.let { put("timezone", it) }
            if (includeComposition) {
                m.bodyFatPct?.let { put("body_fat_rate", it) }
                m.leanBodyMassKg?.let { put("fat_free_body", it) }
                m.bmi?.let { put("bmi", it) }
                m.bodyWaterMassKg?.let { put("body_moisture_mass", it) }
                m.waterPct?.let { put("moisture_rate", it) }
                m.boneMassKg?.let { put("bone_mass", it) }
                m.muscleMassKg?.let { put("muscle_mass", it) }
                m.musclePct?.let { put("muscle_rate", it) }
                // Mi 的 basal_metabolism 是 int32，必须取整，否则整包体成分被拒
                m.basalMetabolismKcal?.let { put("basal_metabolism", kotlin.math.floor(it + 0.5).toLong()) }
                m.fatMassKg?.let { put("fat_mass", it) }
            }
        }
        val dataList = org.json.JSONArray().apply {
            put(JSONObject().apply {
                put("sid", "xiaomiwear_app_manually")
                put("key", "weight")
                put("time", m.timestampSec)
                put("value", value.toString())
                put("zone_offset", m.zoneOffsetSec)
                put("zone_name", "")
            })
        }
        return JSONObject().apply {
            put("phone_id", creds.deviceId.ifBlank { "xiaomiwear_app_manually" })
            put("data_list", dataList)
        }.toString()
    }

    private fun hasComposition(m: MiFitWeightMeasurement): Boolean =
        m.bodyFatPct != null || m.leanBodyMassKg != null || m.bmi != null ||
            m.bodyWaterMassKg != null || m.waterPct != null || m.boneMassKg != null ||
            m.muscleMassKg != null || m.basalMetabolismKcal != null || m.fatMassKg != null

    private fun isAccepted(result: JSONObject): Boolean {
        val code = result.opt("code")?.toString()?.toIntOrNull()
        return code == null || code == 0
    }

    /** 下载小米账号头像字节；只接受真实图片，避免把 CDN 错误页写进缓存。 */
    fun downloadAvatar(url: String): ByteArray? = runCatching {
        val safeUrl = if (url.startsWith("http://")) "https://" + url.removePrefix("http://") else url
        val request = Request.Builder()
            .url(safeUrl)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val bytes = resp.body?.bytes() ?: return@use null
            if (bytes.size < 32 || bytes.size > 2 * 1024 * 1024 || !looksLikeImage(bytes)) return@use null
            bytes
        }
    }.getOrNull()

    private fun looksLikeImage(b: ByteArray): Boolean {
        fun at(i: Int) = b[i].toInt() and 0xFF
        val jpeg = at(0) == 0xFF && at(1) == 0xD8 && at(2) == 0xFF
        val png = at(0) == 0x89 && at(1) == 0x50 && at(2) == 0x4E && at(3) == 0x47
        val gif = at(0) == 0x47 && at(1) == 0x49 && at(2) == 0x46
        val webp = at(0) == 0x52 && at(1) == 0x49 && at(2) == 0x46 && at(3) == 0x46 &&
            at(8) == 0x57 && at(9) == 0x45 && at(10) == 0x42 && at(11) == 0x50
        return jpeg || png || gif || webp
    }
}

/** 传给小米云的一条测量（各体成分字段可为 null）。 */
internal data class MiFitWeightMeasurement(
    val weightKg: Double,
    val timestampSec: Long,
    val zoneOffsetSec: Int = 0,
    val tzIn15Min: Int? = null,
    val bodyFatPct: Double? = null,
    val leanBodyMassKg: Double? = null,
    val bmi: Double? = null,
    val bodyWaterMassKg: Double? = null,
    val waterPct: Double? = null,
    val boneMassKg: Double? = null,
    val muscleMassKg: Double? = null,
    val musclePct: Double? = null,
    val basalMetabolismKcal: Double? = null,
    val fatMassKg: Double? = null,
)

internal open class MiFitApiException(message: String, cause: Throwable? = null) : Exception(message, cause)
internal class MiFitAuthExpired(message: String) : MiFitApiException(message)
