package com.example.dianzicheng.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dianzicheng.domain.MetricCatalog
import com.example.dianzicheng.domain.MetricKey
import com.example.dianzicheng.domain.Sex
import com.example.dianzicheng.domain.WeightFormatter
import com.example.dianzicheng.domain.WeightUnit
import com.example.dianzicheng.ui.components.HyperCard
import com.example.dianzicheng.ui.components.HyperPageHeroHeader
import com.example.dianzicheng.ui.theme.hyperPalette
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 指标详情页：解释每个身体指标、健康参考区间、当前值所处等级及建议。
 *
 * 顶部为可横向滚动的指标 tab；主体为「当前值 + 分段区间条 + 指标解释 + 分析/运动/饮食建议」。
 * 用户可从首页体成分卡或历史趋势页的「需关注指标」进入。
 */
@Composable
fun MetricGuideScreen(
    initialMetric: MetricKey,
    values: Map<MetricKey, Double>,
    sex: Sex,
    age: Int,
    weightKg: Double,
    heightCm: Double,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    unit: WeightUnit = WeightUnit.KG
) {
    var current by remember(initialMetric) { mutableStateOf(initialMetric) }
    val palette = hyperPalette

    val rawRef = MetricCatalog.referenceFor(current, sex, age, weightKg, heightCm)
    val ref = WeightFormatter.convertReference(rawRef, unit)
    val displayUnit = WeightFormatter.displayUnit(current, unit)
    // 评估仍按 kg 原值进行，展示值与参考区间同步换算，评级不受影响
    val evaluation = values[current]?.let {
        MetricCatalog.evaluate(current, it, sex, age, weightKg, heightCm)
    }
    val value = values[current]?.let { WeightFormatter.displayValue(it, current, unit) }
    // issue #1：按当前评级取针对性建议；无评级时回退到指标通用建议
    val (exerciseText, dietText) = evaluation?.let {
        MetricCatalog.adviceFor(current, it.band.tone)
    } ?: (ref.exerciseAdvice to ref.dietAdvice)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        HyperPageHeroHeader(
            icon = Icons.Rounded.Info,
            title = "指标详情",
            subtitle = "了解指标含义与健康参考范围",
            onBack = onNavigateBack
        )

        // 指标 tab（横向滚动）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricKey.entries.forEach { key ->
                val selected = key == current
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) MiuixTheme.colorScheme.primary
                            else palette.trackBackground
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { current = key }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = key.label,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) MiuixTheme.colorScheme.onPrimary
                        else MiuixTheme.colorScheme.onSurfaceContainerVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // 当前值 + 区间条
        // HyperCard 内部是 Box，多段内容必须用 Column 纵向排列，否则会全部叠在一起
        HyperCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Column {
                Text(
                    text = "您的${current.label}${if (displayUnit.isNotEmpty()) "（${displayUnit}）" else ""}",
                    fontSize = 14.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = value?.let { String.format("%.1f", it) } ?: "--",
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onSurfaceContainer
                    )
                    if (displayUnit.isNotEmpty()) {
                        Text(
                            text = displayUnit,
                            fontSize = 16.sp,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                            modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))

                // 分段彩色区间条
                MetricRangeBar(reference = ref, evaluation = evaluation)

                Spacer(Modifier.height(12.dp))
                val bandLabel = evaluation?.band?.label ?: "暂无数据"
                val bandColor = evaluation?.let { bandToneColor(it.band.tone) }
                    ?: MiuixTheme.colorScheme.onSurfaceContainerVariant
                Text(
                    text = "当前评级：$bandLabel",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = bandColor
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // 指标解释
        HyperCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Column {
                SectionTitle("指标解释")
                Spacer(Modifier.height(8.dp))
                Text(
                    text = ref.explanation,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // 指标分析
        HyperCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Column {
                SectionTitle("指标分析")
                Spacer(Modifier.height(8.dp))
                Text(
                    text = ref.analysis,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // 运动建议
        HyperCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Column {
                SectionTitle("运动建议")
                Spacer(Modifier.height(8.dp))
                Text(
                    text = exerciseText,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // 饮食建议
        HyperCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Column {
                SectionTitle("饮食建议")
                Spacer(Modifier.height(8.dp))
                Text(
                    text = dietText,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = "参考区间仅作健康管理参考，不构成医疗诊断。",
            fontSize = 11.sp,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

/**
 * 构建指标详情页的导航参数。
 * values：7 个指标值按 MetricKey.entries 顺序逗号分隔；
 * meta：sex(0女/1男),age,weightKg,heightCm 逗号分隔。
 */
fun buildMetricGuideRoute(
    key: MetricKey,
    values: Map<MetricKey, Double>,
    sex: Sex,
    age: Int,
    weightKg: Double,
    heightCm: Double
): String {
    val valuesStr = MetricKey.entries.joinToString(",") { k ->
        values[k]?.let { String.format(java.util.Locale.US, "%.2f", it) } ?: "0"
    }
    val metaStr = listOf(
        if (sex == Sex.MALE) "1" else "0",
        age.toString(),
        String.format(java.util.Locale.US, "%.1f", weightKg),
        String.format(java.util.Locale.US, "%.1f", heightCm)
    ).joinToString(",")
    return "metric-guide/${key.name}?values=$valuesStr&meta=$metaStr"
}

/** 从查询串解析各指标值（顺序同 MetricKey.entries）。 */
fun metricGuideValuesFromQuery(raw: String): Map<MetricKey, Double> {
    if (raw.isBlank()) return emptyMap()
    val parts = raw.split(",")
    return MetricKey.entries.mapIndexedNotNull { index, key ->
        val v = parts.getOrNull(index)?.toDoubleOrNull() ?: return@mapIndexedNotNull null
        if (v <= 0.0) null else key to v
    }.toMap()
}

/** 指标详情所需的人群元数据。 */
data class MetricGuideMeta(val sex: Sex, val age: Int, val weightKg: Double, val heightCm: Double)

/** 从查询串解析性别/年龄/体重/身高。 */
fun metricGuideMetaFromQuery(raw: String): MetricGuideMeta {
    val p = raw.split(",")
    val sex = if (p.getOrNull(0) == "1") Sex.MALE else Sex.FEMALE
    val age = p.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 120) ?: 30
    val weight = p.getOrNull(2)?.toDoubleOrNull()?.takeIf { it > 0 } ?: 70.0
    val height = p.getOrNull(3)?.toDoubleOrNull()?.takeIf { it > 0 } ?: 170.0
    return MetricGuideMeta(sex, age, weight, height)
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        color = MiuixTheme.colorScheme.primary
    )
}

/** 各等级对应的颜色：偏低蓝 / 标准绿 / 偏高橙 / 肥胖红。 */
@Composable
internal fun bandToneColor(tone: Int): Color {
    val p = hyperPalette
    return when (tone) {
        0 -> p.accentBlue
        1 -> p.accentGreen
        2 -> p.accentOrange
        else -> p.accentRed
    }
}

/**
 * 指示条游标：黑色实心倒三角，还原小米健康的样式——尖端朝下指向当前值位置。
 * 三角宽约 14dp、高约 9dp，圆角尖端做轻微平滑处理。
 */
@Composable
private fun RangePointer(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w / 2f, h)
            close()
        }
        drawPath(path = path, color = Color.Black, style = Fill)
    }
}

/**
 * 独立的分段彩色参考区间条（供历史趋势页「健康参考」使用）。
 *
 * @param reference 指标参考定义
 * @param progress 当前值在 [scaleMin, scaleMax] 上的位置 0..1
 */
@Composable
fun MetricRangeBarStandalone(
    reference: com.example.dianzicheng.domain.MetricReference,
    progress: Float
) {
    val span = reference.scaleMax - reference.scaleMin
    Column(modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(20.dp)) {
            val barWidth = maxWidth
            // 与指标详情一致：外层统一圆角裁剪，各段无缝拼接成一条连续色带
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    reference.bands.forEach { band ->
                        val from = band.min.coerceIn(reference.scaleMin, reference.scaleMax)
                        val to = band.max.coerceIn(reference.scaleMin, reference.scaleMax)
                        val weight = ((to - from) / span).coerceAtLeast(0.0).toFloat()
                        if (weight > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(weight)
                                    .height(12.dp)
                                    .background(bandToneColor(band.tone).copy(alpha = 0.85f))
                            )
                        }
                    }
                }
            }
            // 游标：黑色倒三角，尖端指向色条当前值位置
            RangePointer(
                modifier = Modifier
                    .offset(x = (barWidth * progress.coerceIn(0f, 1f)) - 7.dp, y = 0.dp)
                    .width(14.dp)
                    .height(9.dp)
            )
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            reference.bands.forEach { band ->
                val from = band.min.coerceIn(reference.scaleMin, reference.scaleMax)
                val to = band.max.coerceIn(reference.scaleMin, reference.scaleMax)
                val weight = ((to - from) / span).coerceAtLeast(0.0).toFloat()
                if (weight > 0f) {
                    Text(
                        text = band.label,
                        fontSize = 10.sp,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        modifier = Modifier.weight(weight)
                    )
                }
            }
        }
    }
}

/**
 * 分段彩色参考区间条，带当前值游标。
 */
@Composable
private fun MetricRangeBar(
    reference: com.example.dianzicheng.domain.MetricReference,
    evaluation: com.example.dianzicheng.domain.MetricEvaluation?
) {
    val span = reference.scaleMax - reference.scaleMin
    Column(modifier = Modifier.fillMaxWidth()) {
        // 给游标留出独立高度，避免它负偏移到上方的数值文字上
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(20.dp)) {
            val barWidth = maxWidth
            // 彩色分段条：垂直居中，游标上下各露出一截
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    reference.bands.forEach { band ->
                        val from = band.min.coerceIn(reference.scaleMin, reference.scaleMax)
                        val to = band.max.coerceIn(reference.scaleMin, reference.scaleMax)
                        val weight = ((to - from) / span).coerceAtLeast(0.0).toFloat()
                        if (weight > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(weight)
                                    .height(12.dp)
                                    .background(bandToneColor(band.tone).copy(alpha = 0.85f))
                            )
                        }
                    }
                }
            }
            // 游标：黑色实心倒三角，尖端朝下指向色条当前值位置（还原小米健康样式）
            if (evaluation != null) {
                val cursorX = (barWidth * evaluation.progress.coerceIn(0f, 1f))
                RangePointer(
                    modifier = Modifier
                        .offset(x = cursorX - 7.dp, y = 0.dp)
                        .width(14.dp)
                        .height(9.dp)
                )
            }
        }

        // 等级标签
        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            reference.bands.forEach { band ->
                val from = band.min.coerceIn(reference.scaleMin, reference.scaleMax)
                val to = band.max.coerceIn(reference.scaleMin, reference.scaleMax)
                val weight = ((to - from) / span).coerceAtLeast(0.0).toFloat()
                if (weight > 0f) {
                    Text(
                        text = band.label,
                        fontSize = 10.sp,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        modifier = Modifier.weight(weight)
                    )
                }
            }
        }
    }
}
