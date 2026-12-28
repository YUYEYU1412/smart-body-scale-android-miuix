package com.example.dianzicheng.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.example.dianzicheng.data.backup.BackupPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

// 通过 Kotlin 委托属性为 Context 扩展 DataStore 实例，文件名 "settings"
private val Context.dataStore by preferencesDataStore(name = "settings")

/**
 * 应用偏好设置管理器，基于 Jetpack DataStore（Preferences）实现持久化存储。
 *
 * 存储以下配置项：
 * - 蓝牙设备配对状态与已配对 MAC 地址
 * - Health Connect 同步开关
 * - WebDAV 云备份的服务器地址、账号、密码
 * - 上次备份时间
 *
 * 所有读取操作返回 [Flow]，可响应式订阅；写入操作为挂起函数，需在协程中调用。
 */
class PreferenceManager(private val context: Context) {

    // ── DataStore Key 定义 ──────────────────────────────────────────────────

    /** 是否已完成设备配对流程 */
    private val PAIRING_COMPLETE = booleanPreferencesKey("pairing_complete")

    /** 已配对的蓝牙设备 MAC 地址（格式如 "AA:BB:CC:DD:EE:FF"） */
    private val PAIRED_MAC = stringPreferencesKey("paired_mac")

    /** 已配对的蓝牙设备名称（如 "小米体脂秤 2"） */
    private val PAIRED_DEVICE_NAME = stringPreferencesKey("paired_device_name")

    /** Health Connect 自动同步开关状态 */
    private val HEALTH_CONNECT_ENABLED = booleanPreferencesKey("health_connect_enabled")

    /** WebDAV 服务器地址（如 https://dav.jianguoyun.com/dav/） */
    private val WEBDAV_URL = stringPreferencesKey("webdav_url")

    /** WebDAV 登录账号 */
    private val WEBDAV_USERNAME = stringPreferencesKey("webdav_username")

    /** WebDAV 登录密码或应用授权码 */
    private val WEBDAV_PASSWORD = stringPreferencesKey("webdav_password")

    /** 上次成功备份到 WebDAV 的时间（Unix 毫秒时间戳） */
    private val LAST_BACKUP_TIME =
        androidx.datastore.preferences.core.longPreferencesKey("last_backup_time")

    /** 用户手动选择的体脂秤型号 ID（如 "BOOHEE_YOLANDA", "XIAOMI_SCALE_2", 默认为 "AUTO"） */
    private val SELECTED_SCALE_MODEL = stringPreferencesKey("selected_scale_model")

    /** 用户手动选择的体成分算法 ID（如 "COMMERCIAL", "ACADEMIC", "LEGACY"，默认为 "COMMERCIAL"） */
    private val SELECTED_BODY_ALGORITHM = stringPreferencesKey("selected_body_algorithm")

    /** Zepp Life (原小米运动) 云端自动同步开关 */
    private val ZEPP_LIFE_SYNC_ENABLED = booleanPreferencesKey("zepp_life_sync_enabled")

    /** Zepp Life 登录账号（邮箱） */
    private val ZEPP_LIFE_ACCOUNT = stringPreferencesKey("zepp_life_account")

    /** Zepp Life 登录密码 */
    private val ZEPP_LIFE_PASSWORD = stringPreferencesKey("zepp_life_password")

    /** Zepp Life 云端 AppToken (免密直接鉴权) */
    private val ZEPP_LIFE_APP_TOKEN = stringPreferencesKey("zepp_life_app_token")

    /** Zepp Life 云端 UserId */
    private val ZEPP_LIFE_USER_ID = stringPreferencesKey("zepp_life_user_id")

    /** 小米运动健康（Mi Fitness）云端自动同步开关 */
    private val MI_FIT_SYNC_ENABLED = booleanPreferencesKey("mi_fit_sync_enabled")
    /** 小米账号（邮箱/手机号） */
    private val MI_FIT_ACCOUNT = stringPreferencesKey("mi_fit_account")
    /** 小米账号密码 */
    private val MI_FIT_PASSWORD = stringPreferencesKey("mi_fit_password")
    /** 小米云会话凭据（用于免密直连与刷新） */
    private val MI_FIT_USER_ID = stringPreferencesKey("mi_fit_user_id")
    private val MI_FIT_SSECURITY = stringPreferencesKey("mi_fit_ssecurity")
    private val MI_FIT_SERVICE_TOKEN = stringPreferencesKey("mi_fit_service_token")
    private val MI_FIT_PASS_TOKEN = stringPreferencesKey("mi_fit_pass_token")
    private val MI_FIT_DEVICE_ID = stringPreferencesKey("mi_fit_device_id")
    private val MI_FIT_REGION = stringPreferencesKey("mi_fit_region")
    private val MI_FIT_C_USER_ID = stringPreferencesKey("mi_fit_c_user_id")
    /** 小米账号昵称（来自小米云资料接口） */
    private val MI_FIT_NICKNAME = stringPreferencesKey("mi_fit_nickname")
    /** 小米账号头像（Base64 编码图片，离线缓存） */
    private val MI_FIT_AVATAR_BASE64 = stringPreferencesKey("mi_fit_avatar_base64")

