package com.example.dianzicheng.domain

import kotlin.math.roundToInt

/**
 * 身体指标参考区间与解读文案。
 *
 * 用于：
 * - 首页「本次体成分分析」点击指标 → 指标详情页（分段区间条 + 指标解释 + 分析/运动/饮食建议）
 * - 历史趋势页「需关注指标」卡（标准区间条 + 当前值差距）
 *
 * 区间取中国成年人常用参考值（BMI 采用中国标准 18.5/24/28），
 * 体脂率按性别区分，其余为行业通用宽泛区间，仅作健康参考，不构成医疗诊断。
 */
enum class MetricKey(val label: String, val unit: String) {
    WEIGHT("体重", "kg"),
    BMI("BMI", ""),
    BODY_FAT("体脂率", "%"),
    WATER("水分", "%"),
    MUSCLE("肌肉量", "kg"),
    PROTEIN("蛋白质", "%"),
    BONE("骨量", "kg"),
}

/** 单个等级区间：[min, max) 为正常分段，末段 max = Double.MAX_VALUE。 */
data class MetricBand(
    val min: Double,
    val max: Double,
    val label: String,
    /** 0=偏低/偏瘦(蓝) 1=标准(绿) 2=偏高/偏胖(黄) 3=过高/肥胖(橙红) */
    val tone: Int,
)

/** 指标的完整定义与解读。 */
data class MetricReference(
    val key: MetricKey,
    /** 分段参考区间（按从小到大排列，首尾开闭区间覆盖全部实数） */
    val bands: List<MetricBand>,
    /** 坐标刻度范围（区间条显示用） */
    val scaleMin: Double,
    val scaleMax: Double,
    /** 指标解释 */
    val explanation: String,
    /** 通用分析文案（结合当前等级可再补充） */
    val analysis: String,
    val exerciseAdvice: String,
    val dietAdvice: String,
)

/** 一次评估结果。 */
data class MetricEvaluation(
    val key: MetricKey,
    val value: Double,
    val band: MetricBand,
    val bandIndex: Int,
    /** 当前值在 [scaleMin, scaleMax] 上的位置 0..1，用于区间条游标 */
    val progress: Float,
) {
    val isHealthy: Boolean get() = band.tone == 1
}

object MetricCatalog {

    /** 各指标参考定义。sex/age/weight/height 用于按人群选择区间。 */
    fun referenceFor(
        key: MetricKey,
        sex: Sex = Sex.MALE,
        age: Int = 30,
        weightKg: Double = 70.0,
        heightCm: Double = 170.0,
    ): MetricReference = when (key) {
        MetricKey.WEIGHT -> weightReference(heightCm)
        MetricKey.BMI -> bmiReference()
        MetricKey.BODY_FAT -> bodyFatReference(sex, age)
        MetricKey.WATER -> waterReference(sex)
        MetricKey.MUSCLE -> muscleReference(sex, weightKg)
        MetricKey.PROTEIN -> proteinReference()
        MetricKey.BONE -> boneReference(weightKg)
    }

    private fun weightReference(heightCm: Double): MetricReference {
        val h = if (heightCm in 100.0..220.0) heightCm / 100.0 else 1.70
        // 以 BMI 18.5/24/28 换算到体重区间
        val low = 18.5 * h * h
        val normal = 24.0 * h * h
        val high = 28.0 * h * h
        return MetricReference(
            key = MetricKey.WEIGHT,
            bands = listOf(
                MetricBand(Double.NEGATIVE_INFINITY, low, "偏瘦", 0),
                MetricBand(low, normal, "标准", 1),
                MetricBand(normal, high, "偏胖", 2),
                MetricBand(high, Double.MAX_VALUE, "肥胖", 3),
            ),
            scaleMin = (low * 0.7).roundToInt().toDouble(),
            scaleMax = (high * 1.25).roundToInt().toDouble(),
            explanation = "体重是指人体各部分的重量总和。它受年龄、性别、种族、遗传及地理环境的影响，是在不断变化的，在某一个时期内相对稳定。",
            analysis = "体重是反映能量平衡最直观的指标。结合身高计算的 BMI 能更好判断是否处于健康范围。体重短期波动多由水分、饮食和排便引起，长期趋势更有参考意义。",
            exerciseAdvice = "保持每周 150 分钟以上中等强度有氧运动（快走、骑行、慢跑），配合每周 2 次力量训练，有助于维持健康体重和肌肉量。",
            dietAdvice = "规律三餐、控制高热量零食与含糖饮料，保证优质蛋白和膳食纤维摄入，主食粗细搭配，避免长期节食导致肌肉流失。",
        )
    }

