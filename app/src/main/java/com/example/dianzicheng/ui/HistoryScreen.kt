package com.example.dianzicheng.ui

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dianzicheng.domain.BodyMeasurement
import com.example.dianzicheng.domain.FamilyMember
import com.example.dianzicheng.domain.Sex
import com.example.dianzicheng.domain.WeightFormatter
import com.example.dianzicheng.domain.WeightUnit
import com.example.dianzicheng.ui.components.glassDialogSurfaceForApp
import com.example.dianzicheng.ui.components.HyperCard
import com.example.dianzicheng.ui.components.HyperEmptyState
import com.example.dianzicheng.ui.components.HyperHeroEmptyState
import com.example.dianzicheng.ui.components.HyperIconButton
import com.example.dianzicheng.ui.components.HyperPageHeader
import com.example.dianzicheng.ui.components.HyperPageHeroHeader
import com.example.dianzicheng.ui.components.HyperPill
import com.example.dianzicheng.ui.components.HyperSectionLabel
import com.example.dianzicheng.ui.components.HyperSectionTitle
import com.example.dianzicheng.ui.components.HyperSegmentedControl
import com.example.dianzicheng.ui.components.HyperStatusBanner
import com.example.dianzicheng.ui.components.SubPageBackButton
import top.yukonga.miuix.kmp.nav.transition.navTransitionSource
import com.example.dianzicheng.ui.theme.cardVeilColor
import com.example.dianzicheng.ui.theme.greenCardVeilColor
import com.example.dianzicheng.ui.theme.whiteCardVeilColor
import com.example.dianzicheng.ui.theme.bluePillVeilColor
import com.example.dianzicheng.ui.theme.hyperPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 趋势页面统计计算结果封装
 */
/** 趋势指标 → 指标详情的参考区间指标。 */
private fun HistoryMetric.toMetricKey(): com.example.dianzicheng.domain.MetricKey = when (this) {
    HistoryMetric.WEIGHT -> com.example.dianzicheng.domain.MetricKey.WEIGHT
    HistoryMetric.BMI -> com.example.dianzicheng.domain.MetricKey.BMI
    HistoryMetric.BODY_FAT -> com.example.dianzicheng.domain.MetricKey.BODY_FAT
}

data class TrendStatistics(
    val points: List<Pair<BodyMeasurement, Double>>,
    val earliest: Pair<BodyMeasurement, Double>?,
    val latest: Pair<BodyMeasurement, Double>?,
    val minPoint: Pair<BodyMeasurement, Double>?,
    val maxPoint: Pair<BodyMeasurement, Double>?,
    val change: Double,
    val distinctDays: Int,
    val average: Double,
    val dateRangeText: String,
    val healthTip: String
)

/** 全部成员视图下某位成员的折线数据（按测量时间排序）。 */
data class MemberTrendSeries(
    val memberName: String,
    val points: List<Pair<BodyMeasurement, Double>>,
    val colorIndex: Int,
    /** 成员资料：性别与生日，用于全员视图按成员分别计算体型 */
    val sex: com.example.dianzicheng.domain.Sex = com.example.dianzicheng.domain.Sex.MALE,
    val birthDateEpochMs: Long = 0L,
)

/** 全部成员视图的对比分析：逐成员列出当前值与区间变化，再给一句整体提示。 */
/** 全部成员视图下方的趋势小贴士：随当前指标 tab 切换，不重复标注指标名。 */
private fun multiMemberTrendTips(metric: HistoryMetric): String = when (metric) {
    HistoryMetric.WEIGHT ->
        "体重受身高基数、水分和进食影响，短期波动属正常现象。评估健康不应看绝对体重，建议结合 BMI 与长期趋势综合判断。"
    HistoryMetric.BODY_FAT ->
        "男女体脂率标准存在生理性差异。健康参考范围：男性 10~20%，女性 18~28%，请对照自身性别标准，关注趋势变化。"
    HistoryMetric.BMI ->
        "BMI 不区分肌肉和脂肪，肌肉发达的人也可能偏高。它只是一个参考指标，结合体脂率一起看才更客观。"
}

/** 按成员分组折线数据；仅用于「全部成员」视图。 */
fun buildMemberSeries(
    measurements: List<BodyMeasurement>,
    metric: HistoryMetric,
    timeRange: HistoryTimeRange,
    members: List<com.example.dianzicheng.domain.FamilyMember>
): List<MemberTrendSeries> {
    val inRange = timeRange.filter(measurements)
    val palette = listOf(1, 2, 3, 4, 5, 6) // 对应 --viz 色位，按成员序号取
    return members.mapIndexedNotNull { idx, member ->
        val pts = inRange
            .filter { it.memberId == member.id }
            .mapNotNull { m -> metric.getValue(m)?.let { v -> m to v } }
            .sortedBy { it.first.measuredAtEpochMs }
        if (pts.isEmpty()) null else MemberTrendSeries(
            memberName = member.name, points = pts, colorIndex = palette[idx % palette.size],
            sex = member.sex, birthDateEpochMs = member.birthDateEpochMs
        )
    }
}

/**
 * 计算选定数据集合与指标在当前周期下的趋势统计信息
 */
fun calculateTrendStatistics(
    measurements: List<BodyMeasurement>,
    metric: HistoryMetric,
    timeRange: HistoryTimeRange,
    memberName: String,
    unit: WeightUnit = WeightUnit.KG,
    isMale: Boolean? = null
): TrendStatistics {
    val inRange = timeRange.filter(measurements)
    val points = inRange
        .mapNotNull { m -> metric.getValue(m)?.let { v -> m to v } }
        .sortedBy { it.first.measuredAtEpochMs }

    if (points.isEmpty()) {
        return TrendStatistics(
            points = emptyList(),
            earliest = null,
            latest = null,
            minPoint = null,
            maxPoint = null,
            change = 0.0,
            distinctDays = 0,
            average = 0.0,
            dateRangeText = "--",
            healthTip = "当前时间段内暂无数据，请坚持上秤测量。"
        )
    }

    val earliest = points.first()
    val latest = points.last()
    val minPoint = points.minBy { it.second }
    val maxPoint = points.maxBy { it.second }
    val change = latest.second - earliest.second

    val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val distinctDays = points.map { dayFormat.format(Date(it.first.measuredAtEpochMs)) }.distinct().size
    val average = points.map { it.second }.average()

    val mmDdFormat = SimpleDateFormat("MM/dd", Locale.getDefault())
    val now = System.currentTimeMillis()
    val rangeStartMs = now - timeRange.days * 86400000L
    val rangeStartStr = mmDdFormat.format(Date(rangeStartMs))
    val rangeEndStr = mmDdFormat.format(Date(now))
    val dateRangeText = if (rangeStartStr == rangeEndStr) rangeStartStr else "$rangeStartStr-$rangeEndStr"

    // 文案结构统一为「当前指标值 + 趋势描述 + 推荐值/标准值」，突出当前值。
    fun pct(v: Double) = String.format(Locale.getDefault(), "%.1f", v)
    // 身高用于把 BMI 标准区间换算为理想体重区间
    val heightM = (latest.first.heightCmUsed.takeIf { it > 0 } ?: 0.0) / 100.0
    val healthTip = when (metric) {
        HistoryMetric.WEIGHT -> {
            val current = metric.format(latest.second, unit)
            val trend = when {
                change < -0.3 -> "较期初下降 ${WeightFormatter.format(abs(change), unit)}${unit.label}，减脂成效显著，继续保持！"
                change > 0.3 -> "较期初上升 ${WeightFormatter.format(change, unit)}${unit.label}，建议关注热量摄入与日常代谢。"
                else -> "处于平稳波动区间（±${WeightFormatter.format(0.3, unit, 1)} ${unit.label}），代谢稳定，维持良好！"
            }
            val ref = if (heightM in 1.0..2.2) {
                "理想体重参考：${WeightFormatter.format(18.5 * heightM * heightM, unit, 0)}~${WeightFormatter.format(24.0 * heightM * heightM, unit, 0)}${unit.label}。"
            } else ""
            "当前体重 $current，$trend$ref"
        }
        HistoryMetric.BMI -> {
            val bmiVal = latest.second
            val status = when {
                bmiVal < 18.5 -> "偏瘦"
                bmiVal < 24.0 -> "正常"
                bmiVal < 28.0 -> "偏胖"
                else -> "肥胖"
            }
            val trend = when {
                change < -0.2 -> "较期初下降 ${pct(abs(change))}"
                change > 0.2 -> "较期初上升 ${pct(change)}"
                else -> "近期保持稳定"
            }
            "当前 BMI ${pct(bmiVal)}（$status），$trend；根据中国成人标准，18.5~24 为正常 BMI 范围。"
        }
        HistoryMetric.BODY_FAT -> {
            val fatVal = latest.second
            val trend = when {
                change < -0.5 -> "较期初下降 ${pct(abs(change))}%，肌肉线条更紧致，体态持续向好！"
                change > 0.5 -> "较期初上升 ${pct(change)}%，建议适当提升力量训练与有氧代谢。"
                else -> "近期保持稳定，体成分维持良好！"
            }
            val ref = if (isMale == true) "男性推荐体脂率：10~20%。" else if (isMale == false) "女性推荐体脂率：18~28%。" else ""
            "当前体脂率 ${pct(fatVal)}%，$trend$ref"
        }
    }

    return TrendStatistics(
        points = points,
        earliest = earliest,
        latest = latest,
        minPoint = minPoint,
        maxPoint = maxPoint,
        change = change,
        distinctDays = distinctDays,
        average = average,
        dateRangeText = dateRangeText,
        healthTip = healthTip
    )
}