    /** 上次查看历史记录明细的时间戳（用于右上角未读角标计数） */
    private val LAST_VIEWED_RECORDS_TIME = longPreferencesKey("last_viewed_records_time")

    /** 上次手动选择的成员 ID（UUID 字符串）；null 表示上次使用「全员智能自动匹配」 */
    private val SELECTED_MEMBER_ID = stringPreferencesKey("selected_member_id")

    /**
     * 趋势页上次筛选的成员 ID（独立于首页称重绑定成员，避免互相覆盖）。
     * 空串表示上次选了「全部成员」，null 表示从未选择。
     */
    private val TREND_SELECTED_MEMBER_ID = stringPreferencesKey("trend_selected_member_id")

    /** 体重显示单位："KG" / "JIN"，默认 "KG" */
    private val WEIGHT_UNIT = stringPreferencesKey("weight_unit")

    /** 首页数字刷新速度："NORMAL"（正常，离散跳变）/ "FAST"（快速，连续滚动），默认 "NORMAL" */
    private val REFRESH_SPEED = stringPreferencesKey("refresh_speed")

    // ── 读取操作（Flow） ─────────────────────────────────────────────────────

    /** 是否已完成设备配对，默认 false */
    val isPairingComplete: Flow<Boolean> = context.dataStore.data
        .map { preferences -> preferences[PAIRING_COMPLETE] ?: false }
        .distinctUntilChanged()