    private fun bmiReference() = MetricReference(
        key = MetricKey.BMI,
        bands = listOf(
            MetricBand(Double.NEGATIVE_INFINITY, 18.5, "偏瘦", 0),
            MetricBand(18.5, 24.0, "标准", 1),
            MetricBand(24.0, 28.0, "偏胖", 2),
            MetricBand(28.0, Double.MAX_VALUE, "肥胖", 3),
        ),
        scaleMin = 15.0,
        scaleMax = 35.0,
        explanation = "BMI（体质指数）= 体重(kg) ÷ 身高²(m²)，是衡量体重与身高比例、评估胖瘦程度的常用指标。根据中国成人标准，18.5~24 为正常 BMI 范围。",
        analysis = "BMI 偏高会增加高血压、糖尿病、脂肪肝等疾病风险；偏低则可能提示营养不足或肌肉量不足。BMI 不区分肌肉与脂肪，运动员等肌肉量高的人群需结合体脂率判断。",
        exerciseAdvice = "建议每周坚持中等强度有氧锻炼（跑步、跳绳、游泳），每次 30 分钟以上，并加入适量力量训练提高基础代谢。",
        dietAdvice = "控制总热量摄入，减少油炸与高糖食物，增加蔬菜、全谷物和优质蛋白；规律作息，避免暴饮暴食。",
    )

    private fun bodyFatReference(sex: Sex, age: Int): MetricReference {
        // 成年男性健康体脂约 10~20%，女性约 18~28%；随年龄略放宽
        val elderBonus = if (age >= 60) 2.0 else 0.0
        val (low, normal, high) = if (sex == Sex.MALE) {
            Triple(10.0, 20.0 + elderBonus, 25.0 + elderBonus)
        } else {
            Triple(18.0, 28.0 + elderBonus, 32.0 + elderBonus)
        }
        return MetricReference(
            key = MetricKey.BODY_FAT,
            bands = listOf(
                MetricBand(Double.NEGATIVE_INFINITY, low, "偏低", 0),
                MetricBand(low, normal, "标准", 1),
                MetricBand(normal, high, "偏高", 2),
                MetricBand(high, Double.MAX_VALUE, "肥胖", 3),
            ),
            scaleMin = 5.0,
            scaleMax = 45.0,
            explanation = "体脂率是体内脂肪重量占总体重的比例，是评估身体成分与肥胖程度的重要指标。男性健康范围约 10~20%，女性约 18~28%（随年龄略有放宽）。",
            analysis = "体脂率过高（尤其内脏脂肪）与心血管疾病、代谢综合征风险相关；过低则可能影响激素水平和免疫功能。体脂率比体重更能反映真实胖瘦。",
            exerciseAdvice = "以有氧运动为主（快走、慢跑、骑行、游泳），每周累计 150~300 分钟，配合抗阻训练提升肌肉量，帮助降低体脂率。",
            dietAdvice = "减少精制糖、油炸食品和酒精摄入，保证充足蛋白质与膳食纤维，采用均衡的低碳水、优质脂肪饮食，避免极端节食。",
        )
    }