/**
 * 趋势与历史统计主页面。
 */
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToRecords: () -> Unit = {},
    onNavigateToMetric: (String) -> Unit = {},
    onNavigateToBodyType: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val history by viewModel.history.collectAsState()
    val members by viewModel.members.collectAsState()
    val selectedMemberId by viewModel.selectedMemberId.collectAsState()
    val selectedTimeRange by viewModel.selectedTimeRange.collectAsState()
    val selectedMetric by viewModel.selectedMetric.collectAsState()
    val lastViewedRecordsTime by viewModel.lastViewedRecordsTime.collectAsState()
    val weightUnit by viewModel.weightUnit.collectAsState()

    var showMemberSheet by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val currentMember = remember(members, selectedMemberId) {
        members.firstOrNull { it.id == selectedMemberId }
    }

    val memberFilteredHistory = remember(history, selectedMemberId, members) {
        if (selectedMemberId == null || members.size <= 1) {
            history
        } else {
            history.filter { it.memberId == selectedMemberId || it.memberId == null }
        }
    }

    val unreadRecordCount = remember(memberFilteredHistory, lastViewedRecordsTime) {
        memberFilteredHistory.count { it.measuredAtEpochMs > lastViewedRecordsTime }
    }

    // 未指定成员就是全员视图：名称也说「全部成员」，
    // 不能因为只有一个成员就显示他的名字，否则会和旁边「通用标准」自相矛盾
    val currentMemberName = currentMember?.name ?: "全部成员"

    val stats = remember(memberFilteredHistory, selectedMetric, selectedTimeRange, currentMemberName) {
        calculateTrendStatistics(
            memberFilteredHistory, selectedMetric, selectedTimeRange, currentMemberName,
            unit = weightUnit, isMale = currentMember?.let { it.sex == Sex.MALE }
        )
    }

    if (showMemberSheet) {
        MemberSelectionDialog(
            members = members,
            selectedMemberId = selectedMemberId,
            onSelect = { memberId ->
                viewModel.selectMember(memberId)
                showMemberSheet = false
            },
            onDismiss = { showMemberSheet = false }
        )
    }

    HistoryContent(
        memberName = currentMemberName,
        // 全部成员视图的按成员分组折线（仅全员视图使用）
        allMemberSeries = if (selectedMemberId == null || members.size <= 1) {
            buildMemberSeries(memberFilteredHistory, selectedMetric, selectedTimeRange, members)
        } else emptyList(),
        // 全员时没有具体成员，性别未知；不能退回 false（那会显示成「女性标准」）
        isMale = currentMember?.let { it.sex == Sex.MALE },
        totalRecordCount = memberFilteredHistory.size,
        unreadRecordCount = unreadRecordCount,
        selectedTimeRange = selectedTimeRange,
        selectedMetric = selectedMetric,
        stats = stats,
        unit = weightUnit,
        onMemberClick = { showMemberSheet = true },
        onShareClick = {
            shareTrendReport(
                context = context,
                memberName = currentMemberName,
                stats = stats,
                metric = selectedMetric,
                timeRange = selectedTimeRange,
                unit = weightUnit
            )
        },
        onRecordsClick = {
            viewModel.markRecordsAsViewed()
            onNavigateToRecords()
        },
        onDetailClick = onNavigateToDetail,
        onMetricClick = { route -> onNavigateToMetric(route) },
        onBodyTypeClick = onNavigateToBodyType,
        onSelectTimeRange = { viewModel.selectTimeRange(it) },
        onSelectMetric = { viewModel.selectMetric(it) },
        modifier = modifier
    )
}

