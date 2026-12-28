package com.example.dianzicheng.data.sync

import android.util.Base64
import com.example.dianzicheng.data.local.AppLogger
import com.example.dianzicheng.data.local.PreferenceManager
import com.example.dianzicheng.domain.BodyMeasurement
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.util.TimeZone

/**
 * 小米运动健康（Mi Fitness）云端同步管理器。
 *
 * 与 Zepp Life（华米云）不同，小米运动健康走小米账号 + 小米云加密协议。
 * [login] 发起账号密码登录后，按小米风控返回下一步：
 * - 直接成功
 * - 需要图形验证码（[submitCaptcha] / [refreshCaptcha]）
 * - 需要短信/邮箱验证码（[verifyOtp] / [resendOtp]）
 * 所有步骤共享同一 [MiFitnessAuth] 会话，保持 cookie / ick / 设备信任绑定。
 *
 * 上传接口为 `/app/v1/data/up_fitness_data`，支持体重及全部体成分字段。
 */
class MiFitnessSyncManager(private val preferenceManager: PreferenceManager) {

    private val auth = MiFitnessAuth()
    private val TAG = "MiFitSync"

    /** 登录流程的一步（供 UI 渲染对应输入框）。 */
    sealed interface LoginStep {
        data object None : LoginStep
        /** 图形验证码：显示图片，用户输入后调 submitCaptcha */
        data class PictureCaptcha(val imageBytes: ByteArray, val ick: String, val message: String) : LoginStep
        /** 短信/邮箱验证码：已自动发码，用户输入后调 verifyOtp */
        data class Otp(val maskedTarget: String, val message: String) : LoginStep
        data class Done(val message: String) : LoginStep
        data class Failed(val message: String) : LoginStep
    }

    private var currentAccount = ""
    private var currentPassword = ""

    /** 第一步：账号密码登录。返回下一步状态。 */
    suspend fun login(account: String, password: String): LoginStep = withContext(Dispatchers.IO) {
        currentAccount = account.trim()
        currentPassword = password
        // 复用持久化的 deviceId（对齐源项目 ensureDeviceId，避免每次登录换设备触发风控）
        auth.setDeviceId(preferenceManager.ensureMiFitDeviceId())
        handleOutcome(auth.login(currentAccount, currentPassword), currentAccount, currentPassword)
    }

    /** 提交图形验证码。 */
    suspend fun submitCaptcha(code: String, ick: String): LoginStep = withContext(Dispatchers.IO) {
        handleOutcome(auth.submitCaptcha(code, ick), currentAccount, currentPassword)
    }

    /** 刷新图形验证码。 */
    suspend fun refreshCaptcha(): LoginStep = withContext(Dispatchers.IO) {
        handleOutcome(auth.refreshCaptcha(), currentAccount, currentPassword)
    }

    /** 提交短信/邮箱验证码。 */
    suspend fun verifyOtp(code: String): LoginStep = withContext(Dispatchers.IO) {
        handleOutcome(auth.verifyOtp(code), currentAccount, currentPassword)
    }

    /** 重新发送验证码。 */
    suspend fun resendOtp(): LoginStep = withContext(Dispatchers.IO) {
        handleOutcome(auth.resendOtp(), currentAccount, currentPassword)
    }

    private suspend fun handleOutcome(
        outcome: MiFitnessAuth.LoginOutcome,
        account: String,
        password: String,
    ): LoginStep = when (outcome) {
        is MiFitnessAuth.LoginOutcome.Success -> {
            preferenceManager.saveMiFitAccount(account, password)
            preferenceManager.saveMiFitCredentials(outcome.credentials)
            AppLogger.i(TAG, "小米运动健康登录成功: region=${outcome.credentials.region}")
            // 登录成功后立即拉取昵称与头像，供「已登录」卡片展示
            fetchAndCacheProfile(outcome.credentials)
            LoginStep.Done("登录成功（${outcome.credentials.region} 区）")
        }
        is MiFitnessAuth.LoginOutcome.CaptchaRequired ->
            LoginStep.PictureCaptcha(outcome.imageBytes, outcome.ick, outcome.message)
        is MiFitnessAuth.LoginOutcome.OtpRequired ->
            LoginStep.Otp(outcome.maskedTarget, outcome.message)
        is MiFitnessAuth.LoginOutcome.Failure ->
            LoginStep.Failed(outcome.message)
    }

    /**
     * 刷新已登录账号的昵称与头像（尽力而为，失败保留上次缓存，不打扰用户）。
     */
    suspend fun refreshProfile() = withContext(Dispatchers.IO) {
        val creds = preferenceManager.miFitCredentials.first()
        if (!creds.isUsable) return@withContext
        fetchAndCacheProfile(creds)
    }

