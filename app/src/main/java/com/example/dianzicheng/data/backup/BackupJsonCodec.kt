package com.example.dianzicheng.data.backup

import com.example.dianzicheng.data.local.MemberEntity
import com.example.dianzicheng.data.local.MeasurementEntity
import com.example.dianzicheng.domain.Sex
import org.json.JSONArray
import org.json.JSONObject

/**
 * 本地备份文件中保存的偏好设置。
 *
 * 只保存非敏感展示/算法选项；WebDAV 账号密码、Zepp Life 密码与 AppToken 等
 * 凭据一律不写入备份文件，避免用户把备份发给别人时泄露密钥。
 */
data class BackupPreferences(
    val weightUnit: String = "KG",
    val selectedScaleModel: String = "AUTO",
    val selectedBodyAlgorithm: String = "COMMERCIAL",
    val healthConnectEnabled: Boolean = false,
    val zeppLifeSyncEnabled: Boolean = false,
    val selectedMemberId: String? = null
)

/**
 * 一次备份的完整内容。
 *
 * @param skipped 解析时因字段非法被跳过的条目数（不会让整个备份失败）
 */
data class BackupPayload(
    val members: List<MemberEntity>,
    val measurements: List<MeasurementEntity>,
    val preferences: BackupPreferences?,
    val exportedAt: Long,
    val appVersion: String?,
    val skipped: Int = 0
)

/**
 * 备份文件的 JSON 编解码器。
 *
 * 格式与既有 WebDAV 备份保持一致（version / exportedAt / members / measurements），
 * 额外增加 format、appVersion 和 settings，因此旧的 WebDAV 备份 JSON 也能直接导入。
 * 使用 org.json（Android 平台自带），不新增第三方依赖。
 */
object BackupJsonCodec {

    const val FORMAT = "smart-body-scale-backup"
    const val VERSION = 1

    fun encode(
        members: List<MemberEntity>,
        measurements: List<MeasurementEntity>,
        preferences: BackupPreferences?,
        exportedAt: Long = System.currentTimeMillis(),
        appVersion: String? = null
    ): String {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("version", VERSION)
        root.put("exportedAt", exportedAt)
        if (!appVersion.isNullOrBlank()) root.put("appVersion", appVersion)

        val membersArray = JSONArray()
        members.forEach { m ->
            membersArray.put(JSONObject().apply {
                put("id", m.id)
                put("name", m.name)
                put("sex", m.sex.name)
                put("heightCm", m.heightCm)
                put("birthDateEpochMs", m.birthDateEpochMs)
                put("referenceWeightKg", m.referenceWeightKg)
            })
        }
        root.put("members", membersArray)

        val measurementsArray = JSONArray()
        measurements.forEach { m ->
            measurementsArray.put(JSONObject().apply {
                put("id", m.id)
                put("measuredAtEpochMs", m.measuredAtEpochMs)
                put("weightKg", m.weightKg)
                put("impedanceOhm", m.impedanceOhm)
                put("bmi", m.bmi)
                put("bodyFatPct", m.bodyFatPct)
                put("muscleKg", m.muscleKg)
                put("waterPct", m.waterPct)
                put("proteinPct", m.proteinPct)
                put("boneMassKg", m.boneMassKg)
                put("memberId", m.memberId ?: JSONObject.NULL)
                put("memberNameSnapshot", m.memberNameSnapshot ?: JSONObject.NULL)
                put("ageUsed", m.ageUsed)
                put("heightCmUsed", m.heightCmUsed)
                put("algorithmId", m.algorithmId)
                put("recalcCount", m.recalcCount)
                put("lastRecalcAtEpochMs", m.lastRecalcAtEpochMs)
            })
        }
        root.put("measurements", measurementsArray)

        if (preferences != null) {
            root.put("settings", JSONObject().apply {
                put("weightUnit", preferences.weightUnit)
                put("selectedScaleModel", preferences.selectedScaleModel)
                put("selectedBodyAlgorithm", preferences.selectedBodyAlgorithm)
                put("healthConnectEnabled", preferences.healthConnectEnabled)
                put("zeppLifeSyncEnabled", preferences.zeppLifeSyncEnabled)
                put("selectedMemberId", preferences.selectedMemberId ?: JSONObject.NULL)
            })
        }
        return root.toString(2)
    }