@Composable
fun HistoryContent(
    memberName: String,
    allMemberSeries: List<MemberTrendSeries> = emptyList(),
    isMale: Boolean?,
    totalRecordCount: Int,
    unreadRecordCount: Int = 0,
    selectedTimeRange: HistoryTimeRange,
    selectedMetric: HistoryMetric,
    stats: TrendStatistics,
    unit: WeightUnit = WeightUnit.KG,
    onMemberClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
    onRecordsClick: () -> Unit = {},
    onDetailClick: (String) -> Unit = {},
    onMetricClick: (String) -> Unit = {},
    onBodyTypeClick: (String) -> Unit = {},
    onSelectTimeRange: (HistoryTimeRange) -> Unit = {},
    onSelectMetric: (HistoryMetric) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = hyperPalette
    // 全部成员视图下点「测量详情」/「查看指标详情」时，弹出成员选择菜单决定查看谁
    // 取值为 "metric" / "detail"，null 表示不显示
    var pickerPurpose by remember { mutableStateOf<String?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        HyperPageHeader(
            title = "趋势",
            subtitle = "$memberName · 共 $totalRecordCount 条记录",
            modifier = Modifier.statusBarsPadding(),
            actions = {
                HyperIconButton(
                    icon = Icons.Rounded.Share,
                    contentDescription = "分享趋势",
                    onClick = onShareClick
                )
                Spacer(Modifier.width(8.dp))
                Box {
                    HyperIconButton(
                        icon = Icons.Rounded.ReceiptLong,
                        contentDescription = "数字记录明细",
                        // 一镜到底源：记录明细页从这枚按钮展开；不透明实底避免返回闪色
                        background = hyperPalette.cardVeilColor,
                        modifier = Modifier.then(
                            if (com.example.dianzicheng.ui.nav.LocalInNavDisplay.current) {
                                Modifier.navTransitionSource(
                                    com.example.dianzicheng.ui.nav.AppRoute.Records,
                                    containerColor = hyperPalette.cardVeilColor,
                                    sourceKey = "trend_records_button",
                                )
                            } else Modifier
                        ),
                        onClick = onRecordsClick
                    )
                    if (unreadRecordCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 2.dp, end = 2.dp)
                                .height(17.dp)
                                .width(if (unreadRecordCount > 9) 22.dp else 17.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(palette.accentRed),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (unreadRecordCount > 99) "99+" else "$unreadRecordCount",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 128.dp)
        ) {
            // 成员切换（成员名可能很长，限制宽度避免把后面的胶囊顶出屏幕）
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                HyperPill(
                    text = memberName,
                    // 限制最大宽度，超长名字由 HyperPill 内部 Ellipsis 省略
                    modifier = Modifier.widthIn(max = 180.dp),
                    icon = Icons.Rounded.Person,
                    contentColor = MiuixTheme.colorScheme.primary,
                    containerColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.10f),
                    onClick = onMemberClick
                )
                Spacer(Modifier.width(8.dp))
                HyperPill(
                    text = when (isMale) {
                        true -> "男性标准"
                        false -> "女性标准"
                        null -> "通用标准"   // 全员视图：样本混合了不同性别，不给具体标准
                    },
                    contentColor = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    containerColor = palette.trackBackground
                )
            }

            Spacer(Modifier.height(12.dp))

            // 时间范围
            HyperSegmentedControl(
                options = HistoryTimeRange.entries,
                selected = selectedTimeRange,
                label = { it.label },
                onSelect = onSelectTimeRange
            )

            Spacer(Modifier.height(12.dp))

            // 指标切换：与上面的时间范围共用同一个分段控件，
            // 滑块跟着走、文字变色一起动画（之前这里是各画各的静态背景，所以没有动画）
            HyperSegmentedControl(
                options = HistoryMetric.entries,
                selected = selectedMetric,
                label = { it.label },
                onSelect = onSelectMetric
            )

            Spacer(Modifier.height(12.dp))

            // 图表卡片
            HyperCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${selectedMetric.label}走势",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onSurfaceContainer
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stats.dateRangeText,
                                fontSize = 11.5.sp,
                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                            )
                        }
                        if (stats.points.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ExtremeTag("最高", stats.maxPoint?.second, selectedMetric, palette.accentRed, unit)
                                ExtremeTag("最低", stats.minPoint?.second, selectedMetric, palette.accentGreen, unit)
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    if (stats.points.isEmpty()) {
                        HyperEmptyState(
                            title = "暂无${selectedMetric.label}数据",
                            description = "点击底部「开始称重」，记录第一次测量吧",
                            icon = Icons.AutoMirrored.Rounded.TrendingUp
                        )
                    } else if (memberName == "全部成员" && allMemberSeries.size > 1) {
                        // 全部成员：按成员分组多折线，共用时间轴，避免不同成员数值混成一条曲线
                        MultiMemberTrendChart(
                            series = allMemberSeries,
                            metric = selectedMetric,
                            unit = unit,
                            modifier = Modifier.fillMaxWidth().height(228.dp)
                        )
                    } else {
                        TrendChart(
                            points = stats.points,
                            metric = selectedMetric,
                            unit = unit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(228.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // 概览
            HyperCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SummaryCell(
                        title = "记录天数",
                        value = "${stats.distinctDays}",
                        unit = "天",
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(38.dp)
                            .background(MiuixTheme.colorScheme.dividerLine)
                    )
                    // 全部成员视图不展示跨成员混合的「变化值」（无意义），改为参与成员数
                    if (memberName == "全部成员" && allMemberSeries.size > 1) {
                        SummaryCell(
                            title = "参与成员",
                            value = "${allMemberSeries.size}",
                            unit = "人",
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        SummaryCell(
                            title = "${selectedMetric.label}变化",
                            value = if (stats.distinctDays == 0) "--" else {
                                val sign = if (stats.change > 0) "+" else if (stats.change < 0) "-" else ""
                                "$sign${String.format(Locale.getDefault(), "%.2f", abs(stats.change))}"
                            },
                            unit = selectedMetric.displayUnit(unit),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // 洞察
            HyperCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                Column {
                    val isAllMembersMulti = memberName == "全部成员" && allMemberSeries.size > 1
                    if (isAllMembersMulti) {
                        // 全部成员：三列表格「成员｜最新值 (变化)｜评价」，显示全部成员（不截断）。
                        // 变化用「空格 + 英文括号」且字号比数值小 1~2 号，避免括号堆叠导致对不齐。
                        allMemberSeries.forEach { s ->
                            val first = s.points.firstOrNull()
                            val last = s.points.lastOrNull()
                            val lastValue = last?.second
                            val delta = if (first != null && lastValue != null) lastValue - first.second else 0.0
                            val mainText = lastValue?.let { selectedMetric.format(it, unit) } ?: "--"
                            val deltaText = if (last != null && kotlin.math.abs(delta) >= 0.001) {
                                (if (delta > 0) "↑" else "↓") +
                                    selectedMetric.formatNumberOnly(kotlin.math.abs(delta), unit)
                            } else ""
                            val bandLabel = last?.let { (m, v) ->
                                val age = if (s.birthDateEpochMs != 0L)
                                    com.example.dianzicheng.domain.BodyAlgorithm.ageAt(s.birthDateEpochMs, m.measuredAtEpochMs)
                                else (m.ageUsed.takeIf { it > 0 } ?: 30)
                                com.example.dianzicheng.domain.MetricCatalog.evaluate(
                                    key = selectedMetric.toMetricKey(), value = v, sex = s.sex, age = age,
                                    weightKg = m.weightKg,
                                    heightCm = m.heightCmUsed.takeIf { it > 0 } ?: 170.0
                                ).band.label
                            }.orEmpty()
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(hyperMemberColor(s.colorIndex)))
                                    Spacer(Modifier.width(7.dp))
                                    Text(s.memberName, fontSize = 12.5.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceContainer,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Row(
                                    modifier = Modifier.weight(1.35f),
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(mainText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                        color = MiuixTheme.colorScheme.onSurfaceContainer)
                                    if (deltaText.isNotEmpty()) {
                                        Spacer(Modifier.width(3.dp))
                                        Text("($deltaText)", fontSize = 11.sp,
                                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant)
                                    }
                                }
                                Text(bandLabel, fontSize = 12.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.7f).fillMaxWidth(),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            // 突出当前值——「最新/当前」放首位并强调，期初移到第二位
                            InsightCell("当前", stats.latest?.second?.let { selectedMetric.format(it, unit) } ?: "--", Modifier.weight(1f))
                            InsightCell("期初", stats.earliest?.second?.let { selectedMetric.format(it, unit) } ?: "--", Modifier.weight(1f))
                            InsightCell("均值", if (stats.points.isNotEmpty()) selectedMetric.format(stats.average, unit) else "--", Modifier.weight(1f))
                            InsightCell(
                                "极差",
                                if (stats.maxPoint != null && stats.minPoint != null) {
                                    String.format(
                                        Locale.getDefault(),
                                        "%.2f%s",
                                        WeightFormatter.convert(stats.maxPoint.second - stats.minPoint.second, unit),
                                        selectedMetric.displayUnit(unit)
                                    )
                                } else "--",
                                Modifier.weight(1f)
                            )
                        }
                    }

                    if (!isAllMembersMulti) {
                        Spacer(Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MiuixTheme.colorScheme.dividerLine)
                        )
                        Spacer(Modifier.height(12.dp))
                    }

                    // 健康参考区间条：显示当前指标所处的标准范围与差距（全员视图不展示，避免用单一性别误判）
                    if (!isAllMembersMulti) stats.latest?.let { (latestMeasurement, latestValue) ->
                        val metricKey = selectedMetric.toMetricKey()
                        val sex = if (isMale == true) com.example.dianzicheng.domain.Sex.MALE
                        else com.example.dianzicheng.domain.Sex.FEMALE
                        val age = latestMeasurement.ageUsed.takeIf { it > 0 } ?: 30
                        val evaluation = com.example.dianzicheng.domain.MetricCatalog.evaluate(
                            key = metricKey,
                            value = latestValue,
                            sex = sex,
                            age = age,
                            weightKg = latestMeasurement.weightKg,
                            heightCm = latestMeasurement.heightCmUsed.takeIf { it > 0 } ?: 170.0
                        )
                        val reference = com.example.dianzicheng.domain.MetricCatalog.referenceFor(
                            key = metricKey, sex = sex, age = age,
                            weightKg = latestMeasurement.weightKg,
                            heightCm = latestMeasurement.heightCmUsed.takeIf { it > 0 } ?: 170.0
                        )
                        Text(
                            text = "健康参考（${evaluation.band.label}）",
                            fontSize = 12.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                            color = bandToneColor(evaluation.band.tone)
                        )
                        Spacer(Modifier.height(8.dp))
                        MetricRangeBarStandalone(
                            reference = WeightFormatter.convertReference(reference, unit),
                            progress = evaluation.progress
                        )
                        Spacer(Modifier.height(12.dp))
                    }

                    // 全部成员视图：数值已在上方三列展示，下方贴士随指标 tab 切换，与三列之间空一行
                    val isAllMembersTip = memberName == "全部成员" && allMemberSeries.size > 1
                    val analysisText = if (isAllMembersTip) multiMemberTrendTips(selectedMetric) else stats.healthTip
                    if (isAllMembersTip) Spacer(Modifier.height(12.dp))
                    Text(
                        text = analysisText,
                        fontSize = 12.5.sp,
                        lineHeight = 19.sp,
                        textAlign = if (isAllMembersTip) TextAlign.Justify else TextAlign.Start,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 联通性：点此进入当前指标的指标详情页，点测量记录进入测量详情页
                    // 一镜到底源：预先算出目标 Route，仅在单成员（确定跳转）时标记源
                    val singleMember = !(memberName == "全部成员" && allMemberSeries.size > 1)
                    val trendMetricPath = if (singleMember) stats.latest?.let { (m, _) ->
                        val sex = isMale?.let { male -> if (male) com.example.dianzicheng.domain.Sex.MALE else com.example.dianzicheng.domain.Sex.FEMALE }
                            ?: com.example.dianzicheng.domain.Sex.FEMALE
                        val age = m.ageUsed.takeIf { it > 0 } ?: 30
                        val heightCm = m.heightCmUsed.takeIf { it > 0 } ?: 170.0
                        val values = com.example.dianzicheng.domain.MetricKey.entries
                            .associateWith { k -> com.example.dianzicheng.domain.MetricCatalog.valueOf(k, m) ?: 0.0 }
                        buildMetricGuideRoute(selectedMetric.toMetricKey(), values, sex, age, m.weightKg, heightCm)
                    } else null
                    val trendDetailId = if (singleMember) stats.latest?.first?.id else null
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HyperPill(
                            text = "查看${selectedMetric.label}详情",
                            modifier = Modifier.weight(1f).then(
                                if (trendMetricPath != null && com.example.dianzicheng.ui.nav.LocalInNavDisplay.current) {
                                    Modifier.navTransitionSource(
                                        com.example.dianzicheng.ui.nav.AppRoute.Metric(trendMetricPath),
                                        containerColor = hyperPalette.bluePillVeilColor,
                                        sourceKey = "trend_metric_pill",
                                    )
                                } else Modifier
                            ),
                            icon = Icons.Rounded.Info,
                            contentColor = MiuixTheme.colorScheme.primary,
                            // 不透明实底 = veil 色，避免录制层二次叠加导致返回闪色
                            containerColor = hyperPalette.bluePillVeilColor,
                            centerContent = true,
                            onClick = {
                                if (memberName == "全部成员" && allMemberSeries.size > 1) {
                                    pickerPurpose = "metric"
                                } else {
                                    stats.latest?.let { (m, _) ->
                                        navigateMetricGuide(
                                            m,
                                            isMale?.let { male -> if (male) com.example.dianzicheng.domain.Sex.MALE else com.example.dianzicheng.domain.Sex.FEMALE },
                                            selectedMetric, onMetricClick
                                        )
                                    }
                                }
                            }
                        )
                        HyperPill(
                            text = "查看测量详情",
                            modifier = Modifier.weight(1f).then(
                                if (trendDetailId != null && com.example.dianzicheng.ui.nav.LocalInNavDisplay.current) {
                                    Modifier.navTransitionSource(
                                        com.example.dianzicheng.ui.nav.AppRoute.Detail(trendDetailId),
                                        containerColor = hyperPalette.cardVeilColor,
                                        sourceKey = "trend_detail_pill",
                                    )
                                } else Modifier
                            ),
                            icon = Icons.Rounded.ReceiptLong,
                            centerContent = true,
                            // 不透明实底 = veil 色，避免录制层二次叠加导致返回闪色
                            containerColor = hyperPalette.cardVeilColor,
                            onClick = {
                                if (memberName == "全部成员" && allMemberSeries.size > 1) {
                                    pickerPurpose = "detail"
                                } else {
                                    stats.latest?.let { onDetailClick(it.first.id) }
                                }
                            }
                        )
                    }

                    // 去掉「查看全部记录明细」入口——顶部已有历史记录 tab，此处重复且突兀。
                }
            }

            // 体型卡：体脂率 × 肌肉量九宫格，点击进入体型详情页查看解释。
            // 全部成员视图下按成员分别展示各自的体型（不再只显示某一个人的）。
            if (memberName == "全部成员" && allMemberSeries.size > 1) {
                val perMember = allMemberSeries.mapNotNull { s ->
                    val m = s.points.lastOrNull()?.first ?: return@mapNotNull null
                    val eval = com.example.dianzicheng.ui.evaluateBodyType(
                        m.bodyFatPct, m.muscleKg, m.weightKg, s.sex,
                        if (s.birthDateEpochMs != 0L)
                            com.example.dianzicheng.domain.BodyAlgorithm.ageAt(s.birthDateEpochMs, m.measuredAtEpochMs)
                        else (m.ageUsed.takeIf { it > 0 } ?: 30)
                    ) ?: return@mapNotNull null
                    Triple(s, m, eval)
                }
                if (perMember.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    HyperCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                        Column {
                            Text("体型", fontSize = 15.sp, fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onSurfaceContainer)
                            Spacer(Modifier.height(2.dp))
                            Text("各成员最近一次体型 · 体脂率 × 肌肉量九宫格", fontSize = 11.5.sp,
                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant)
                            Spacer(Modifier.height(12.dp))
                            perMember.forEach { (s, m, eval) ->
                                val memberAge = if (s.birthDateEpochMs != 0L)
                                    com.example.dianzicheng.domain.BodyAlgorithm.ageAt(s.birthDateEpochMs, m.measuredAtEpochMs)
                                else (m.ageUsed.takeIf { it > 0 } ?: 30)
                                val memberBodyPath = com.example.dianzicheng.ui.buildBodyTypeRoute(
                                    m.bodyFatPct, m.muscleKg, m.weightKg, s.sex, memberAge
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (com.example.dianzicheng.ui.nav.LocalInNavDisplay.current) {
                                                Modifier.navTransitionSource(
                                                    com.example.dianzicheng.ui.nav.AppRoute.BodyType(memberBodyPath),
                                                    containerColor = hyperPalette.cardVeilColor,
                                                    sourceKey = "trend_body_${s.memberName}",
                                                )
                                            } else Modifier
                                        )
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.cardVeilColor)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { onBodyTypeClick(memberBodyPath) }
                                        )
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(hyperMemberColor(s.colorIndex)))
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${s.memberName} · ${eval.type.title}", fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MiuixTheme.colorScheme.onSurfaceContainer)
                                        Text("${eval.type.fat.label} · ${eval.type.muscle.label}",
                                            fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceContainerVariant)
                                    }
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null,
                                        tint = MiuixTheme.colorScheme.onSurfaceContainerVariant, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                    }
                }
            } else {
                stats.latest?.let { (latestMeasurement, _) ->
                    val sex = if (isMale == true) com.example.dianzicheng.domain.Sex.MALE
                    else com.example.dianzicheng.domain.Sex.FEMALE
                    val age = latestMeasurement.ageUsed.takeIf { it > 0 } ?: 30
                    val bodyEval = com.example.dianzicheng.ui.evaluateBodyType(
                        latestMeasurement.bodyFatPct, latestMeasurement.muscleKg,
                        latestMeasurement.weightKg, sex, age
                    )
                    if (bodyEval != null) {
                        Spacer(Modifier.height(12.dp))
                        val trendBodyPath = com.example.dianzicheng.ui.buildBodyTypeRoute(
                            latestMeasurement.bodyFatPct, latestMeasurement.muscleKg,
                            latestMeasurement.weightKg, sex, age
                        )
                        HyperCard(
                            modifier = Modifier.fillMaxWidth().then(
                                if (com.example.dianzicheng.ui.nav.LocalInNavDisplay.current) {
                                    Modifier.navTransitionSource(
                                        com.example.dianzicheng.ui.nav.AppRoute.BodyType(trendBodyPath),
                                        containerColor = hyperPalette.greenCardVeilColor,
                                        sourceKey = "trend_body_type",
                                    )
                                } else Modifier
                            ),
                            contentPadding = PaddingValues(16.dp),
                            onClick = { onBodyTypeClick(trendBodyPath) }
                        ) {
                            Column {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("体型", fontSize = 15.sp, fontWeight = FontWeight.Bold,
                                            color = MiuixTheme.colorScheme.onSurfaceContainer)
                                        Spacer(Modifier.height(2.dp))
                                        Text("体脂率 × 肌肉量九宫格", fontSize = 11.5.sp,
                                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant)
                                    }
                                    Icon(
                                        Icons.Rounded.ChevronRight, contentDescription = null,
                                        tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.height(14.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(palette.accentGreen.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Person, contentDescription = null,
                                            tint = palette.accentGreen, modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(bodyEval.type.title, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                                            color = MiuixTheme.colorScheme.onSurfaceContainer)
                                        Text("${bodyEval.type.fat.label} · ${bodyEval.type.muscle.label}",
                                            fontSize = 11.5.sp, color = MiuixTheme.colorScheme.onSurfaceContainerVariant)
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Text("点击查看 9 种体型判定标准与解释", fontSize = 11.5.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant)
                            }
                        }
                    }
                }
            }
        }

        // 全员视图成员选择菜单：「测量详情」进该成员最近记录；「查看指标详情」进该成员指标页
        if (pickerPurpose != null) {
            DetailMemberPickerDialog(
                series = allMemberSeries,
                title = if (pickerPurpose == "metric") "查看${selectedMetric.label}详情" else "查看测量详情",
                summary = "选择成员查看最新数据与解读",
                onSelect = { s ->
                    val purpose = pickerPurpose
                    pickerPurpose = null
                    s.points.lastOrNull()?.let { (m, _) ->
                        if (purpose == "metric") navigateMetricGuide(m, s.sex, selectedMetric, onMetricClick)
                        else onDetailClick(m.id)
                    }
                },
                onDismiss = { pickerPurpose = null }
            )
        }
    }
}

/** 由一条测量记录构造指标详情路由并跳转（复用性别/年龄/身高/体重）。 */
private fun navigateMetricGuide(
    m: BodyMeasurement,
    sexInput: com.example.dianzicheng.domain.Sex?,
    metric: HistoryMetric,
    onMetricClick: (String) -> Unit
) {
    val sex = sexInput ?: com.example.dianzicheng.domain.Sex.FEMALE
    val age = m.ageUsed.takeIf { it > 0 } ?: 30
    val heightCm = m.heightCmUsed.takeIf { it > 0 } ?: 170.0
    val values = com.example.dianzicheng.domain.MetricKey.entries
        .associateWith { k -> com.example.dianzicheng.domain.MetricCatalog.valueOf(k, m) ?: 0.0 }
    onMetricClick(buildMetricGuideRoute(metric.toMetricKey(), values, sex, age, m.weightKg, heightCm))
}

/** 全员视图下选择要看哪位成员（列出各成员最近一次测量）。 */
@Composable
private fun DetailMemberPickerDialog(
    series: List<MemberTrendSeries>,
    title: String,
    summary: String,
    onSelect: (MemberTrendSeries) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = hyperPalette
    OverlayDialog(
        show = true,
        title = title,
        summary = summary,
        onDismissRequest = onDismiss,
        surface = glassDialogSurfaceForApp()
    ) {
        Column {
            series.forEach { s ->
                val last = s.points.lastOrNull()?.first
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.trackBackground)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelect(s) }
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(hyperMemberColor(s.colorIndex)))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.memberName, fontSize = 14.sp,
                            color = MiuixTheme.colorScheme.onSurfaceContainer)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            last?.let {
                                SimpleDateFormat("MM月dd日 HH:mm", Locale.getDefault()).format(Date(it.measuredAtEpochMs)) +
                                    " · ${String.format(Locale.getDefault(), "%.1f kg", it.weightKg)}"
                            } ?: "暂无记录",
                            fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceContainerVariant, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.surfaceContainerHighest, contentColor = MiuixTheme.colorScheme.onSurfaceContainerHighest)
            ) { Text("取消", fontSize = 16.sp) }
        }
    }
}