    private fun waterReference(sex: Sex) = MetricReference(
        key = MetricKey.WATER,
        bands = listOf(
            MetricBand(Double.NEGATIVE_INFINITY, 50.0, "偏低", 0),
            MetricBand(50.0, 65.0, "标准", 1),
            MetricBand(65.0, Double.MAX_VALUE, "偏高", 2),
        ),
        scaleMin = 40.0,
        scaleMax = 75.0,
        explanation = "身体水分率指体内水分占体重的比例。成年男性一般约 55~65%，女性因脂肪比例较高一般约 50~60%。水分率与肌肉量密切相关。",
        analysis = "水分率偏低可能与肌肉量不足、脱水或体脂偏高有关；运动后大量出汗会暂时降低水分率。保持充足饮水有助于维持代谢与身体机能。",
        exerciseAdvice = "规律运动可提升肌肉量与水分率；运动前后注意补水，避免高温环境下长时间剧烈运动导致脱水。",
        dietAdvice = "每日饮水 1500~2000ml（视活动量调整），多吃含水丰富的蔬果，减少高盐、高糖饮料摄入。",
    )

    private fun muscleReference(sex: Sex, weightKg: Double): MetricReference {
        // 肌肉量占体重比例：男性约 45~55%，女性约 35~45%
        val ratioLow = if (sex == Sex.MALE) 0.40 else 0.32
        val ratioHigh = if (sex == Sex.MALE) 0.55 else 0.45
        val low = weightKg * ratioLow
        val high = weightKg * ratioHigh
        return MetricReference(
            key = MetricKey.MUSCLE,
            bands = listOf(
                MetricBand(Double.NEGATIVE_INFINITY, low, "偏低", 0),
                MetricBand(low, high, "标准", 1),
                MetricBand(high, Double.MAX_VALUE, "偏高", 2),
            ),
            scaleMin = (weightKg * 0.25).roundToInt().toDouble(),
            scaleMax = (weightKg * 0.70).roundToInt().toDouble(),
            explanation = "体脂秤显示的「肌肉量」是通过生物电阻抗估算的体重中除脂肪、骨量以外的去脂软组织总量，包含骨骼肌，也包含内脏平滑肌、心肌及肌肉中的水分与结缔组织等，并不等同于单纯的骨骼肌重量。参考范围按体重比例估算：男性约占 40~55%，女性约占 32~45%。",
            analysis = "肌肉量充足有助于提高基础代谢、保护关节与骨骼；肌肉量偏低（肌少症风险）与乏力、跌倒风险相关，老年人尤其需要关注。该值为电阻抗估算的去脂软组织，会随身体水分波动，宜长期观察趋势而非单次绝对值。",
            exerciseAdvice = "每周 2~3 次抗阻训练（深蹲、俯卧撑、弹力带、哑铃），循序渐进增加负荷，并保证蛋白质摄入促进肌肉合成。",
            dietAdvice = "保证每日优质蛋白摄入（约 1.0~1.2g/kg 体重），来源包括蛋、奶、鱼、瘦肉和豆制品，配合适量碳水化合物支持训练。",
        )
    }

    private fun proteinReference() = MetricReference(
        key = MetricKey.PROTEIN,
        bands = listOf(
            MetricBand(Double.NEGATIVE_INFINITY, 15.0, "偏低", 0),
            MetricBand(15.0, 20.0, "标准", 1),
            MetricBand(20.0, Double.MAX_VALUE, "偏高", 2),
        ),
        scaleMin = 10.0,
        scaleMax = 25.0,
        explanation = "蛋白质率指体内蛋白质含量占体重的比例，反映肌肉、器官和组织状况。成人一般约 16~20%。",
        analysis = "蛋白质是维持肌肉、免疫和修复组织的重要营养素。长期蛋白质不足会导致肌肉流失、免疫力下降；体成分中的蛋白质率过高并不常见，多与肌肉量较高有关。",
        exerciseAdvice = "结合力量训练提高蛋白质利用率，避免只做有氧导致肌肉与蛋白质同时流失。",
        dietAdvice = "每日摄入足量优质蛋白（蛋、奶、鱼虾、瘦肉、豆类），一般成人约 1.0~1.2g/kg 体重，肾病患者需遵医嘱。",
    )