    /**
     * 解析备份文件。格式错误、版本过高抛 [IllegalArgumentException]，
     * 单条记录字段非法则跳过并计入 [BackupPayload.skipped]。
     */
    fun decode(json: String): BackupPayload {
        val root = try {
            JSONObject(json)
        } catch (e: Exception) {
            throw IllegalArgumentException("不是有效的 JSON 备份文件：${e.localizedMessage ?: "格式错误"}")
        }

        val format = root.optString("format", "")
        if (format.isNotBlank() && format != FORMAT) {
            throw IllegalArgumentException("不是体重秤备份文件（format=$format）")
        }
        val version = try {
            root.optInt("version", VERSION)
        } catch (e: Exception) {
            throw IllegalArgumentException("备份文件版本号无效")
        }
        if (version > VERSION) {
            throw IllegalArgumentException("备份文件版本 $version 较新，请升级应用后再导入")
        }
        if (version < 1) throw IllegalArgumentException("备份文件版本号无效")

        val membersArray = root.optJSONArray("members") ?: JSONArray()
        val measurementsArray = root.optJSONArray("measurements") ?: JSONArray()
        var skipped = 0

        val members = mutableListOf<MemberEntity>()
        for (i in 0 until membersArray.length()) {
            val obj = try {
                membersArray.getJSONObject(i)
            } catch (e: Exception) {
                skipped++
                continue
            }
            val id = obj.optString("id", "")
            val name = obj.optString("name", "")
            if (id.isBlank() || name.isBlank()) {
                skipped++
                continue
            }
            val sex = runCatching { Sex.valueOf(obj.optString("sex", "MALE")) }.getOrDefault(Sex.MALE)
            members.add(
                MemberEntity(
                    id = id,
                    name = name,
                    sex = sex,
                    heightCm = finiteOrDefault(obj.optDouble("heightCm"), 170.0),
                    birthDateEpochMs = obj.optLong("birthDateEpochMs", 946656000000L),
                    referenceWeightKg = finiteOrDefault(obj.optDouble("referenceWeightKg"), 0.0)
                )
            )
        }

        val measurements = mutableListOf<MeasurementEntity>()
        for (i in 0 until measurementsArray.length()) {
            val obj = try {
                measurementsArray.getJSONObject(i)
            } catch (e: Exception) {
                skipped++
                continue
            }
            val id = obj.optString("id", "")
            val weightKg = finiteOrDefault(obj.optDouble("weightKg"), 0.0)
            if (id.isBlank() || weightKg <= 0.0) {
                skipped++
                continue
            }
            val memberId = if (obj.isNull("memberId")) null else obj.optString("memberId").takeIf { it.isNotBlank() }
            val memberNameSnapshot = if (obj.isNull("memberNameSnapshot")) {
                null
            } else {
                obj.optString("memberNameSnapshot").takeIf { it.isNotBlank() }
            }
            measurements.add(
                MeasurementEntity(
                    id = id,
                    measuredAtEpochMs = obj.optLong("measuredAtEpochMs", System.currentTimeMillis()),
                    weightKg = weightKg,
                    impedanceOhm = finiteOrDefault(obj.optDouble("impedanceOhm"), 0.0),
                    bmi = finiteOrDefault(obj.optDouble("bmi"), 0.0),
                    bodyFatPct = finiteOrDefault(obj.optDouble("bodyFatPct"), 0.0),
                    muscleKg = finiteOrDefault(obj.optDouble("muscleKg"), 0.0),
                    waterPct = finiteOrDefault(obj.optDouble("waterPct"), 0.0),
                    proteinPct = finiteOrDefault(obj.optDouble("proteinPct"), 0.0),
                    boneMassKg = finiteOrDefault(obj.optDouble("boneMassKg"), 0.0),
                    memberId = memberId,
                    memberNameSnapshot = memberNameSnapshot,
                    ageUsed = obj.optInt("ageUsed", 0),
                    heightCmUsed = finiteOrDefault(obj.optDouble("heightCmUsed"), 0.0),
                    algorithmId = obj.optString("algorithmId", ""),
                    recalcCount = obj.optInt("recalcCount", 0),
                    lastRecalcAtEpochMs = obj.optLong("lastRecalcAtEpochMs", 0L)
                )
            )
        }

        val settingsObj = root.optJSONObject("settings")
        val preferences = if (settingsObj == null) {
            null
        } else {
            BackupPreferences(
                weightUnit = settingsObj.optString("weightUnit", "KG"),
                selectedScaleModel = settingsObj.optString("selectedScaleModel", "AUTO"),
                selectedBodyAlgorithm = settingsObj.optString("selectedBodyAlgorithm", "COMMERCIAL"),
                healthConnectEnabled = settingsObj.optBoolean("healthConnectEnabled", false),
                zeppLifeSyncEnabled = settingsObj.optBoolean("zeppLifeSyncEnabled", false),
                selectedMemberId = if (settingsObj.isNull("selectedMemberId")) {
                    null
                } else {
                    settingsObj.optString("selectedMemberId").takeIf { it.isNotBlank() }
                }
            )
        }

        return BackupPayload(
            members = members,
            measurements = measurements,
            preferences = preferences,
            exportedAt = root.optLong("exportedAt", 0L),
            appVersion = root.optString("appVersion", "").takeIf { it.isNotBlank() },
            skipped = skipped
        )
    }

    private fun finiteOrDefault(value: Double, default: Double): Double =
        if (value.isNaN() || value.isInfinite()) default else value
}