@Composable
private fun ExtremeTag(label: String, value: Double?, metric: HistoryMetric, color: Color, unit: WeightUnit = WeightUnit.KG) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = "$label ${value?.let { metric.formatNumberOnly(it, unit) } ?: "--"}",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
        )
    }
}

@Composable
private fun SummaryCell(title: String, value: String, unit: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = title,
            fontSize = 12.sp,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
        )
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurfaceContainer
            )
            if (unit.isNotEmpty()) {
                Text(
                    text = " $unit",
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    modifier = Modifier.padding(bottom = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun InsightCell(title: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = title,
            fontSize = 11.sp,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MiuixTheme.colorScheme.onSurfaceContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * 全部成员视图的多曲线趋势：每位成员一条平滑曲线，共用时间轴（按测量时间定位），
 * 不同颜色区分，底部图例标注姓名，避免把不同成员的数据混成一条曲线。
 */
@Composable
private fun MultiMemberTrendChart(
    series: List<MemberTrendSeries>,
    metric: HistoryMetric,
    unit: WeightUnit,
    modifier: Modifier = Modifier
) {
    val palette = hyperPalette
    val textMeasurer = rememberTextMeasurer()
    val labelColor = MiuixTheme.colorScheme.onSurfaceContainerVariant
    val gridColor = MiuixTheme.colorScheme.dividerLine
    val dateFormat = remember { SimpleDateFormat("MM/dd", Locale.getDefault()) }

    val allPoints = series.flatMap { it.points }
    val minTime = allPoints.minOf { it.first.measuredAtEpochMs }.toDouble()
    val maxTime = allPoints.maxOf { it.first.measuredAtEpochMs }.toDouble()
    val timeSpan = max(maxTime - minTime, 1.0)
    val allValues = allPoints.map { it.second }
    val minValue = allValues.min()
    val maxValue = allValues.max()
    val valueSpan = max(maxValue - minValue, 0.001)

    // 用应用色板的 6 个强调色区分成员，自动适配明暗主题
    val seriesColors = series.map { hyperMemberColor(it.colorIndex) }

    Column(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
            val leftPad = 10.dp.toPx()
            val rightPad = 14.dp.toPx()
            val topPad = 14.dp.toPx()
            val bottomPad = 20.dp.toPx()
            val chartW = size.width - leftPad - rightPad
            val chartH = size.height - topPad - bottomPad

            fun xFor(t: Long) = leftPad + chartW * ((t - minTime) / timeSpan).toFloat()
            fun yFor(v: Double) = topPad + chartH * (1f - ((v - minValue) / valueSpan).toFloat()) * 0.92f + chartH * 0.04f

            // 网格
            for (i in 0..3) {
                val y = topPad + chartH * i / 3f
                drawLine(gridColor, Offset(leftPad, y), Offset(size.width - rightPad, y),
                    strokeWidth = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 10f)))
            }

            // 每位成员一条折线（按时间排序，直线段连接，避免跨成员插值）
            series.forEachIndexed { sIdx, s ->
                if (s.points.isEmpty()) return@forEachIndexed
                val color = seriesColors[sIdx]
                val coords = s.points.map { Offset(xFor(it.first.measuredAtEpochMs), yFor(it.second)) }
                // 与单成员 TrendChart 一致的平滑曲线（中点贝塞尔），不再用直线折线
                val curve = Path().apply {
                    moveTo(coords[0].x, coords[0].y)
                    if (coords.size == 1) {
                        lineTo(coords[0].x + 0.01f, coords[0].y)
                    } else {
                        for (i in 0 until coords.size - 1) {
                            val p0 = coords[i]
                            val p1 = coords[i + 1]
                            val midX = (p0.x + p1.x) / 2f
                            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                        }
                    }
                }
                drawPath(curve, color, style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))
                coords.forEach { p ->
                    drawCircle(Color.White, radius = 3.2.dp.toPx(), center = p)
                    drawCircle(color, radius = 2.4.dp.toPx(), center = p)
                }
            }

            // 首尾日期
            val dateStyle = TextStyle(fontSize = 10.sp, color = labelColor)
            val firstDate = dateFormat.format(Date(minTime.toLong()))
            val lastDate = dateFormat.format(Date(maxTime.toLong()))
            drawText(textMeasurer, firstDate, Offset(leftPad, size.height - bottomPad + 3.dp.toPx()), style = dateStyle)
            val lastW = textMeasurer.measure(lastDate, dateStyle).size.width
            drawText(textMeasurer, lastDate, Offset(size.width - rightPad - lastW, size.height - bottomPad + 3.dp.toPx()), style = dateStyle)
        }

        Spacer(Modifier.height(8.dp))
        // 图例：每位成员一个色点 + 姓名
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            series.forEachIndexed { idx, s ->
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(seriesColors[idx]))
                    Spacer(Modifier.width(4.dp))
                    Text(s.memberName, fontSize = 11.sp, color = labelColor)
                }
            }
        }
    }
}

/** 成员折线配色：6 个强调色循环，自动适配明暗主题。 */
@Composable
private fun hyperMemberColor(index: Int): Color {
    val p = hyperPalette
    return when (index) {
        1 -> p.accentBlue
        2 -> p.accentGreen
        3 -> p.accentOrange
        4 -> p.accentRed
        5 -> p.accentPurple
        else -> p.accentCyan
    }
}

/**
 * 平滑趋势曲线。
 *
 * 特性：渐变面积填充、峰值/谷值标记、手指拖动或点击查看具体数值，
 * 入场时曲线自左向右生长。
 */