    private fun boneReference(weightKg: Double): MetricReference {
        val low = weightKg * 0.025
        val high = weightKg * 0.055
        return MetricReference(
            key = MetricKey.BONE,
            bands = listOf(
                MetricBand(Double.NEGATIVE_INFINITY, low, "偏低", 0),
                MetricBand(low, high, "标准", 1),
                MetricBand(high, Double.MAX_VALUE, "偏高", 2),
            ),
            scaleMin = (weightKg * 0.015).roundToInt().toDouble(),
            scaleMax = (weightKg * 0.075).roundToInt().toDouble(),
            explanation = "骨量指骨骼矿物质的总重量，约占体重的 3~5%。骨量在成年后达到峰值，随年龄增长逐渐流失。",
            analysis = "骨量偏低提示骨质疏松风险，增加骨折概率；足够的钙、维生素 D 和负重运动有助于维持骨量。女性绝经后尤需关注。",
            exerciseAdvice = "进行适量负重运动（快走、慢跑、爬楼梯、力量训练）刺激骨骼，避免久坐不动。",
            dietAdvice = "保证钙摄入（牛奶、豆制品、深绿色蔬菜）和维生素 D（日晒、鱼肝油），减少过量咖啡因和碳酸饮料。",
        )
    }

    /**
     * issue #1：按当前指标所处档位返回更有针对性的运动/饮食建议。
     * tone：0=偏低/偏瘦，1=标准，2=偏高/偏胖，3=过高/肥胖。
     * 返回 Pair(运动建议, 饮食建议)；未覆盖的档位回退到指标通用建议。
     */
    fun adviceFor(key: MetricKey, tone: Int): Pair<String, String> {
        // 通用兜底：保持该项标准档建议
        val base = referenceFor(key)
        val default = base.exerciseAdvice to base.dietAdvice
        return when (key) {
            MetricKey.MUSCLE -> when (tone) {
                0 -> "以抗阻训练为主：每周 2~3 次深蹲、俯卧撑、弹力带、哑铃，从轻负荷循序渐进；减少纯有氧消耗。" to
                        "避免热量缺口过大，蛋白质每日约 1.2~1.6g/kg 体重，训练后搭配碳水与蛋白促进肌肉合成。"
                1 -> "抗阻训练每周 2~3 次，配合每周约 150 分钟中等强度有氧（快走、骑行、游泳），维持当前肌肉水平。" to
                        "蛋白质约 1.0~1.2g/kg 体重，蛋、奶、鱼、瘦肉、豆制品轮换摄入。"
                2 -> "肌肉量偏高多见于长期力量训练者，一般无需减肌；保持正常训练，注意拉伸与关节活动度，避免过量负荷受伤。" to
                        "蛋白质不必继续加量，维持约 1.2~1.6g/kg 体重即可，碳水摄入跟上训练量。"
                else -> default
            }
            MetricKey.BODY_FAT -> when (tone) {
                0 -> "体脂偏低者减少长时间有氧，侧重力量训练与适度休息，避免过度消耗。" to
                        "适当增加优质脂肪与总热量摄入（坚果、牛油果、深海鱼），保证蛋白质，避免长期热量不足。"
                1 -> "保持每周 150~300 分钟有氧，配合 2 次力量训练，维持当前体脂水平。" to
                        "均衡饮食，控制精制糖与油炸食品，保持足量蛋白与膳食纤维。"
                2 -> "以有氧运动为主（快走、慢跑、骑行、游泳），每周累计 150~300 分钟，配合抗阻训练降低体脂率。" to
                        "减少精制糖、油炸与酒精，采用均衡的低碳水、优质脂肪饮食，避免极端节食。"
                else -> "在医生或营养师指导下科学减脂，有氧与力量结合，循序渐进。" to
                        "严格控制总热量与高糖高脂食物，保证蛋白质与蔬果摄入，规律作息。"
            }
            MetricKey.WEIGHT, MetricKey.BMI -> when (tone) {
                0 -> "以力量训练为主适度增肌，减少长时间空腹有氧，配合充分休息。" to
                        "在营养均衡基础上适当增加热量与优质蛋白（蛋、奶、鱼、瘦肉），规律加餐。"
                1 -> "保持每周 150 分钟以上中等强度有氧，配合每周 2 次力量训练，维持健康体重。" to
                        "规律三餐，主食粗细搭配，保证优质蛋白与膳食纤维，避免高热量零食与含糖饮料。"
                2 -> "增加有氧运动量（快走、骑行、慢跑），每周 150~300 分钟，配合力量训练提高基础代谢。" to
                        "控制总热量，减少油炸与高糖食物，增加蔬菜、全谷物与优质蛋白，规律作息。"
                else -> "循序渐进增加运动量，优先低冲击有氧（快走、游泳、骑行），避免关节负担。" to
                        "显著减少高热量、高糖高脂食物，控制份量，保证蛋白与蔬果，必要时咨询医生或营养师。"
            }
            MetricKey.WATER -> when (tone) {
                0 -> "避免高温下长时间剧烈运动，运动前后注意补水。" to
                        "每日饮水 1500~2000ml，运动出汗后额外补充，多吃含水丰富的蔬果。"
                1 -> "保持规律运动与充足饮水，维持当前水分水平。" to
                        "每日饮水约 1500~2000ml，减少高盐高糖饮料摄入。"
                else -> "水分率偏高多与肌肉量高或体内水分潴留有关，规律运动即可，无需刻意限水。" to
                        "正常饮水，避免一次性大量饮水与高盐饮食，观察长期趋势。"
            }
            else -> default
        }
    }

