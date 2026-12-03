package com.example.dianzicheng.domain

import kotlin.math.roundToInt

/**
 * 体型判定（Physique Rating / 体型九宫格）。
 *
 * 依据 TANITA 官方「體型判定」标准：以肌肉量（X 轴）与体脂率（Y 轴）两个维度，
 * 各自相对「平均/标准」分为低/中/高三档，组合成 9 种体型。
 * 数据源：哥伦比亚大学 (New York) 与 TANITA 研究所 (Tokyo)，见 tanita 官方说明。
 *
 * 本 App 无「人群平均值」数据库，故用自身参考区间的标准档做分界：
 * - 体脂率：低于标准下限 = 低体脂；标准区间内 = 平均；高于标准上限 = 高体脂。
 * - 肌肉量：换算为「肌肉率 = 肌肉量 ÷ 体重」，相对本 App 标准肌肉率区间分低/中/高。
 *
 * 该结果仅作健康管理参考，不构成医疗诊断。
 */

/** 体脂维度三档。 */
enum class FatLevel(val label: String) {
    LOW("低体脂"), MIDDLE("平均体脂"), HIGH("高体脂")
}

/** 肌肉维度三档。 */
enum class MuscleLevel(val label: String) {
    LOW("肌肉偏少"), MIDDLE("标准肌肉"), HIGH("肌肉发达")
}

/**
 * 9 种体型，命名对齐常见体脂秤（TANITA / 小米体脂秤）九宫格。
 * [fat] / [muscle] 为所在的维度档位组合，保证 9 种一一对应。
 */
enum class BodyType(
    val title: String,
    val fat: FatLevel,
    val muscle: MuscleLevel,
    val summary: String,
    val advice: String,
) {
    SKINNY(
        "偏瘦型", FatLevel.LOW, MuscleLevel.LOW,
        "体脂率低、肌肉量也偏少，看起来偏瘦但缺乏线条与力量。",
        "在营养均衡基础上适当增加热量与优质蛋白，配合力量训练适度增肌，避免只靠少吃维持体重。"
    ),
    LEAN_MUSCLE(
        "偏瘦肌肉型", FatLevel.LOW, MuscleLevel.MIDDLE,
        "体脂率低、肌肉量适中，身形清瘦紧致。",
        "保持当前饮食与运动习惯，继续适量力量训练维持肌肉，避免长期热量不足导致肌肉流失。"
    ),
    ATHLETIC(
        "健美肌肉型", FatLevel.LOW, MuscleLevel.HIGH,
        "体脂率低且肌肉量高，是长期锻炼者的理想体型（肌肉发达型）。",
        "维持规律的力量训练与充足蛋白摄入，注意拉伸与休息；体脂不宜再过低，保持身体机能。"
    ),
    UNDER_EXERCISED(
        "缺乏运动型", FatLevel.MIDDLE, MuscleLevel.LOW,
        "体脂率处于平均范围，但肌肉量偏低，多因久坐少动（运动不足型）。",
        "每周增加 2~3 次力量训练（深蹲、弹力带、哑铃）并减少久坐，逐步提升肌肉量。"
    ),
    STANDARD(
        "标准型", FatLevel.MIDDLE, MuscleLevel.MIDDLE,
        "体脂率与肌肉量均处于平均范围，体态均衡。",
        "保持规律作息、每周约 150 分钟中等强度有氧与 2 次力量训练，维持当前良好状态。"
    ),
    STANDARD_MUSCLE(
        "标准肌肉型", FatLevel.MIDDLE, MuscleLevel.HIGH,
        "体脂率平均、肌肉量高于一般水平，线条较好（运动者体型）。",
        "继续保持力量训练与蛋白摄入，配合有氧维持体脂，塑造更清晰的线条。"
    ),
    HIDDEN_OBESITY(
        "隐性肥胖型", FatLevel.HIGH, MuscleLevel.LOW,
        "外观看起来不胖，但体脂率偏高、肌肉量少（瘦胖子 / 小型肥胖）。",
        "优先减脂：控制总热量与精制糖，配合力量训练保留并增加肌肉，避免只看体重数字。"
    ),
    OBESE(
        "偏胖型", FatLevel.HIGH, MuscleLevel.MIDDLE,
        "体脂率偏高、肌肉量平平，脂肪明显超标（肥胖型 / 中型肥胖）。",
        "以有氧运动为主每周 150~300 分钟，配合抗阻训练；减少油炸、高糖与酒精，循序渐进减脂。"
    ),
    STOCKY(
        "结实型偏胖", FatLevel.HIGH, MuscleLevel.HIGH,
        "体脂率与肌肉量都偏高，体格结实（大型肥胖 / 体格结实型）。",
        "在保留肌肉的前提下减脂：热量适度缺口、力量训练维持肌肉，增加有氧降低体脂率。"
    );

    companion object {
        /** 按体脂档 + 肌肉档查表得到 9 型之一。 */
        fun of(fat: FatLevel, muscle: MuscleLevel): BodyType = entries.first { it.fat == fat && it.muscle == muscle }
    }
}

/** 一次体型评估结果。 */
data class BodyTypeEvaluation(
    val type: BodyType,
    val fatLevel: FatLevel,
    val muscleLevel: MuscleLevel,
    val bodyFatPct: Double,
    val muscleRatioPct: Double,
)

object BodyTypeClassifier {

    /**
     * 依据体脂率与肌肉量评估体型。
     * 肌肉率按本 App「去脂软组织」口径 = 肌肉量 ÷ 体重，与 [MetricCatalog] 肌肉量标准一致。
     */
    fun evaluate(
        bodyFatPct: Double,
        muscleKg: Double,
        weightKg: Double,
        sex: Sex = Sex.MALE,
        age: Int = 30,
    ): BodyTypeEvaluation? {
        if (bodyFatPct <= 0.0 || muscleKg <= 0.0 || weightKg <= 0.0) return null
        val muscleRatio = muscleKg / weightKg * 100.0

        // 体脂标准区间（与 MetricCatalog.bodyFatReference 一致，含 60 岁以上的放宽）
        val elderBonus = if (age >= 60) 2.0 else 0.0
        val (fatLow, fatHigh) = if (sex == Sex.MALE) {
            10.0 to (20.0 + elderBonus)
        } else {
            18.0 to (28.0 + elderBonus)
        }
        val fatLevel = when {
            bodyFatPct < fatLow -> FatLevel.LOW
            bodyFatPct < fatHigh -> FatLevel.MIDDLE
            else -> FatLevel.HIGH
        }

        // 肌肉率标准区间（与 MetricCatalog.muscleReference 一致：去脂软组织占体重比例）
        val (muscleLow, muscleHigh) = if (sex == Sex.MALE) 70.0 to 86.0 else 66.0 to 80.0
        val muscleLevel = when {
            muscleRatio < muscleLow -> MuscleLevel.LOW
            muscleRatio < muscleHigh -> MuscleLevel.MIDDLE
            else -> MuscleLevel.HIGH
        }

        return BodyTypeEvaluation(
            type = BodyType.of(fatLevel, muscleLevel),
            fatLevel = fatLevel,
            muscleLevel = muscleLevel,
            bodyFatPct = bodyFatPct,
            muscleRatioPct = muscleRatio.roundToInt().toDouble(),
        )
    }
}