    /** 用户手动选择的体脂秤型号 ID，默认为 "AUTO" */
    val selectedScaleModel: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[SELECTED_SCALE_MODEL] ?: "AUTO" }
        .distinctUntilChanged()

    /** 用户手动选择的体成分算法 ID，默认为 "COMMERCIAL" */
    val selectedBodyAlgorithm: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[SELECTED_BODY_ALGORITHM] ?: "COMMERCIAL" }
        .distinctUntilChanged()

    /** 已配对的蓝牙 MAC 地址，未配对时为 null */
    val pairedMac: Flow<String?> = context.dataStore.data
        .map { preferences -> preferences[PAIRED_MAC] }
        .distinctUntilChanged()

    /** 已配对的蓝牙设备名称，未配对时为 null */
    val pairedDeviceName: Flow<String?> = context.dataStore.data
        .map { preferences -> preferences[PAIRED_DEVICE_NAME] }
        .distinctUntilChanged()

    /** Health Connect 自动同步是否已开启，默认 false */
    val healthConnectEnabled: Flow<Boolean> = context.dataStore.data
        .map { preferences -> preferences[HEALTH_CONNECT_ENABLED] ?: false }

    /** WebDAV 服务器地址，未配置时为空字符串 */
    val webdavUrl: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[WEBDAV_URL] ?: "" }

    /** WebDAV 账号，未配置时为空字符串 */
    val webdavUsername: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[WEBDAV_USERNAME] ?: "" }

    /** WebDAV 密码，未配置时为空字符串（存储明文，建议仅限内部使用） */
    val webdavPassword: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[WEBDAV_PASSWORD] ?: "" }

    /** 上次成功备份时间（Unix 毫秒），从未备份时为 0L */
    val lastBackupTime: Flow<Long> = context.dataStore.data
        .map { preferences -> preferences[LAST_BACKUP_TIME] ?: 0L }

    /** Zepp Life 云端自动同步开关，默认关闭 */
    val zeppLifeSyncEnabled: Flow<Boolean> = context.dataStore.data
        .map { preferences -> preferences[ZEPP_LIFE_SYNC_ENABLED] ?: false }

    /** Zepp Life 登录账号 */
    val zeppLifeAccount: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[ZEPP_LIFE_ACCOUNT] ?: "" }

    /** Zepp Life 登录密码 */
    val zeppLifePassword: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[ZEPP_LIFE_PASSWORD] ?: "" }

    /** Zepp Life AppToken */
    val zeppLifeAppToken: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[ZEPP_LIFE_APP_TOKEN] ?: "" }

    /** Zepp Life UserId */
    val zeppLifeUserId: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[ZEPP_LIFE_USER_ID] ?: "" }

    /** 小米运动健康云端自动同步开关，默认关闭 */
    val miFitSyncEnabled: Flow<Boolean> = context.dataStore.data
        .map { preferences -> preferences[MI_FIT_SYNC_ENABLED] ?: false }

    /** 小米账号与密码 */
    val miFitAccount: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[MI_FIT_ACCOUNT] ?: "" }
    val miFitPassword: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[MI_FIT_PASSWORD] ?: "" }

    /** 小米云完整会话凭据（聚合） */
    val miFitCredentials: Flow<com.example.dianzicheng.data.sync.MiFitCredentials> = context.dataStore.data
        .map { p ->
            com.example.dianzicheng.data.sync.MiFitCredentials(
                userId = p[MI_FIT_USER_ID] ?: "",
                ssecurity = p[MI_FIT_SSECURITY] ?: "",
                serviceToken = p[MI_FIT_SERVICE_TOKEN] ?: "",
                passToken = p[MI_FIT_PASS_TOKEN] ?: "",
                deviceId = p[MI_FIT_DEVICE_ID] ?: "",
                region = p[MI_FIT_REGION] ?: "cn",
                cUserId = p[MI_FIT_C_USER_ID] ?: "",
            )
        }

    /** 小米账号昵称 */
    val miFitNickname: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[MI_FIT_NICKNAME] ?: "" }

    /** 小米账号头像（Base64） */
    val miFitAvatarBase64: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[MI_FIT_AVATAR_BASE64] ?: "" }

    /** 上次查看历史记录明细的时间戳（毫秒），默认 0L */
    val lastViewedRecordsTime: Flow<Long> = context.dataStore.data
        .map { preferences -> preferences[LAST_VIEWED_RECORDS_TIME] ?: 0L }
        .distinctUntilChanged()

    /** 上次手动选择的成员 ID；null 表示上次使用「全员智能自动匹配」 */
    val selectedMemberId: Flow<String?> = context.dataStore.data
        .map { preferences -> preferences[SELECTED_MEMBER_ID] }
        .distinctUntilChanged()

    /** 趋势页上次筛选的成员 ID；空串表示「全部成员」，null 表示从未选择 */
    val trendSelectedMemberId: Flow<String?> = context.dataStore.data
        .map { preferences -> preferences[TREND_SELECTED_MEMBER_ID] }
        .distinctUntilChanged()

    /** 体重显示单位，默认 kg */
    val weightUnit: Flow<com.example.dianzicheng.domain.WeightUnit> = context.dataStore.data
        .map { preferences ->
            com.example.dianzicheng.domain.WeightUnit.fromId(preferences[WEIGHT_UNIT])
        }
        .distinctUntilChanged()

    /** 首页数字刷新速度，默认「正常」（离散跳变） */
    val refreshSpeed: Flow<com.example.dianzicheng.domain.RefreshSpeed> = context.dataStore.data
        .map { preferences ->
            com.example.dianzicheng.domain.RefreshSpeed.fromId(preferences[REFRESH_SPEED])
        }
        .distinctUntilChanged()

    // ── 写入操作（挂起函数） ─────────────────────────────────────────────────

    /** 更新配对完成状态 */
    suspend fun setPairingComplete(complete: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PAIRING_COMPLETE] = complete
        }
    }

    /** 保存已配对的蓝牙设备 MAC 地址 */
    suspend fun savePairedMac(mac: String) {
        context.dataStore.edit { preferences ->
            preferences[PAIRED_MAC] = mac
        }
    }

    /** 保存已配对的蓝牙设备信息（MAC 地址与设备名称）并标记配对已完成 */
    suspend fun savePairedDevice(mac: String, name: String) {
        context.dataStore.edit { preferences ->
            preferences[PAIRED_MAC] = mac
            preferences[PAIRED_DEVICE_NAME] = name
            preferences[PAIRING_COMPLETE] = true
        }
    }

    /** 清除已配对设备信息并将配对状态重置为 false（重新配对时调用） */
    suspend fun clearPairedMac() {
        context.dataStore.edit { preferences ->
            preferences.remove(PAIRED_MAC)
            preferences.remove(PAIRED_DEVICE_NAME)
            preferences[PAIRING_COMPLETE] = false
        }
    }

    /** 保存用户手动选择的体脂秤型号 ID */
    suspend fun saveSelectedScaleModel(modelId: String) {
        context.dataStore.edit { preferences ->
            preferences[SELECTED_SCALE_MODEL] = modelId
        }
    }

    /** 保存用户手动选择的体成分算法 ID */
    suspend fun saveSelectedBodyAlgorithm(algorithmId: String) {
        context.dataStore.edit { preferences ->
            preferences[SELECTED_BODY_ALGORITHM] = algorithmId
        }
    }

    /** 更新 Health Connect 同步开关状态 */
    suspend fun setHealthConnectEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[HEALTH_CONNECT_ENABLED] = enabled
        }
    }

    /** 保存 WebDAV 服务器配置（地址、账号、密码） */
    suspend fun saveWebdavConfig(url: String, user: String, pass: String) {
        context.dataStore.edit { preferences ->
            preferences[WEBDAV_URL] = url
            preferences[WEBDAV_USERNAME] = user
            preferences[WEBDAV_PASSWORD] = pass
        }
    }

    /** 更新上次成功备份的时间戳 */
    suspend fun saveLastBackupTime(timeMs: Long) {
        context.dataStore.edit { preferences ->
            preferences[LAST_BACKUP_TIME] = timeMs
        }
    }

    /** 更新 Zepp Life 云端同步开关状态 */
    suspend fun setZeppLifeSyncEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[ZEPP_LIFE_SYNC_ENABLED] = enabled
        }
    }

    /** 保存 Zepp Life 云端配置 */
    suspend fun saveZeppLifeConfig(account: String, pass: String, token: String, userId: String) {
        context.dataStore.edit { preferences ->
            preferences[ZEPP_LIFE_ACCOUNT] = account
            preferences[ZEPP_LIFE_PASSWORD] = pass
            preferences[ZEPP_LIFE_APP_TOKEN] = token
            preferences[ZEPP_LIFE_USER_ID] = userId
        }
    }

    /** 更新小米运动健康云端同步开关 */
    suspend fun setMiFitSyncEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[MI_FIT_SYNC_ENABLED] = enabled
        }
    }

    /** 保存小米运动健康账号与密码 */
    suspend fun saveMiFitAccount(account: String, password: String) {
        context.dataStore.edit { preferences ->
            preferences[MI_FIT_ACCOUNT] = account
            preferences[MI_FIT_PASSWORD] = password
        }
    }

    /** 保存小米运动健康云会话凭据（登录成功或免密直连） */
    suspend fun saveMiFitCredentials(c: com.example.dianzicheng.data.sync.MiFitCredentials) {
        context.dataStore.edit { preferences ->
            preferences[MI_FIT_USER_ID] = c.userId
            preferences[MI_FIT_SSECURITY] = c.ssecurity
            preferences[MI_FIT_SERVICE_TOKEN] = c.serviceToken
            preferences[MI_FIT_PASS_TOKEN] = c.passToken
            preferences[MI_FIT_DEVICE_ID] = c.deviceId
            preferences[MI_FIT_REGION] = c.region
            preferences[MI_FIT_C_USER_ID] = c.cUserId
        }
    }

    /** 保存小米账号昵称与头像缓存 */
    suspend fun saveMiFitProfile(nickname: String, avatarBase64: String) {
        context.dataStore.edit { preferences ->
            if (nickname.isNotBlank()) preferences[MI_FIT_NICKNAME] = nickname
            if (avatarBase64.isNotBlank()) preferences[MI_FIT_AVATAR_BASE64] = avatarBase64
        }
    }

    /** 退出小米账号登录：清除凭据、账号密码与资料缓存，关闭自动同步（保留设备 ID 以维持设备信任） */
    suspend fun clearMiFitLogin() {
        context.dataStore.edit { preferences ->
            preferences.remove(MI_FIT_USER_ID)
            preferences.remove(MI_FIT_SSECURITY)
            preferences.remove(MI_FIT_SERVICE_TOKEN)
            preferences.remove(MI_FIT_PASS_TOKEN)
            preferences.remove(MI_FIT_REGION)
            preferences.remove(MI_FIT_C_USER_ID)
            preferences.remove(MI_FIT_ACCOUNT)
            preferences.remove(MI_FIT_PASSWORD)
            preferences.remove(MI_FIT_NICKNAME)
            preferences.remove(MI_FIT_AVATAR_BASE64)
            preferences[MI_FIT_SYNC_ENABLED] = false
        }
    }

    /** 只更新小米云 passToken（头像接口换取 passportapi 会话时小米会轮换） */
    suspend fun updateMiFitPassToken(token: String) {
        if (token.isBlank()) return
        context.dataStore.edit { preferences ->
            preferences[MI_FIT_PASS_TOKEN] = token
        }
    }

    /** 只更新小米云 serviceToken（会话刷新后） */
    suspend fun updateMiFitServiceToken(token: String) {
        context.dataStore.edit { preferences ->
            preferences[MI_FIT_SERVICE_TOKEN] = token
        }
    }

    /**
     * 读取或生成稳定的小米设备 ID（deviceId）。
     * 与源项目一致：稳定设备标识能减少小米对「账号密码登录」的二次验证要求。
     */
    suspend fun ensureMiFitDeviceId(): String {
        val data = context.dataStore.data.first()
        val existing = data[MI_FIT_DEVICE_ID]?.takeIf { it.isNotBlank() }
        if (existing != null) return existing
        val generated = com.example.dianzicheng.data.sync.MiFitnessAuth.generateDeviceId()
        context.dataStore.edit { preferences ->
            preferences[MI_FIT_DEVICE_ID] = generated
        }
        return generated
    }

    /** 保存上次查看历史记录明细的时间戳 */
    suspend fun saveLastViewedRecordsTime(timeMs: Long) {
        context.dataStore.edit { preferences ->
            preferences[LAST_VIEWED_RECORDS_TIME] = timeMs
        }
    }

    /** 保存上次手动选择的成员 ID；传 null 表示「全员智能自动匹配」 */
    suspend fun saveSelectedMemberId(memberId: String?) {
        context.dataStore.edit { preferences ->
            if (memberId == null) {
                preferences.remove(SELECTED_MEMBER_ID)
            } else {
                preferences[SELECTED_MEMBER_ID] = memberId
            }
        }
    }

    /** 保存趋势页上次筛选的成员 ID；传 null=从未选择，空串=「全部成员」 */
    suspend fun saveTrendSelectedMemberId(memberId: String?) {
        context.dataStore.edit { preferences ->
            if (memberId == null) {
                preferences.remove(TREND_SELECTED_MEMBER_ID)
            } else {
                preferences[TREND_SELECTED_MEMBER_ID] = memberId
            }
        }
    }

    /** 保存体重显示单位 */
    suspend fun saveWeightUnit(unit: com.example.dianzicheng.domain.WeightUnit) {
        context.dataStore.edit { preferences ->
            preferences[WEIGHT_UNIT] = unit.name
        }
    }

    /** 保存首页数字刷新速度 */
    suspend fun saveRefreshSpeed(speed: com.example.dianzicheng.domain.RefreshSpeed) {
        context.dataStore.edit { preferences ->
            preferences[REFRESH_SPEED] = speed.name
        }
    }

    // ── 本地备份 / 恢复 ───────────────────────────────────────────────────────

    /**
     * 读取需要写入备份文件的偏好项。
     * 刻意不包含 WebDAV / Zepp Life 凭据，避免备份文件泄露密码与 Token。
     */
    suspend fun backupSnapshot(): BackupPreferences {
        val p = context.dataStore.data.first()
        return BackupPreferences(
            weightUnit = p[WEIGHT_UNIT] ?: "KG",
            selectedScaleModel = p[SELECTED_SCALE_MODEL] ?: "AUTO",
            selectedBodyAlgorithm = p[SELECTED_BODY_ALGORITHM] ?: "COMMERCIAL",
            healthConnectEnabled = p[HEALTH_CONNECT_ENABLED] ?: false,
            zeppLifeSyncEnabled = p[ZEPP_LIFE_SYNC_ENABLED] ?: false,
            selectedMemberId = p[SELECTED_MEMBER_ID]
        )
    }

    /** 从备份文件恢复偏好项；只覆盖文件中存在的字段，不修改任何凭据。 */
    suspend fun restoreBackupPreferences(snapshot: BackupPreferences) {
        context.dataStore.edit { preferences ->
            val unit = runCatching {
                com.example.dianzicheng.domain.WeightUnit.valueOf(snapshot.weightUnit)
            }.getOrNull()
            if (unit != null) preferences[WEIGHT_UNIT] = unit.name
            preferences[SELECTED_SCALE_MODEL] = snapshot.selectedScaleModel
            preferences[SELECTED_BODY_ALGORITHM] = snapshot.selectedBodyAlgorithm
            preferences[HEALTH_CONNECT_ENABLED] = snapshot.healthConnectEnabled
            preferences[ZEPP_LIFE_SYNC_ENABLED] = snapshot.zeppLifeSyncEnabled
            if (snapshot.selectedMemberId == null) {
                preferences.remove(SELECTED_MEMBER_ID)
            } else {
                preferences[SELECTED_MEMBER_ID] = snapshot.selectedMemberId
            }
        }
    }
}