    /** 按状态标签文字取对应的色调档位（0 偏低/偏瘦，1 标准，2 偏高/偏胖，3 过高/肥胖）。 */
    fun bandToneFor(label: String): Int = when (label) {
        "标准", "正常" -> 1
        "偏高", "偏胖", "微胖" -> 2
        "肥胖", "过高" -> 3
        else -> 0 // 偏低、偏瘦、注意
    }

    /** 从一次测量结果中取出某指标的值；无有效阻抗时相关指标为 null。 */
    fun valueOf(key: MetricKey, m: BodyMeasurement): Double? = when (key) {
        MetricKey.WEIGHT -> m.weightKg.takeIf { it > 0 }
        MetricKey.BMI -> m.bmi.takeIf { it > 0 }
        MetricKey.BODY_FAT -> m.bodyFatPct.takeIf { it > 0 }
        MetricKey.WATER -> m.waterPct.takeIf { it > 0 }
        MetricKey.MUSCLE -> m.muscleKg.takeIf { it > 0 }
        MetricKey.PROTEIN -> m.proteinPct.takeIf { it > 0 }
        MetricKey.BONE -> m.boneMassKg.takeIf { it > 0 }
    }

    /** 评估某指标值落在哪个区间。 */
    fun evaluate(
        key: MetricKey,
        value: Double,
        sex: Sex = Sex.MALE,
        age: Int = 30,
        weightKg: Double = 70.0,
        heightCm: Double = 170.0,
    ): MetricEvaluation {
        val ref = referenceFor(key, sex, age, weightKg, heightCm)
        val index = ref.bands.indexOfFirst { value >= it.min && value < it.max }
            .takeIf { it >= 0 } ?: ref.bands.lastIndex
        val progress = ((value - ref.scaleMin) / (ref.scaleMax - ref.scaleMin))
            .coerceIn(0.0, 1.0).toFloat()
        return MetricEvaluation(key, value, ref.bands[index], index, progress)
    }
}