    private suspend fun fetchAndCacheProfile(creds: MiFitCredentials) {
        try {
            val client = MiFitnessCloudClient(creds)
            val profile = runCatching { client.fetchProfile() }.getOrNull()
            val name = profile?.name.orEmpty()
            val cachedAvatar = preferenceManager.miFitAvatarBase64.first()
            var avatarBase64 = ""
            if (cachedAvatar.isBlank()) {
                // 健康资料接口的 icon 经常为空，真实头像在小米账号 coreInfo（passportapi 会话 + FDS AES）
                var iconUrl = profile?.iconUrl?.takeIf { it.isNotBlank() }
                if (iconUrl == null) {
                    iconUrl = runCatching {
                        MiAccountAvatar.fetchIconUrl(creds) { rotated ->
                            // 小米会轮换 passToken，旧值立即失效，必须马上持久化
                            runBlocking { preferenceManager.updateMiFitPassToken(rotated) }
                        }
                    }.getOrNull()
                }
                if (!iconUrl.isNullOrBlank()) {
                    avatarBase64 = client.downloadAvatar(iconUrl)
                        ?.let { Base64.encodeToString(it, Base64.NO_WRAP) }
                        .orEmpty()
                }
            }
            if (name.isNotBlank() || avatarBase64.isNotBlank()) {
                preferenceManager.saveMiFitProfile(name, avatarBase64)
            }
        } catch (e: Exception) {
            AppLogger.w(TAG, "拉取小米账号资料失败: ${e.message}")
        }
    }

    /** 退出登录：清除本机保存的凭据与资料缓存。 */
    suspend fun logout() = withContext(Dispatchers.IO) {
        runCatching { auth.close() }
        preferenceManager.clearMiFitLogin()
    }

    /** 上传一条测量记录到小米运动健康。 */
    suspend fun uploadMeasurement(m: BodyMeasurement): Result<String> = withContext(Dispatchers.IO) {
        try {
            if (!preferenceManager.miFitSyncEnabled.first()) {
                return@withContext Result.failure(Exception("小米运动健康同步未开启"))
            }
            var creds = preferenceManager.miFitCredentials.first()
            if (!creds.isUsable) {
                return@withContext Result.failure(Exception("未配置小米运动健康凭据，请先在「我的」中登录"))
            }
            val measurement = toMiFitMeasurement(m)
            var result = runUpload(creds, measurement)
            // 会话过期时尝试用账号密码静默重新登录一次再重试（若需验证码则提示用户手动重登）
            if (result.exceptionOrNull() is MiFitAuthExpired) {
                val account = preferenceManager.miFitAccount.first()
                val password = preferenceManager.miFitPassword.first()
                if (account.isNotBlank() && password.isNotBlank()) {
                    when (val relogin = login(account, password)) {
                        is LoginStep.Done -> {
                            creds = preferenceManager.miFitCredentials.first()
                            result = runUpload(creds, measurement)
                        }
                        is LoginStep.PictureCaptcha, is LoginStep.Otp ->
                            return@withContext Result.failure(Exception("小米会话已过期且需要验证码，请在「我的」中重新登录"))
                        else -> Unit
                    }
                }
            }
            result
        } catch (e: Exception) {
            AppLogger.e(TAG, "小米运动健康同步异常: ${e.message}")
            Result.failure(e)
        }
    }

    private fun runUpload(creds: MiFitCredentials, measurement: MiFitWeightMeasurement): Result<String> {
        val client = MiFitnessCloudClient(creds)
        return when (val r = client.uploadWeight(measurement)) {
            is MiFitUploadResult.Accepted -> {
                AppLogger.i(TAG, "上传成功: ${measurement.weightKg}kg")
                Result.success("同步成功")
            }
            is MiFitUploadResult.AcceptedWithoutComposition -> {
                AppLogger.w(TAG, "体重已上传，但体成分被小米拒绝: ${r.reason}")
                Result.success("体重已同步，体成分未同步：${r.reason}")
            }
            is MiFitUploadResult.Rejected -> {
                AppLogger.w(TAG, "上传被拒: ${r.message}")
                Result.failure(Exception(r.message))
            }
        }
    }

    /** 把本 App 的测量记录映射为小米云体重+体成分数据。 */
    private fun toMiFitMeasurement(m: BodyMeasurement): MiFitWeightMeasurement {
        val hasBia = m.impedanceOhm > 0.0 && m.bodyFatPct > 0.0
        val tz = TimeZone.getDefault()
        val offsetSec = tz.getOffset(m.measuredAtEpochMs) / 1000
        val fatMassKg = if (hasBia && m.weightKg > 0) m.weightKg * m.bodyFatPct / 100.0 else null
        val leanBodyMassKg = if (hasBia && m.weightKg > 0) m.weightKg - fatMassKg!! else null
        val bodyWaterMassKg = if (hasBia && m.weightKg > 0) m.weightKg * m.waterPct / 100.0 else null
        // 基础代谢（Mifflin-St Jeor 近似，仅用于小米展示；小米要求 int32）
        val basalMetabolism = if (m.ageUsed > 0 && m.heightCmUsed > 0) {
            // 无性别字段时用中性估算，误差在展示层可接受
            10 * m.weightKg + 6.25 * m.heightCmUsed - 5 * m.ageUsed
        } else null
        return MiFitWeightMeasurement(
            weightKg = m.weightKg,
            timestampSec = m.measuredAtEpochMs / 1000,
            zoneOffsetSec = offsetSec,
            tzIn15Min = (offsetSec / 900).takeIf { offsetSec % 900 == 0 },
            bodyFatPct = m.bodyFatPct.takeIf { hasBia && it > 0 },
            leanBodyMassKg = leanBodyMassKg,
            bmi = m.bmi.takeIf { it > 0 },
            bodyWaterMassKg = bodyWaterMassKg,
            waterPct = m.waterPct.takeIf { hasBia && it > 0 },
            boneMassKg = m.boneMassKg.takeIf { hasBia && it > 0 },
            muscleMassKg = m.muscleKg.takeIf { hasBia && it > 0 },
            fatMassKg = fatMassKg,
            basalMetabolismKcal = basalMetabolism,
        )
    }
}