@Composable
fun TrendChart(
    points: List<Pair<BodyMeasurement, Double>>,
    metric: HistoryMetric,
    unit: WeightUnit = WeightUnit.KG,
    modifier: Modifier = Modifier
) {
    val palette = hyperPalette
    val accent = MiuixTheme.colorScheme.primary
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    var selectedIndex by remember(points) { mutableStateOf<Int?>(null) }
    val progress = remember(points) { Animatable(0f) }

    LaunchedEffect(points) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(650))
    }

    val values = points.map { it.second }
    val minValue = values.min()
    val maxValue = values.max()
    val span = max(maxValue - minValue, 0.001)

    val labelColor = MiuixTheme.colorScheme.onSurfaceContainerVariant
    val gridColor = MiuixTheme.colorScheme.dividerLine
    val dateFormat = remember { SimpleDateFormat("MM/dd", Locale.getDefault()) }

    Canvas(
        modifier = modifier
            .pointerInput(points) {
                detectTapGestures { offset ->
                    selectedIndex = nearestIndex(offset.x, size.width, points.size)
                }
            }
            .pointerInput(points) {
                detectDragGestures(
                    onDragStart = { offset ->
                        selectedIndex = nearestIndex(offset.x, size.width, points.size)
                    },
                    onDrag = { change, _ ->
                        selectedIndex = nearestIndex(change.position.x, size.width, points.size)
                        change.consume()
                    }
                )
            }
    ) {
        val leftPad = 10.dp.toPx()
        val rightPad = 14.dp.toPx()
        val topPad = 26.dp.toPx()
        val bottomPad = 22.dp.toPx()
        val chartWidth = size.width - leftPad - rightPad
        val chartHeight = size.height - topPad - bottomPad

        fun xFor(index: Int): Float = if (points.size == 1) {
            leftPad + chartWidth / 2f
        } else {
            leftPad + chartWidth * index / (points.size - 1f)
        }

        fun yFor(value: Double): Float {
            val ratio = ((value - minValue) / span).toFloat()
            return topPad + chartHeight * (1f - ratio) * 0.92f + chartHeight * 0.04f
        }

        // 网格
        for (i in 0..3) {
            val y = topPad + chartHeight * i / 3f
            drawLine(
                color = gridColor,
                start = Offset(leftPad, y),
                end = Offset(size.width - rightPad, y),
                strokeWidth = 1f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 10f))
            )
        }

        if (points.isEmpty()) return@Canvas

        val path = Path()
        val coords = points.indices.map { Offset(xFor(it), yFor(points[it].second)) }
        val visibleWidth = chartWidth * progress.value

        path.moveTo(coords[0].x, coords[0].y)
        if (coords.size == 1) {
            path.lineTo(coords[0].x + 0.01f, coords[0].y)
        } else {
            for (i in 0 until coords.size - 1) {
                val p0 = coords[i]
                val p1 = coords[i + 1]
                val midX = (p0.x + p1.x) / 2f
                path.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
        }

        // 面积填充
        val areaPath = Path().apply {
            addPath(path)
            lineTo(coords.last().x, topPad + chartHeight)
            lineTo(coords.first().x, topPad + chartHeight)
            close()
        }
        drawPath(
            path = areaPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    accent.copy(alpha = 0.26f),
                    accent.copy(alpha = 0.02f)
                ),
                startY = topPad,
                endY = topPad + chartHeight
            )
        )

        // 曲线（按进度裁剪生长）
        clipRect(right = leftPad + visibleWidth) {
            drawPath(
                path = path,
                color = accent,
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // 数据点：每个点都用同一枚「白圈 + 实心蓝点」；
        // 点数超过 10 个时改为小实心点，只保留首尾与选中点的大圆环，
        // 否则点会挨成串珠，反而看不清走势。
        val dense = coords.size > 10
        coords.forEachIndexed { index, point ->
            val isAnchor = index == 0 || index == coords.lastIndex || index == selectedIndex
            if (!dense || isAnchor) {
                drawCircle(color = Color.White, radius = 4.6.dp.toPx(), center = point)
                drawCircle(color = accent, radius = 3.4.dp.toPx(), center = point)
            } else {
                drawCircle(color = accent, radius = 2.dp.toPx(), center = point)
            }
        }

        // 首尾日期
        val firstDate = dateFormat.format(Date(points.first().first.measuredAtEpochMs))
        val lastDate = dateFormat.format(Date(points.last().first.measuredAtEpochMs))
        val dateStyle = TextStyle(fontSize = 10.sp, color = labelColor)
        drawText(
            textMeasurer = textMeasurer,
            text = firstDate,
            topLeft = Offset(leftPad, size.height - bottomPad + 3.dp.toPx()),
            style = dateStyle
        )
        val lastLayout = textMeasurer.measure(lastDate, dateStyle)
        drawText(
            textMeasurer = textMeasurer,
            text = lastDate,
            topLeft = Offset(
                size.width - rightPad - lastLayout.size.width,
                size.height - bottomPad + 3.dp.toPx()
            ),
            style = dateStyle
        )

        // 选中气泡
        selectedIndex?.let { index ->
            val point = coords[index.coerceIn(0, coords.lastIndex)]
            drawLine(
                color = accent.copy(alpha = 0.45f),
                start = Offset(point.x, topPad - 6.dp.toPx()),
                end = Offset(point.x, topPad + chartHeight),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f))
            )
            val label = metric.format(points[index].second, unit)
            val layout = textMeasurer.measure(
                label,
                TextStyle(fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
            )
            val bubbleWidth = layout.size.width + 16.dp.toPx()
            val bubbleHeight = layout.size.height + 10.dp.toPx()
            val bx = (point.x - bubbleWidth / 2f).coerceIn(leftPad, size.width - rightPad - bubbleWidth)
            val by = (point.y - bubbleHeight - 12.dp.toPx()).coerceAtLeast(0f)
            drawRoundRect(
                color = accent,
                topLeft = Offset(bx, by),
                size = androidx.compose.ui.geometry.Size(bubbleWidth, bubbleHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(bubbleHeight / 2f)
            )
            drawText(
                textMeasurer = textMeasurer,
                text = label,
                topLeft = Offset(bx + 8.dp.toPx(), by + 5.dp.toPx()),
                style = TextStyle(fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
            )
        }
    }
}

private fun nearestIndex(x: Float, width: Int, count: Int): Int {
    if (count <= 1) return 0
    val leftPad = width * 0.03f
    val usable = width * 0.92f
    val ratio = ((x - leftPad) / usable).coerceIn(0f, 1f)
    return (ratio * (count - 1)).roundToInt().coerceIn(0, count - 1)
}

/** 成员切换弹窗。 */
@Composable
fun MemberSelectionDialog(
    members: List<FamilyMember>,
    selectedMemberId: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = hyperPalette
    OverlayDialog(
        show = true,
        title = "切换成员",
        summary = "仅显示所选成员的测量趋势与记录",
        onDismissRequest = onDismiss,
        surface = glassDialogSurfaceForApp()
    ) {
        Column {
            MemberRow("全部成员", "汇总所有家庭成员的记录", selectedMemberId == null, palette.accentBlue) {
                onSelect(null)
            }
            members.forEach { member ->
                MemberRow(
                    title = member.name,
                    subtitle = "${if (member.sex == Sex.MALE) "男" else "女"} · ${member.heightCm.toInt()}cm",
                    selected = member.id == selectedMemberId,
                    accent = if (member.sex == Sex.MALE) palette.accentBlue else palette.accentPurple
                ) { onSelect(member.id) }
            }
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.surfaceContainerHighest, contentColor = MiuixTheme.colorScheme.onSurfaceContainerHighest)
            ) {
                Text("取消", fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun MemberRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.10f) else Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Person, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onSurfaceContainer
            )
            Text(
                text = subtitle,
                fontSize = 11.5.sp,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
        }
        if (selected) {
            Text(
                text = "已选",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = accent
            )
        }
    }
}

/** 分享趋势文本报告。 */
fun shareTrendReport(
    context: android.content.Context,
    memberName: String,
    stats: TrendStatistics,
    metric: HistoryMetric,
    timeRange: HistoryTimeRange,
    unit: WeightUnit = WeightUnit.KG
) {
    val body = buildString {
        appendLine("【体重秤 · $memberName 的${metric.label}趋势】")
        appendLine("周期：${timeRange.label}（${stats.dateRangeText}）")
        appendLine("记录天数：${stats.distinctDays} 天")
        appendLine("期初：${stats.earliest?.second?.let { metric.format(it, unit) } ?: "--"}")
        appendLine("最新：${stats.latest?.second?.let { metric.format(it, unit) } ?: "--"}")
        appendLine("均值：${metric.format(stats.average, unit)}")
        appendLine("最高：${stats.maxPoint?.second?.let { metric.format(it, unit) } ?: "--"}")
        appendLine("最低：${stats.minPoint?.second?.let { metric.format(it, unit) } ?: "--"}")
        appendLine()
        append(stats.healthTip)
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "体重秤趋势报告")
        putExtra(Intent.EXTRA_TEXT, body)
    }
    context.startActivity(Intent.createChooser(intent, "分享趋势报告"))
}

