package com.example.dianzicheng.data.sync

import android.util.Base64
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.random.Random

/**
 * 小米账号头像获取（移植自 better-mi-fitness-sync 的 MiAccountAvatar，MIT）。
 *
 * 小米运动健康资料接口返回的 `icon` 对很多账号是空的，真实头像在小米账号
 * coreInfo（/pass/v2/safe/user/coreInfo），需要为 sid=`passportapi` 换取
 * serviceToken/ssecurity 后再用 FDS AES 加密请求。与健康数据用的 `miothealth`
 * 会话互不影响，仅会轮换 passToken（回调里立即持久化）。
 */
internal object MiAccountAvatar {
    private const val SID = "passportapi"
    private const val CORE_INFO_PATH = "/pass/v2/safe/user/coreInfo"
    private const val UA = "APP/com.xiaomi.miwatch.pro APPV/3.49.1 " +
        "iosPassportSDK/4.2.64 iOS/18.7.8 MK/aVBob25lMTQsMw== " +
        "DEVT/aVBob25l DEVS/aU9T BRA/QXBwbGU= L/en_US miHSTS"
    private val coreInfoIv = "0102030405060708".toByteArray(Charsets.US_ASCII)

    fun fetchIconUrl(credentials: MiFitCredentials, onPassTokenRotated: (String) -> Unit = {}): String? {
        val client = OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
        return try {
            val exchanged = exchangePassToken(client, credentials, onPassTokenRotated) ?: return null
            fetchCoreInfoIcon(client, exchanged)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { client.dispatcher.executorService.shutdown() }
        }
    }

    private fun exchangePassToken(
        client: OkHttpClient,
        credentials: MiFitCredentials,
        onPassTokenRotated: (String) -> Unit,
    ): MiFitCredentials? {
        val req = Request.Builder()
            .url("https://account.xiaomi.com/pass/serviceLogin?sid=$SID&_json=true&_locale=en_US")
            .header("User-Agent", UA)
            .header(
                "Cookie",
                "userId=${credentials.userId}; passToken=${credentials.passToken}; deviceId=${credentials.deviceId}"
            )
            .get()
            .build()
        val obj: JSONObject
        val setCookies: List<String>
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            setCookies = resp.headers("Set-Cookie")
            val text = resp.body?.string().orEmpty().trim()
            obj = runCatching { JSONObject(text.removePrefix("&&&START&&&").trim()) }.getOrNull() ?: return null
        }
        if (obj.opt("code")?.toString() != "0") return null
        val ssecurity = obj.optString("ssecurity").takeIf { it.isNotBlank() && it != "null" } ?: return null
        val rotated = obj.optString("passToken")
            .takeIf { it.isNotBlank() && it != "null" && it != credentials.passToken }
            ?: cookieValue(setCookies, "passToken")?.takeIf { it.isNotBlank() && it != credentials.passToken }
        if (rotated != null) onPassTokenRotated(rotated)
        val location = obj.optString("location")
            .takeIf { it.isNotBlank() && it != "null" } ?: return null
        val serviceToken = fetchServiceToken(client, location, credentials) ?: return null
        val cUserId = obj.optString("cUserId")
            .takeIf { it.isNotBlank() && it != "null" } ?: credentials.cUserId
        return credentials.copy(
            ssecurity = ssecurity,
            serviceToken = serviceToken,
            passToken = rotated ?: credentials.passToken,
            cUserId = cUserId,
        )
    }

    /** 跟随 STS location，收集 serviceToken cookie。 */
    private fun fetchServiceToken(client: OkHttpClient, location: String, credentials: MiFitCredentials): String? {
        var url: String? = if (location.startsWith("/")) "https://account.xiaomi.com$location" else location
        repeat(5) {
            val current = url ?: return null
            val req = Request.Builder()
                .url(current)
                .header("User-Agent", UA)
                .header("Cookie", "userId=${credentials.userId}; deviceId=${credentials.deviceId}")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                cookieValue(resp.headers("Set-Cookie"), "serviceToken")
                    ?.takeIf { it.isNotBlank() }?.let { return it }
                url = resp.header("Location")
            }
        }
        return null
    }

    private fun fetchCoreInfoIcon(client: OkHttpClient, cred: MiFitCredentials): String? {
        val key = Base64.decode(cred.ssecurity, Base64.DEFAULT)
        val plain = linkedMapOf(
            "flags" to "9",
            "sid" to SID,
            "transId" to transId(),
            "userId" to cred.userId,
        )
        val encrypted = LinkedHashMap<String, String>()
        for ((k, v) in plain) {
            encrypted[k] = Base64.encodeToString(aesEncrypt(key, v.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
        }
        val signature = Base64.encodeToString(
            sha1(signatureInput(encrypted, cred.ssecurity).toByteArray(Charsets.UTF_8)),
            Base64.NO_WRAP
        )
        val query = (encrypted + ("signature" to signature)).entries.joinToString("&") { (k, v) ->
            "$k=${URLEncoder.encode(v, "UTF-8")}"
        }
        val cookie = buildString {
            append("serviceToken=${cred.serviceToken}; ")
            if (cred.cUserId.isNotBlank()) append("cUserId=${cred.cUserId}; ")
            append("userId=${cred.userId}; uLocale=en_US; deviceId=${cred.deviceId}")
        }
        val req = Request.Builder()
            .url("https://api.account.xiaomi.com$CORE_INFO_PATH?$query")
            .header("User-Agent", UA)
            .header("Cookie", cookie)
            .get()
            .build()
        val body: String
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            body = resp.body?.string()?.trim().orEmpty()
        }
        if (body.isEmpty()) return null
        val decrypted = runCatching { aesDecrypt(key, Base64.decode(body, Base64.DEFAULT)) }.getOrNull() ?: return null
        return parseIconUrl(String(decrypted, Charsets.UTF_8))
    }

    private fun aesEncrypt(key: ByteArray, plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(coreInfoIv))
        return cipher.doFinal(plain)
    }

    private fun aesDecrypt(key: ByteArray, ciphertext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(coreInfoIv))
        return cipher.doFinal(ciphertext)
    }

    private fun signatureInput(encrypted: Map<String, String>, ssecurity: String): String =
        buildString {
            append("GET&").append(CORE_INFO_PATH)
            encrypted.entries.sortedBy { it.key }.forEach { (k, v) ->
                append('&').append(k).append('=').append(v)
            }
            append('&').append(ssecurity)
        }

    private fun parseIconUrl(decryptedJson: String): String? {
        val obj = runCatching { JSONObject(decryptedJson) }.getOrNull() ?: return null
        if (obj.opt("code")?.toString() != "0") return null
        val icon = obj.optJSONObject("data")?.optString("icon")
            ?.takeIf { it.isNotBlank() && it != "null" } ?: return null
        return withSizeSuffix(icon)
    }

    private fun withSizeSuffix(icon: String): String {
        val dot = icon.lastIndexOf('.')
        val slash = icon.lastIndexOf('/')
        if (dot <= slash || icon.substring(0, dot).endsWith("_320")) return icon
        return icon.substring(0, dot) + "_320" + icon.substring(dot)
    }

    private fun transId(): String {
        val chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        return buildString { repeat(15) { append(chars[Random.nextInt(chars.length)]) } }
    }

    private fun cookieValue(cookies: List<String>, name: String): String? =
        cookies.firstOrNull { it.trim().startsWith("$name=") }
            ?.substringAfter('=')?.substringBefore(';')?.trim()

    private fun sha1(bytes: ByteArray): ByteArray = MessageDigest.getInstance("SHA-1").digest(bytes)
}
