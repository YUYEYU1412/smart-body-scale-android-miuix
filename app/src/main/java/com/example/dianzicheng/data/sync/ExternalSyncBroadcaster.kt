package com.example.dianzicheng.data.sync

import android.content.Context
import android.content.Intent
import com.example.dianzicheng.domain.BodyMeasurement
import org.json.JSONObject

/**
 * 对外数据广播（参考实现，无侵入）。
 *
 * 称重数据（含阻抗）「最终落库」后，把完整体成分数据以显式广播发出，
 * 让第三方同步 App 无需 hook、无需 root 读数据库即可拿到数据。
 *
 * 设计要点：
 * - 显式广播（可指定接收方包名），Android 8+ 可靠且安全可控；
 * - identity 命名对齐 openScale 生态的 `builtin.*` 约定，下游可一套代码对接多个数据源；
 * - 单位统一：体重/肌肉/骨量/去脂体重为 kg，体脂/水分/蛋白为 %；
 * - 携带测量 id 与时间戳供下游幂等去重，避免两段式写入重复同步；
 * - 单向通知，失败静默，绝不阻断主流程。
 *
 * 【关键：调用时机】本项目对阿福等秤采用「两段式保存」：体重稳定先存纯体重
 * (impedance=0)，约 6~15s 后阻抗到达再覆盖为完整记录。因此**不要在 2 秒防抖里
 * 直接调用本类**——那一刻阻抗通常还没到，下游只会收到纯体重。
 * 正确做法：等待「完整体成分确定」后再广播，见随附文档《两段式触发接入示例》：
 *   - 带体成分（阻抗/体脂/肌肉等任一 > 0）→ 立即广播完整数据；
 *   - 只有体重 → 延迟等待第二段，期间若有完整数据到达则取消等待；超时仍未到
 *     才降级广播纯体重（只测体重/穿袜场景）。
 * 无论哪条路径，同一次称重最多广播一条，且优先是完整数据。
 *
 * 接入方式（示意）：
 *   externalSyncBroadcaster.broadcast(measurement)   // 仅在最终完整数据落库后调用
 */
class ExternalSyncBroadcaster(private val context: Context) {

    companion object {
        const val ACTION_MEASUREMENT_SYNC = "com.example.dianzicheng.action.MEASUREMENT_SYNC"
        const val EXTRA_VERSION = "version"
        const val EXTRA_ID = "id"
        const val EXTRA_TIMESTAMP_MS = "timestamp_ms"
        const val EXTRA_VALUES_JSON = "values_json"
        const val PROTOCOL_VERSION = 1

        /**
         * 默认接收方包名。为空表示隐式广播（便于第三方自行声明接收）。
         * 若希望只发给特定同步 App，可在此写死其包名，或调用 broadcast 时传入。
         */
        const val TARGET_PACKAGE = ""

        /** 判断一条测量是否含体成分（第二段是否已完成）。供发送端判断调用时机。 */
        @JvmStatic
        fun hasBodyComposition(m: BodyMeasurement): Boolean =
            m.impedanceOhm > 0.0 || m.bodyFatPct > 0.0 || m.muscleKg > 0.0 ||
                m.waterPct > 0.0 || m.proteinPct > 0.0 || m.boneMassKg > 0.0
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
