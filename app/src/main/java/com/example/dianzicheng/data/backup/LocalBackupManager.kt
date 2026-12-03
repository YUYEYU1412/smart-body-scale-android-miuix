package com.example.dianzicheng.data.backup

import android.content.Context
import android.net.Uri
import com.example.dianzicheng.data.local.PreferenceManager
import com.example.dianzicheng.data.local.ScaleDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 本地文件备份 / 恢复。
 *
 * 使用 Android Storage Access Framework（ACTION_CREATE_DOCUMENT / ACTION_OPEN_DOCUMENT），
 * 不需要 READ/WRITE_EXTERNAL_STORAGE 运行时权限，用户可把备份存到手机存储、
 * 网盘或任何系统文件选择器能访问的位置。
 *
 * 导入采用「合并」策略：按主键幂等覆盖，同名成员复用本地 ID，不删除任何现有数据。
 */
class LocalBackupManager(
    private val context: Context,
    private val dao: ScaleDao,
    private val preferenceManager: PreferenceManager
) {

    /** 导出到用户选择的 URI，返回可直接展示的结果文案。 */
    suspend fun exportTo(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val members = dao.getMembersList()
            val measurements = dao.getAllMeasurementsList()
            val json = BackupJsonCodec.encode(
                members = members,
                measurements = measurements,
                preferences = preferenceManager.backupSnapshot(),
                appVersion = APP_VERSION
            )
            val output = context.contentResolver.openOutputStream(uri)
                ?: return@withContext Result.failure(Exception("无法写入所选文件，请检查存储权限或换个位置"))
            output.use { stream ->
                stream.write(json.toByteArray(Charsets.UTF_8))
                stream.flush()
            }
            Result.success("备份完成：${members.size} 位成员、${measurements.size} 条记录")
        } catch (e: Exception) {
            Result.failure(Exception("导出失败：${e.localizedMessage ?: "未知错误"}"))
        }
    }

    /** 从用户选择的 JSON 文件导入（合并模式，不删除现有数据）。 */
    suspend fun importFrom(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(Exception("无法读取所选文件"))
            val text = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (text.isBlank()) return@withContext Result.failure(Exception("备份文件是空的"))

            val payload = BackupJsonCodec.decode(text)

            // 与 WebDAV 恢复一致：同名成员复用本地 ID，避免同一成员被拆成两条。
            val existingMembers = dao.getMembersList()
            val nameToLocalId = existingMembers
                .groupBy { it.name.trim() }
                .mapValues { (_, list) -> list.first().id }
            // 同名合并保留本地成员资料，避免导入缺字段覆盖本地真实年龄
            val localById = existingMembers.associateBy { it.id }
            val idRemap = HashMap<String, String>()

            val mergedMembers = payload.members
                .distinctBy { it.id }
                .map { imported ->
                    val mergedId = nameToLocalId[imported.name.trim()] ?: imported.id
                    idRemap[imported.id] = mergedId
                    // 同名成员直接复用本地实体（保留出生日期/身高/性别等），否则用导入实体
                    localById[mergedId] ?: imported.copy(id = mergedId)
                }
                .distinctBy { it.id }

            val knownMemberIds = existingMembers.map { it.id }.toSet() + mergedMembers.map { it.id }
            val mergedMeasurements = payload.measurements
                .distinctBy { it.id }
                .map { imported ->
                    val remapped = imported.memberId?.let { idRemap[it] ?: it }
                    val validMemberId = remapped?.takeIf { it in knownMemberIds }
                    imported.copy(memberId = validMemberId)
                }

            // 单事务写入：成员与测量记录要么全部成功，要么全部回滚。
            dao.restoreAll(mergedMembers, mergedMeasurements)
            payload.preferences?.let { preferenceManager.restoreBackupPreferences(it) }

            val skippedText = if (payload.skipped > 0) "，跳过 ${payload.skipped} 条无效数据" else ""
            Result.success(
                "导入完成：${mergedMembers.size} 位成员、${mergedMeasurements.size} 条记录" +
                    "（合并模式，未删除现有数据$skippedText）"
            )
        } catch (e: Exception) {
            Result.failure(Exception("导入失败：${e.localizedMessage ?: "未知错误"}"))
        }
    }

    private companion object {
        // 与 app/build.gradle.kts 的 versionName 保持一致；仅作为备份元信息，不参与校验。
        const val APP_VERSION = "2.4.0"
    }
}