// ─────────────────────────────────────────────────────────────────────────────
// 数字记录明细
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun HistoryRecordsScreen(
    viewModel: HistoryViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val history by viewModel.history.collectAsState()
    val members by viewModel.members.collectAsState()
    val selectedMemberId by viewModel.selectedMemberId.collectAsState()
    val weightUnit by viewModel.weightUnit.collectAsState()

    LaunchedEffect(history.size, history.firstOrNull()?.measuredAtEpochMs) {
        viewModel.markRecordsAsViewed()
    }

    val dateFormat = remember { SimpleDateFormat("MM月dd日 HH:mm", Locale.getDefault()) }
    var measurementToDelete by remember { mutableStateOf<BodyMeasurement?>(null) }
    var rebindTargetMeasurement by remember { mutableStateOf<BodyMeasurement?>(null) }
    // 记录明细多选：selectionMode 开启后整卡点击变为勾选，删除入口改为批量删除
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }

    val filteredHistory = remember(history, selectedMemberId, members) {
        if (selectedMemberId == null || members.size <= 1) {
            history
        } else {
            history.filter { it.memberId == selectedMemberId || it.memberId == null }
        }
    }

    // 切换成员筛选或记录被删除后，把已失效的勾选清掉，避免「删了不在列表里的记录」
    LaunchedEffect(filteredHistory) {
        val validIds = filteredHistory.map { it.id }.toSet()
        selectedIds = selectedIds.intersect(validIds)
    }

    rebindTargetMeasurement?.let { target ->
        RebindMemberDialog(
            measurement = target,
            members = members,
            unit = weightUnit,
            onSelectMember = { member ->
                viewModel.rebindMeasurement(target, member)
                rebindTargetMeasurement = null
            },
            onDismiss = { rebindTargetMeasurement = null }
        )
    }

    measurementToDelete?.let { target ->
        OverlayDialog(
            show = true,
            title = "删除记录",
            summary = "${dateFormat.format(Date(target.measuredAtEpochMs))} · " +
                "${WeightFormatter.formatWithUnit(target.weightKg, weightUnit)}，删除后无法撤销",
            onDismissRequest = { measurementToDelete = null },
            surface = glassDialogSurfaceForApp()
        ) {
            Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
                Button(
                    onClick = { measurementToDelete = null },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.surfaceContainerHighest, contentColor = MiuixTheme.colorScheme.onSurfaceContainerHighest)
                ) {
                    Text("取消", fontSize = 16.sp)
                }
                Button(
                    onClick = {
                        viewModel.deleteMeasurement(target)
                        measurementToDelete = null
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        color = hyperPalette.accentRed,
                        contentColor = Color.White
                    )
                ) {
                    Text("删除", fontSize = 16.sp)
                }
            }
        }
    }

    if (showBatchDeleteConfirm) {
        val count = selectedIds.size
        OverlayDialog(
            show = true,
            title = "删除选中记录",
            summary = "删除选中的 $count 条记录，删除后无法撤销",
            onDismissRequest = { showBatchDeleteConfirm = false },
            surface = glassDialogSurfaceForApp()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showBatchDeleteConfirm = false },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.surfaceContainerHighest, contentColor = MiuixTheme.colorScheme.onSurfaceContainerHighest)
                ) {
                    Text("取消", fontSize = 16.sp)
                }
                Button(
                    onClick = {
                        viewModel.deleteMeasurements(filteredHistory.filter { it.id in selectedIds })
                        showBatchDeleteConfirm = false
                        selectedIds = emptySet()
                        selectionMode = false
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        color = hyperPalette.accentRed,
                        contentColor = Color.White
                    )
                ) {
                    Text("删除 $count 条", fontSize = 16.sp)
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        val latest = filteredHistory.firstOrNull()
        // 副标题统一标注当前查看范围：全员显示「全部成员」，指定成员显示「成员 XX」。
        // 无记录时也照常显示对应成员名（「还没有测量记录」由下方状态条表达），不再缺失。
        val filterLabel = if (selectedMemberId == null || members.size <= 1) {
            "全部成员"
        } else {
            members.firstOrNull { it.id == selectedMemberId }?.let { "成员 ${it.name}" } ?: "全部成员"
        }
        var listVisible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            // 首帧之后再放行，让列表有一次「淡入 + 上浮」，与配对页设备列表出现的节奏一致
            listVisible = true
        }

        // 顶部：与「绑定体脂秤」同一个骨架组件（42dp 图标块 + 26sp 标题 + 右上返回）
        HyperPageHeroHeader(
            icon = Icons.Rounded.ReceiptLong,
            title = "数字记录明细",
            // 副标题统一显示成员范围（全部成员 / 成员 XX），无记录时也保留人名标注
            subtitle = filterLabel,
            onBack = onNavigateBack,
            actions = {
                HyperPill(
                    text = if (selectionMode) "取消" else "多选",
                    onClick = {
                        selectionMode = !selectionMode
                        selectedIds = emptySet()
                    }
                )
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            // 状态条：与配对页「已发现附近设备」同一组件，呼吸点持续跳动
            HyperStatusBanner(
                text = latest?.let {
                    "最近一次 ${WeightFormatter.formatWithUnit(it.weightKg, weightUnit)} · 共 ${filteredHistory.size} 条记录"
                } ?: "还没有记录 · 完成一次称重就会出现在这里",
                tint = if (latest == null) MiuixTheme.colorScheme.onSurfaceContainerVariant
                else MiuixTheme.colorScheme.primary,
                animateDot = latest != null
            )

            Spacer(Modifier.height(12.dp))

            if (members.size > 1) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        HyperPill(
                            text = "全部 ${history.size}",
                            contentColor = if (selectedMemberId == null) MiuixTheme.colorScheme.primary
                            else MiuixTheme.colorScheme.onSurfaceContainerVariant,
                            containerColor = if (selectedMemberId == null)
                                MiuixTheme.colorScheme.primary.copy(alpha = 0.10f)
                            else hyperPalette.trackBackground,
                            onClick = { viewModel.selectMember(null) }
                        )
                    }
                    items(members, key = { it.id }) { member ->
                        val count = history.count { it.memberId == member.id }
                        val selected = selectedMemberId == member.id
                        HyperPill(
                            text = "${member.name} $count",
                            contentColor = if (selected) MiuixTheme.colorScheme.primary
                            else MiuixTheme.colorScheme.onSurfaceContainerVariant,
                            containerColor = if (selected)
                                MiuixTheme.colorScheme.primary.copy(alpha = 0.10f)
                            else hyperPalette.trackBackground,
                            onClick = { viewModel.selectMember(member.id) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            // 删除第二处「全部记录」分区标签：状态条已表达「共 N 条记录」，成员筛选时顶部副标题也有「成员 XX」。
            Spacer(Modifier.height(2.dp))

            if (selectionMode && filteredHistory.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HyperPill(
                        text = if (selectedIds.size == filteredHistory.size) "取消全选" else "全选",
                        onClick = {
                            selectedIds = if (selectedIds.size == filteredHistory.size) {
                                emptySet()
                            } else {
                                filteredHistory.map { it.id }.toSet()
                            }
                        }
                    )
                    Spacer(Modifier.weight(1f))
                    if (selectedIds.isNotEmpty()) {
                        HyperPill(
                            text = "删除 ${selectedIds.size} 条",
                            contentColor = hyperPalette.accentRed,
                            containerColor = hyperPalette.accentRed.copy(alpha = 0.12f),
                            onClick = { showBatchDeleteConfirm = true }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            if (filteredHistory.isEmpty()) {
                HyperHeroEmptyState(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "还没有测量记录",
                    description = "双脚站上秤面完成一次称重，记录会立刻出现在这里"
                )
            } else {
                AnimatedVisibility(
                    visible = listVisible,
                    enter = fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 16 },
                    modifier = Modifier.weight(1f)
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredHistory, key = { it.id }) { measurement ->
                            Column(modifier = Modifier.animateItem()) {
                                MeasurementCard(
                                    measurement = measurement,
                                    dateStr = dateFormat.format(Date(measurement.measuredAtEpochMs)),
                                    unit = weightUnit,
                                    onDelete = { measurementToDelete = measurement },
                                    onNavigateToDetail = onNavigateToDetail,
                                    onRebindClick = if (selectionMode) null else ({ rebindTargetMeasurement = measurement }),
                                    selectionMode = selectionMode,
                                    selected = measurement.id in selectedIds,
                                    onToggleSelect = {
                                        selectedIds = if (measurement.id in selectedIds) {
                                            selectedIds - measurement.id
                                        } else {
                                            selectedIds + measurement.id
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 子页面头部：返回按钮 + 标题。 */
@Composable
fun SubPageHeader(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    actions: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 10.dp, top = 8.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onBackground
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
            }
        }
        actions()
        Spacer(Modifier.width(4.dp))
        // 返回统一在右上角
        SubPageBackButton(onClick = onBack)
    }
}

@Composable
fun MeasurementCard(
    measurement: BodyMeasurement,
    dateStr: String,
    unit: WeightUnit = WeightUnit.KG,
    onDelete: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onRebindClick: (() -> Unit)? = null,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onToggleSelect: () -> Unit = {}
) {
    val palette = hyperPalette
    val hasBia = measurement.impedanceOhm > 0.0 && measurement.bodyFatPct > 0.0
    val memberName = measurement.memberNameSnapshot

    // 卡片结构与「绑定体脂秤」页的设备卡同构：
    // 42dp 图标块 + 主副标题 + 右上操作 + 底部整宽按钮，卡片本身不再响应点击
    HyperCard(
        modifier = Modifier.fillMaxWidth().then(
            if (!selectionMode && com.example.dianzicheng.ui.nav.LocalInNavDisplay.current) {
                Modifier.navTransitionSource(
                    com.example.dianzicheng.ui.nav.AppRoute.Detail(measurement.id),
                    containerColor = hyperPalette.whiteCardVeilColor,
                    sourceKey = "record_card_${measurement.id}",
                )
            } else Modifier
        ),
        // 多选模式下整卡点击变为勾选，否则进详情
        onClick = {
            if (selectionMode) onToggleSelect() else onNavigateToDetail(measurement.id)
        }
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Scale,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.primary,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dateStr,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurfaceContainer
                    )
                    Text(
                        text = if (hasBia) "体成分已解析 · 阻抗 ${measurement.impedanceOhm.toInt()}Ω"
                        else "仅体重数据",
                        fontSize = 11.sp,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (selectionMode) {
                    // 多选态：用勾选圆点替代单条删除按钮，整卡点击都会切换选中
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (selected) MiuixTheme.colorScheme.primary else Color.Transparent)
                            .then(
                                if (selected) Modifier else Modifier.border(
                                    1.5.dp,
                                    MiuixTheme.colorScheme.outline,
                                    CircleShape
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "已选中",
                                tint = MiuixTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                } else {
                    HyperIconButton(
                        icon = Icons.Rounded.Delete,
                        contentDescription = "删除",
                        size = 36.dp,
                        iconSize = 18.dp,
                        background = Color.Transparent,
                        onClick = onDelete
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = WeightFormatter.format(measurement.weightKg, unit),
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurfaceContainer
                )
                Text(
                    text = " ${unit.label}",
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Spacer(Modifier.weight(1f))
                HyperPill(
                    text = memberName ?: "未匹配",
                    icon = if (memberName != null) Icons.Rounded.Person else Icons.Rounded.PersonAdd,
                    contentColor = if (memberName != null) MiuixTheme.colorScheme.primary else palette.accentOrange,
                    containerColor = if (memberName != null) MiuixTheme.colorScheme.primary.copy(alpha = 0.10f)
                    else palette.accentOrange.copy(alpha = 0.12f),
                    fontSize = 11f,
                    onClick = onRebindClick
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniMetric(
                    "体脂",
                    if (hasBia) String.format(Locale.getDefault(), "%.1f%%", measurement.bodyFatPct) else "--",
                    Modifier.weight(1f)
                )
                MiniMetric(
                    "BMI",
                    if (measurement.bmi > 0.0) String.format(Locale.getDefault(), "%.1f", measurement.bmi) else "--",
                    Modifier.weight(1f)
                )
                MiniMetric(
                    "肌肉",
                    if (hasBia) "${WeightFormatter.format(measurement.muscleKg, unit, 1)}${unit.label}" else "--",
                    Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(12.dp))

            // 与配对卡「立即绑定」同尺寸的整宽按钮，次要色避免整屏蓝色按钮
            Button(
                onClick = { onNavigateToDetail(measurement.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp),
                colors = ButtonDefaults.buttonColors(
                    color = MiuixTheme.colorScheme.secondaryVariant,
                    contentColor = MiuixTheme.colorScheme.onSecondaryVariant
                )
            ) {
                Text("查看详情", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun MiniMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(hyperPalette.trackBackground)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MiuixTheme.colorScheme.onSurfaceContainer
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 单次测量详情
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun MeasurementDetailScreen(
    measurementId: String,
    viewModel: HistoryViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToMetric: (String) -> Unit = {},
    onNavigateToBodyType: (String) -> Unit = {}
) {
    val history by viewModel.history.collectAsState()
    val members by viewModel.members.collectAsState()
    val measurement = history.find { it.id == measurementId }
    val weightUnit by viewModel.weightUnit.collectAsState()
    var showRebindDialog by remember { mutableStateOf(false) }
    val palette = hyperPalette
    val dateFormat = remember { SimpleDateFormat("yyyy年MM月dd日 HH:mm:ss", Locale.getDefault()) }

    if (showRebindDialog && measurement != null) {
        RebindMemberDialog(
            measurement = measurement,
            members = members,
            unit = weightUnit,
            onSelectMember = { member ->
                viewModel.rebindMeasurement(measurement, member)
                showRebindDialog = false
            },
            onDismiss = { showRebindDialog = false }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // 与其他子页面同一套骨架：图标块 + 26sp 标题 + 右上返回
        HyperPageHeroHeader(
            icon = Icons.Rounded.Scale,
            title = "测量详情",
            subtitle = measurement?.let { dateFormat.format(Date(it.measuredAtEpochMs)) }
                ?: "记录不存在",
            onBack = onNavigateBack
        )

        if (measurement == null) {
            HyperEmptyState(
                title = "未找到该测量记录",
                description = "记录可能已被删除",
                icon = Icons.Rounded.ReceiptLong,
                modifier = Modifier.fillMaxWidth()
            )
            return@Column
        }

        // 与首页结果卡共用同一套指标详情参数：详情里的六项指标都可点击跳转。
        val detailMember = members.firstOrNull { it.id == measurement.memberId }
        val detailAge = measurement.ageUsed.takeIf { it > 0 } ?: 30
        val detailHeightCm = measurement.heightCmUsed.takeIf { it > 0 }
            ?: detailMember?.heightCm ?: 170.0
        val detailSex = detailMember?.sex ?: Sex.MALE
        val detailValues = com.example.dianzicheng.domain.MetricKey.entries
            .associateWith { k -> com.example.dianzicheng.domain.MetricCatalog.valueOf(k, measurement) ?: 0.0 }
        // 详情页指标格显示状态标签，按本条记录的性别/年龄/身高/体重评估所在区间
        fun detailStatus(key: com.example.dianzicheng.domain.MetricKey): String? {
            val v = detailValues[key] ?: return null
            if (v <= 0.0) return null
            return com.example.dianzicheng.domain.MetricCatalog.evaluate(
                key = key, value = v, sex = detailSex, age = detailAge,
                weightKg = measurement.weightKg, heightCm = detailHeightCm
            ).band.label
        }
        fun detailMetricPath(key: com.example.dianzicheng.domain.MetricKey): String =
            buildMetricGuideRoute(key, detailValues, detailSex, detailAge, measurement.weightKg, detailHeightCm)
        val onDetailMetricClick: (com.example.dianzicheng.domain.MetricKey) -> Unit = { key ->
            onNavigateToMetric(detailMetricPath(key))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HyperCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
                // 数值、单位、成员胶囊排在同一条基线上：
                // 单位紧跟在数字右侧，成员靠右对齐，卡片左边缘就是排版的起点，比居中对齐更规整
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = WeightFormatter.format(measurement.weightKg, weightUnit),
                        fontSize = 58.sp,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.primary
                    )
                    Text(
                        text = weightUnit.label,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        modifier = Modifier.padding(start = 6.dp, bottom = 10.dp)
                    )
                    Spacer(Modifier.weight(1f))
                    HyperPill(
                        text = measurement.memberNameSnapshot ?: "未匹配",
                        icon = Icons.Rounded.Person,
                        contentColor = MiuixTheme.colorScheme.primary,
                        containerColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.10f),
                        onClick = { showRebindDialog = true },
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            val hasBia = measurement.impedanceOhm > 0.0 && measurement.bodyFatPct > 0.0
            HyperCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        text = "身体数据分析",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onSurfaceContainer
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                        DetailCell("BMI", if (measurement.bmi > 0.0) String.format(Locale.getDefault(), "%.1f", measurement.bmi) else "--", Modifier.weight(1f), status = detailStatus(com.example.dianzicheng.domain.MetricKey.BMI), navSourcePath = detailMetricPath(com.example.dianzicheng.domain.MetricKey.BMI)) { onDetailMetricClick(com.example.dianzicheng.domain.MetricKey.BMI) }
                        DetailCell("体脂率", if (hasBia) String.format(Locale.getDefault(), "%.1f%%", measurement.bodyFatPct) else "--", Modifier.weight(1f), status = detailStatus(com.example.dianzicheng.domain.MetricKey.BODY_FAT), navSourcePath = detailMetricPath(com.example.dianzicheng.domain.MetricKey.BODY_FAT)) { onDetailMetricClick(com.example.dianzicheng.domain.MetricKey.BODY_FAT) }
                        DetailCell("水分", if (hasBia) String.format(Locale.getDefault(), "%.1f%%", measurement.waterPct) else "--", Modifier.weight(1f), status = detailStatus(com.example.dianzicheng.domain.MetricKey.WATER), navSourcePath = detailMetricPath(com.example.dianzicheng.domain.MetricKey.WATER)) { onDetailMetricClick(com.example.dianzicheng.domain.MetricKey.WATER) }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                        DetailCell("肌肉量", if (hasBia) "${WeightFormatter.format(measurement.muscleKg, weightUnit, 1)}${weightUnit.label}" else "--", Modifier.weight(1f), status = detailStatus(com.example.dianzicheng.domain.MetricKey.MUSCLE), navSourcePath = detailMetricPath(com.example.dianzicheng.domain.MetricKey.MUSCLE)) { onDetailMetricClick(com.example.dianzicheng.domain.MetricKey.MUSCLE) }
                        DetailCell("蛋白质", if (hasBia) String.format(Locale.getDefault(), "%.1f%%", measurement.proteinPct) else "--", Modifier.weight(1f), status = detailStatus(com.example.dianzicheng.domain.MetricKey.PROTEIN), navSourcePath = detailMetricPath(com.example.dianzicheng.domain.MetricKey.PROTEIN)) { onDetailMetricClick(com.example.dianzicheng.domain.MetricKey.PROTEIN) }
                        DetailCell("骨量", if (hasBia) "${WeightFormatter.format(measurement.boneMassKg, weightUnit, 1)}${weightUnit.label}" else "--", Modifier.weight(1f), status = detailStatus(com.example.dianzicheng.domain.MetricKey.BONE), navSourcePath = detailMetricPath(com.example.dianzicheng.domain.MetricKey.BONE)) { onDetailMetricClick(com.example.dianzicheng.domain.MetricKey.BONE) }
                    }

                    if (measurement.ageUsed > 0 || measurement.algorithmId.isNotEmpty() ||
                        measurement.impedanceOhm > 0.0
                    ) {
                        Spacer(Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MiuixTheme.colorScheme.dividerLine)
                        )
                        Spacer(Modifier.height(10.dp))
                        val algoName = com.example.dianzicheng.domain.BodyAlgorithmType.entries
                            .firstOrNull { it.id == measurement.algorithmId }?.displayName ?: "未记录"
                        // 阻抗是原始传感读数，和「计算依据」同属元信息，放这里比单独占一格更紧凑
                        val impedanceText = if (measurement.impedanceOhm > 0.0) {
                            " · 阻抗 ${measurement.impedanceOhm.toInt()}Ω"
                        } else {
                            ""
                        }
                        Text(
                            text = "计算依据：${measurement.ageUsed}岁 · ${measurement.heightCmUsed.toInt()}cm · $algoName$impedanceText",
                            fontSize = 11.5.sp,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                    }
                    if (measurement.recalcCount > 0) {
                        Text(
                            text = "已重算 ${measurement.recalcCount} 次，最近：${dateFormat.format(Date(measurement.lastRecalcAtEpochMs))}",
                            fontSize = 11.5.sp,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            // 综合数据分析：完全离线，复用内置 MetricCatalog 的中国成人参考区间与建议
            HealthAnalysisCard(
                values = detailValues,
                sex = detailSex,
                age = detailAge,
                weightKg = measurement.weightKg,
                heightCm = detailHeightCm,
                unit = weightUnit,
                // 分析行用 &src=analysis 生成独立 destination，避免与六宫格指标格
                // 注册到同一 route 造成 Miuix 返回锚点捕获冲突（偶发丢失一镜到底）。
                metricRoute = { key -> detailMetricPath(key) + "&src=analysis" },
                onMetricClick = onDetailMetricClick,
                onMetricRouteClick = { path -> onNavigateToMetric(path) }
            )

            // 体型卡：与首页/趋势页一致，点进体型详情页看九宫格判定与解释
            val detailBodyEval = if (hasBia) com.example.dianzicheng.ui.evaluateBodyType(
                measurement.bodyFatPct, measurement.muscleKg, measurement.weightKg, detailSex, detailAge
            ) else null
            if (detailBodyEval != null) {
                Spacer(Modifier.height(12.dp))
                val detailBodyPath = com.example.dianzicheng.ui.buildBodyTypeRoute(
                    measurement.bodyFatPct, measurement.muscleKg,
                    measurement.weightKg, detailSex, detailAge
                )
                HyperCard(
                    modifier = Modifier.fillMaxWidth().then(
                        if (com.example.dianzicheng.ui.nav.LocalInNavDisplay.current) {
                            Modifier.navTransitionSource(
                                com.example.dianzicheng.ui.nav.AppRoute.BodyType(detailBodyPath),
                                containerColor = hyperPalette.greenCardVeilColor,
                                sourceKey = "detail_body_type",
                            )
                        } else Modifier
                    ),
                    onClick = { onNavigateToBodyType(detailBodyPath) }
                ) {
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("体型", fontSize = 15.sp, fontWeight = FontWeight.Bold,
                                    color = MiuixTheme.colorScheme.onSurfaceContainer)
                                Spacer(Modifier.height(2.dp))
                                Text("体脂率 × 肌肉量九宫格", fontSize = 11.5.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant)
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null,
                                tint = MiuixTheme.colorScheme.onSurfaceContainerVariant, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.accentGreen.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Person, contentDescription = null,
                                    tint = palette.accentGreen, modifier = Modifier.size(26.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(detailBodyEval.type.title, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                                    color = MiuixTheme.colorScheme.onSurfaceContainer)
                                Text("${detailBodyEval.type.fat.label} · ${detailBodyEval.type.muscle.label}",
                                    fontSize = 11.5.sp, color = MiuixTheme.colorScheme.onSurfaceContainerVariant)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("点击查看 9 种体型判定标准与解释", fontSize = 11.5.sp,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant)
                    }
                }
            }

            if (!hasBia) {
                Spacer(Modifier.height(12.dp))
                HyperPill(
                    text = "本次未测得阻抗，体成分为智能估算值",
                    contentColor = palette.accentOrange,
                    containerColor = palette.accentOrange.copy(alpha = 0.12f)
                )
            }
        }
    }
}

/**
 * 综合数据分析卡片（离线算法）。
 * 复用 [MetricCatalog] 的参考区间与分档建议：列出需关注指标、正常范围、注意事项与建议运动/饮食，
 * 依据为中国成人标准（BMI 18.5/24/28、体脂率按性别年龄），全部本地计算，无需联网。
 */
/**
 * 详情页段落文字：标签 + 正文合为一段（不单独加粗，撤回 Canvas 方案）。
 * 用 LineBreak 的 Strict 策略做中文标点避头（，。、！？：；等不出现在行首）。
 */
@Composable
private fun BoldLabelText(
    label: String,
    body: String,
    fontSize: androidx.compose.ui.unit.TextUnit = 11.5.sp,
    lineHeight: androidx.compose.ui.unit.TextUnit = 17.sp
) {
    Text(
        text = label + body,
        fontSize = fontSize,
        lineHeight = lineHeight,
        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
        style = TextStyle(
            lineBreak = androidx.compose.ui.text.style.LineBreak(
                strategy = androidx.compose.ui.text.style.LineBreak.Strategy.HighQuality,
                strictness = androidx.compose.ui.text.style.LineBreak.Strictness.Strict,
                wordBreak = androidx.compose.ui.text.style.LineBreak.WordBreak.Default
            )
        )
    )
}

@Composable
private fun HealthAnalysisCard(
    values: Map<com.example.dianzicheng.domain.MetricKey, Double>,
    sex: com.example.dianzicheng.domain.Sex,
    age: Int,
    weightKg: Double,
    heightCm: Double,
    unit: WeightUnit,
    metricRoute: (com.example.dianzicheng.domain.MetricKey) -> String = { "" },
    onMetricClick: (com.example.dianzicheng.domain.MetricKey) -> Unit,
    /** 用完整 path 导航：与源绑定的 destination 严格一致，避免与六宫格撞车。 */
    onMetricRouteClick: (String) -> Unit = { }
) {
    val palette = hyperPalette
    val keys = com.example.dianzicheng.domain.MetricKey.entries

    data class Item(
        val key: com.example.dianzicheng.domain.MetricKey,
        val valueText: String,
        val status: String,
        val tone: Int,
        val normalRange: String,
        val analysis: String,
        val exercise: String,
        val diet: String
    )

    val items = keys.mapNotNull { key ->
        val v = values[key] ?: return@mapNotNull null
        if (v <= 0.0) return@mapNotNull null
        val ref = com.example.dianzicheng.domain.MetricCatalog.referenceFor(key, sex, age, weightKg, heightCm)
        val ev = com.example.dianzicheng.domain.MetricCatalog.evaluate(key, v, sex, age, weightKg, heightCm)
        val standardBand = ref.bands.firstOrNull { it.tone == 1 }
        val normalRange = if (standardBand != null) {
            fun fmt(x: Double): String = when (key) {
                com.example.dianzicheng.domain.MetricKey.BMI -> String.format(Locale.getDefault(), "%.1f", x)
                com.example.dianzicheng.domain.MetricKey.BODY_FAT,
                com.example.dianzicheng.domain.MetricKey.WATER,
                com.example.dianzicheng.domain.MetricKey.PROTEIN -> String.format(Locale.getDefault(), "%.0f%%", x)
                else -> "${WeightFormatter.format(x, unit, 1)}${unit.label}"
            }
            val hi = if (standardBand.max == Double.MAX_VALUE) "以上" else fmt(standardBand.max)
            "${fmt(standardBand.min)}~$hi"
        } else "—"
        val advice = com.example.dianzicheng.domain.MetricCatalog.adviceFor(key, ev.band.tone)
        Item(
            key = key,
            valueText = when (key) {
                com.example.dianzicheng.domain.MetricKey.BMI -> String.format(Locale.getDefault(), "%.1f", v)
                com.example.dianzicheng.domain.MetricKey.BODY_FAT,
                com.example.dianzicheng.domain.MetricKey.WATER,
                com.example.dianzicheng.domain.MetricKey.PROTEIN -> String.format(Locale.getDefault(), "%.1f%%", v)
                else -> "${WeightFormatter.format(v, unit, 1)}${unit.label}"
            },
            status = ev.band.label,
            tone = ev.band.tone,
            normalRange = normalRange,
            analysis = ref.analysis,
            exercise = advice.first,
            diet = advice.second
        )
    }

    val attention = items.filter { it.tone != 1 }

    Spacer(Modifier.height(12.dp))
    HyperCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Text(
                text = "综合数据分析",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurfaceContainer
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "依据中国成人标准离线评估，仅供参考，不构成医疗诊断。",
                fontSize = 11.sp,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
            Spacer(Modifier.height(12.dp))

            if (attention.isEmpty()) {
                Text(
                    text = "✅ 各项指标均在正常范围，继续保持规律作息与均衡饮食。",
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp,
                    color = palette.accentGreen
                )
            } else {
                Text(
                    text = "${attention.size} 项需关注：${attention.joinToString("、") { it.key.label }}",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.accentOrange
                )
                Spacer(Modifier.height(10.dp))
            }

            attention.forEach { item ->
                val toneColor = bandToneColor(item.tone)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        // 一镜到底源：分析行从自身位置展开为指标详情页。
                        // source 必须在 surface/clip 之前，且背景是不透明实色（= veil 色），
                        // 否则录制层会叠在透明底上、返回时二次叠加闪色。
                        .then(
                            if (com.example.dianzicheng.ui.nav.LocalInNavDisplay.current) {
                                val path = metricRoute(item.key)
                                if (path.isNotEmpty()) Modifier.navTransitionSource(
                                    com.example.dianzicheng.ui.nav.AppRoute.Metric(path),
                                    containerColor = hyperPalette.cardVeilColor,
                                    sourceKey = "analysis_${item.key.name}",
                                ) else Modifier
                            } else Modifier
                        )
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.cardVeilColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                val path = metricRoute(item.key)
                                if (path.isNotEmpty()) onMetricRouteClick(path) else onMetricClick(item.key)
                            }
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(item.key.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurfaceContainer)
                        Spacer(Modifier.width(8.dp))
                        Text("${item.valueText} · ${item.status}", fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold, color = toneColor)
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceContainerVariant, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    BoldLabelText("正常范围：", item.normalRange, fontSize = 11.5.sp)
                    Spacer(Modifier.height(9.dp))
                    BoldLabelText("注意：", item.analysis, fontSize = 11.5.sp)
                    Spacer(Modifier.height(9.dp))
                    BoldLabelText("运动建议：", item.exercise, fontSize = 11.5.sp)
                    Spacer(Modifier.height(9.dp))
                    BoldLabelText("饮食建议：", item.diet, fontSize = 11.5.sp)
                }
                Spacer(Modifier.height(8.dp))
            }

            if (items.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "测量小提示：固定晨起空腹、如厕后赤脚测量，看趋势比单次数值更有意义。",
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
            }
        }
    }
}

@Composable
private fun DetailCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    status: String? = null,
    navSourcePath: String? = null,
    onClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .height(72.dp)
            // 一镜到底源：指标格从自身位置展开为指标详情页。
            // source 必须在 surface/clip 之前；不透明实底 = veil 色，避免返回二次叠加闪色。
            .then(
                if (navSourcePath != null && com.example.dianzicheng.ui.nav.LocalInNavDisplay.current) {
                    Modifier.navTransitionSource(
                        com.example.dianzicheng.ui.nav.AppRoute.Metric(navSourcePath),
                        containerColor = hyperPalette.cardVeilColor,
                        sourceKey = "detail_cell_$navSourcePath",
                    )
                } else Modifier
            )
            .clip(RoundedCornerShape(14.dp))
            .background(hyperPalette.cardVeilColor)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            )
            .padding(vertical = 7.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onSurfaceContainer,
            maxLines = 1
        )
        // 历史详情页保留「超重/肥胖/标准」等状态标签，便于直接判读数据。
        // 状态行始终占位：无标签时留空，保证六格高度一致。
        Spacer(Modifier.height(2.dp))
        Text(
            text = status ?: "",
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = bandToneColor(
                com.example.dianzicheng.domain.MetricCatalog.bandToneFor(status ?: "")
            )
        )
    }
}

/** 重新匹配归属成员。 */
@Composable
fun RebindMemberDialog(
    measurement: BodyMeasurement,
    members: List<FamilyMember>,
    unit: WeightUnit = WeightUnit.KG,
    onSelectMember: (FamilyMember) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = hyperPalette
    OverlayDialog(
        show = true,
        title = "重新匹配成员",
        summary = "将 ${WeightFormatter.formatWithUnit(measurement.weightKg, unit)} 归属到所选成员，并按其身高年龄重算体成分",
        onDismissRequest = onDismiss,
        surface = glassDialogSurfaceForApp()
    ) {
        Column {
            if (members.isEmpty()) {
                Text(
                    text = "暂无可匹配的家庭成员",
                    fontSize = 12.5.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            members.forEach { member ->
                val isCurrent = measurement.memberId == member.id
                MemberRow(
                    title = member.name,
                    subtitle = "${if (member.sex == Sex.MALE) "男" else "女"} · ${member.heightCm.toInt()}cm" +
                        if (isCurrent) " · 当前归属" else "",
                    selected = isCurrent,
                    accent = if (member.sex == Sex.MALE) palette.accentBlue else palette.accentPurple
                ) { onSelectMember(member) }
            }
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.surfaceContainerHighest, contentColor = MiuixTheme.colorScheme.onSurfaceContainerHighest)
            ) {
                Text("取消", fontSize = 16.sp)
            }
        }
    }
}
