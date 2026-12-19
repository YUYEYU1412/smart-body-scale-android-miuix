package com.example.dianzicheng.data.sync

import android.content.Context
import android.content.Intent
import com.example.dianzicheng.domain.BodyMeasurement
import org.json.JSONObject

/**
 * 对外数据广播（参考实现，无侵入）。
 *
 * 称重数据（含阻抗）最终落库后，把完整体成分数据以显式广播发出，
 * 让第三方同步 App 无需 hook、无需 root 读数据库即可拿到数据。
 *
 * 设计要点：
 * - 显式广播（指定接收方包名），Android 8+ 可靠且安全可控；
 * - identity 命名对齐 openScale 生态的 `builtin.*` 约定，下游可一套代码对接多个数据源；
 * - 单位统一：体重/肌肉/骨量/去脂体重为 kg，体脂/水分/蛋白为 %；
 * - 携带测量 id 供下游幂等去重，避免两段式写入重复同步；
 * - 单向通知，失败不影响主流程。
 *
 * 接入方式：在 ScaleViewModel.scheduleHealthSync() 的防抖块末尾调用
 *     externalSyncBroadcaster?.broadcast(measurement)
 * 建议由用户开关控制是否调用（默认关闭）。
 */
class ExternalSyncBroadcaster(private val context: Context) {

    companion object {
        const val ACTION_MEASUREMENT_SYNC = "com.example.dianzicheng.action.MEASUREMENT_SYNC"
        const val EXTRA_VERSION = "version"
        const val EXTRA_ID = "id"
        const val EXTRA_TIMESTAMP_MS = "timestamp_ms"
        const val EXTRA_VALUES_JSON = "values_json"
        const val PROTOCOL_VERSION = 1

        /** 目标同步 App 包名；为空时用隐式广播（仅建议用于调试，生产应显式指定）。 */
        const val TARGET_PACKAGE = ""
    }

    /**
     * 广播一条测量结果。
     *
     * @param measurement 已落库的最终测量数据（应为阻抗补全后的完整记录）
     * @param targetPackage 接收方包名；为空则使用 [TARGET_PACKAGE]
     * @return 是否成功发出
     */
    fun broadcast(measurement: BodyMeasurement, targetPackage: String = TARGET_PACKAGE): Boolean {
        return try {
            val values = JSONObject().apply {
                put("builtin.weight", measurement.weightKg)
                put("builtin.body_fat", measurement.bodyFatPct)
                put("builtin.water", measurement.waterPct)
                put("builtin.muscle", measurement.muscleKg)
                put("builtin.protein", measurement.proteinPct)
                put("builtin.bone", measurement.boneMassKg)
                put("builtin.bmi", measurement.bmi)
                // 去脂体重 = 肌肉量 + 骨量（本项目口径），供下游按需使用
                put("builtin.lbm", measurement.muscleKg + measurement.boneMassKg)
                put("builtin.impedance", measurement.impedanceOhm)
            }

            val intent = Intent(ACTION_MEASUREMENT_SYNC).apply {
                putExtra(EXTRA_VERSION, PROTOCOL_VERSION)
                putExtra(EXTRA_ID, measurement.id)
                putExtra(EXTRA_TIMESTAMP_MS, measurement.measuredAtEpochMs)
                putExtra(EXTRA_VALUES_JSON, values.toString())
                if (targetPackage.isNotBlank()) setPackage(targetPackage)
            }
            context.sendBroadcast(intent)
            true
        } catch (e: Exception) {
            // 单向通知，失败静默，绝不阻断主流程
            false
        }
    }
}
