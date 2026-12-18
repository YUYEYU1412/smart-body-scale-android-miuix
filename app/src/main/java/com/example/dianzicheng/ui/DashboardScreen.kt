package com.example.dianzicheng.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsBluetooth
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import com.example.dianzicheng.data.ble.BleScaleClient
import com.example.dianzicheng.domain.BodyMeasurement
import com.example.dianzicheng.domain.FamilyMember
import com.example.dianzicheng.domain.MetricKey
import com.example.dianzicheng.domain.RefreshSpeed
import com.example.dianzicheng.domain.Sex
import com.example.dianzicheng.domain.WeightFormatter
import com.example.dianzicheng.domain.WeightUnit
import com.example.dianzicheng.ui.components.HyperCard
import com.example.dianzicheng.ui.components.HyperIconButton
import com.example.dianzicheng.ui.components.HyperPageHeader
import com.example.dianzicheng.ui.components.LocalGlassMenuHost
import com.example.dianzicheng.ui.nav.navSourceBounce
import top.yukonga.miuix.kmp.nav.transition.navTransitionSource
import com.example.dianzicheng.ui.theme.cardVeilColor
import com.example.dianzicheng.ui.theme.greenCardVeilColor
import com.example.dianzicheng.ui.theme.whiteCardVeilColor
import com.example.dianzicheng.ui.theme.bluePillVeilColor
import com.example.dianzicheng.ui.components.glassMenuAnchor
import com.example.dianzicheng.ui.components.glassDialogSurfaceForApp
import com.example.dianzicheng.ui.components.HyperPill
import com.example.dianzicheng.ui.components.HyperSectionTitle
import com.example.dianzicheng.ui.components.HyperStatusChip
import com.example.dianzicheng.ui.theme.hyperPalette
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 首页（称重主界面）。
 *
 * 澎湃 OS 4 视觉要点：
 * - 顶部大标题 + 圆形操作按钮；
 * - 中央超大字重数字，外圈随测量状态呼吸发光；
 * - 结果以「指标网格卡片」呈现，达标项用绿色、异常项用橙色胶囊标注；
 * - 底部主操作按钮为高饱和蓝色大圆角胶囊，始终位于安全区内。
 */
@Composable
fun DashboardScreen(
    viewModel: ScaleViewModel,
    modifier: Modifier = Modifier,
    onNavigateToPairing: () -> Unit = {},
    onNavigateToMetric: (String) -> Unit = {},
    onNavigateToBodyType: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.checkBluetoothAndLocationState()
    }

    LaunchedEffect(uiState.isDeviceRemembered, uiState.isBluetoothEnabled) {
        if (uiState.isDeviceRemembered &&
            uiState.connection == BleScaleClient.ConnectionState.IDLE &&
            uiState.isBluetoothEnabled
        ) {
            viewModel.startScanning()
        }
    }

    DashboardContent(
        uiState = uiState,
        onStartScan = { viewModel.startScanning() },
        onDismissAlert = { viewModel.dismissAlert() },
        onSelectMember = { viewModel.selectMember(it) },
    onNavigateToPairing = onNavigateToPairing,
    onNavigateToMetric = onNavigateToMetric,
    onNavigateToBodyType = onNavigateToBodyType,
    onToastConsumed = { viewModel.consumeMeasuredToast() },
        onConfirmSave = { viewModel.confirmPendingSave() },
        onDiscardSave = { viewModel.discardPendingSave() },
        modifier = modifier
    )
}

@Composable
fun DashboardContent(
    uiState: ScaleUiState,
    onStartScan: () -> Unit,
    onDismissAlert: () -> Unit,
    onSelectMember: (FamilyMember?) -> Unit,
    onNavigateToPairing: () -> Unit = {},
    onNavigateToMetric: (String) -> Unit = {},
    onNavigateToBodyType: (String) -> Unit = {},
    onToastConsumed: () -> Unit = {},
    onConfirmSave: () -> Unit = {},
    onDiscardSave: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = hyperPalette
    var showMemberSelectDialog by remember { mutableStateOf(false) }
    // OS4 玻璃选择菜单宿主（面板画在主框架根层，避免与页面采样层自引用）
    val menuHost = LocalGlassMenuHost.current
    var hasAutoPromptedForMeasId by remember { mutableStateOf<String?>(null) }
    var lastStableState by remember { mutableStateOf(false) }

    // 测量结束（锁定后下秤）且未匹配成员时，自动弹出成员匹配弹窗
    LaunchedEffect(uiState.isStable, uiState.currentMeasurement?.id) {
        val currentMeas = uiState.currentMeasurement
        if (lastStableState && !uiState.isStable && currentMeas != null &&
            currentMeas.id != hasAutoPromptedForMeasId
        ) {
            hasAutoPromptedForMeasId = currentMeas.id
            if (uiState.selectedMember == null && currentMeas.memberId == null &&
                uiState.availableMembers.size > 1
            ) {
                showMemberSelectDialog = true
            }
        }
        if (uiState.isStable) {
            lastStableState = true
        } else if (currentMeas == null) {
            lastStableState = false
        }
    }

    // 保存完成提示（一次性消费）
    LaunchedEffect(uiState.measuredToastTrigger) {
        if (uiState.measuredToastTrigger > 0) {
            Toast.makeText(context, "测量完成，已保存", Toast.LENGTH_SHORT).show()
            onToastConsumed()
        }
    }

    val hasResult = uiState.currentMeasurement != null
    // 实测根容器高度（含状态栏区域），供 WeightHero 把数字精确放到屏幕垂直中心
    var rootHeightPx by remember { mutableStateOf(0f) }
    val scrollState = rememberScrollState()
    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { rootHeightPx = it.size.height.toFloat() }
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            // 未测量时整页固定不可滑动；出结果后内容变长才允许滚动查看完整报告
            .then(if (hasResult) Modifier.verticalScroll(scrollState) else Modifier)
            .padding(bottom = if (hasResult) 120.dp else 200.dp)
    ) {
        HyperPageHeader(
            title = "体重秤",
            // 与其他大标题页一致保留副标题，并按连接状态显示对应的动态提醒。
            // 蓝牙关闭时优先提示开启蓝牙：此时既无法扫描也无法连接，「寻找中 / 已就绪」都是误导。
            subtitle = when {
                !uiState.isBluetoothEnabled -> "手机蓝牙已关闭 · 开启后自动连接"
                else -> when (uiState.connection) {
                    BleScaleClient.ConnectionState.IDLE ->
                        if (uiState.isDeviceRemembered) "已就绪 · 赤脚站上秤面开始测量" else "等待绑定体脂秤 · 或点右上角连接"
                    BleScaleClient.ConnectionState.SCANNING -> "正在寻找体脂秤，请稍候…"
                    BleScaleClient.ConnectionState.CONNECTING -> "正在连接体脂秤…"
                    BleScaleClient.ConnectionState.CONNECTED -> "已连接 · 请赤脚站上秤面测量"
                    BleScaleClient.ConnectionState.MEASURING -> "正在测量 · 请保持站立勿移动"
                }
            },
            modifier = Modifier.statusBarsPadding(),
            actions = {
                HyperIconButton(
                    icon = Icons.Rounded.SettingsBluetooth,
                    contentDescription = "设备与配对",
                    // 一镜到底源：配对页从这枚按钮的位置展开；返回到位后按钮轻微回弹。
                    // 背景用不透明实色：Miuix 录制源图时不带父容器，半透明底会在 veil 上二次叠加导致返回闪色。
                    background = hyperPalette.cardVeilColor,
                    modifier = Modifier.then(
                        if (com.example.dianzicheng.ui.nav.LocalInNavDisplay.current) {
                            Modifier.navTransitionSource(
                                com.example.dianzicheng.ui.nav.AppRoute.Pairing,
                                containerColor = hyperPalette.cardVeilColor,
                                sourceKey = "home_pairing_btn",
                            ).navSourceBounce("home_pairing_btn")
                        } else Modifier
                    ),
                    onClick = onNavigateToPairing
                )
            }
        )

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            // 成员 + 连接状态
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 成员胶囊只做展示，不响应点击；换人统一由右边的「切换」负责。
                // 展示型信息不该顺手带操作，否则误触概率高，也和旁边的状态胶囊不一致。
                HyperPill(
                    text = uiState.selectedMember?.let {
                        "${it.name} · ${if (it.sex == Sex.MALE) "男" else "女"} ${it.heightCm.toInt()}cm"
                    } ?: "智能匹配",
                    // 限制最大宽度，避免超长成员名把「切换」按钮顶出屏幕；文字由 HyperPill 内部 Ellipsis 省略
                    modifier = Modifier.widthIn(max = 180.dp),
                    icon = Icons.Rounded.Person,
                    contentColor = MiuixTheme.colorScheme.primary,
                    containerColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.10f)
                )
                HyperPill(
                    text = "切换",
                    modifier = Modifier.glassMenuAnchor(menuHost),
                    contentColor = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    containerColor = hyperPalette.trackBackground,
                    onClick = {
                        // 首项固定「智能匹配」（对应 selectedMember = null），后面依次是各成员
                        val list = uiState.availableMembers
                        val selectedId = uiState.selectedMember?.id
                        menuHost.open(
                            anchorBounds = menuHost.anchorBounds,
                            items = listOf("智能匹配") + list.map { it.name },
                            selectedIndex = if (selectedId == null) 0
                            else list.indexOfFirst { it.id == selectedId } + 1,
                            onSelect = { index ->
                                if (index == 0) onSelectMember(null)
                                else list.getOrNull(index - 1)?.let(onSelectMember)
                                // 选中成员后立即收起菜单，符合「点选即完成」的操作预期
                                menuHost.dismiss()
                            }
                        )
                    }
                )
            }

            Spacer(Modifier.height(10.dp))

            ConnectionStatusRow(uiState)

            Spacer(Modifier.height(6.dp))

            WeightHero(
                // 测量已完成（stage=2）时直接显示已保存的精确终值，不再跟随实时帧，
                // 否则秤上 44.35 会被抽帧显示成 44.30，要等状态翻转才刷新。
                weight = uiState.currentMeasurement?.weightKg?.takeIf { uiState.measurementStage == 2 }
                    ?: (if (uiState.liveWeightKg > 0.0) uiState.liveWeightKg
                    else uiState.currentMeasurement?.weightKg ?: 0.0),
                isStable = uiState.isStable,
                isMeasuring = uiState.connection == BleScaleClient.ConnectionState.MEASURING ||
                    (uiState.connection == BleScaleClient.ConnectionState.CONNECTED && uiState.liveWeightKg > 0.0),
                isCompact = uiState.currentMeasurement != null,
                impedanceOhm = uiState.impedanceOhm,
                measurementStage = uiState.measurementStage,
                // 体脂测量是否失败：未测出阻抗（赤脚未踩/接触不良时被跳过）。
                // 弹窗阶段 currentMeasurement 尚未写入，用 pendingBodyFatFailed；
                // 保存后用已保存记录的阻抗判断，避免实时阻抗在会话重置后被清零导致误判。
                bodyFatFailed = if (uiState.showSaveConfirmAlert) {
                    uiState.pendingBodyFatFailed
                } else {
                    uiState.currentMeasurement?.let { it.impedanceOhm <= 0.0 } ?: false
                },
                unit = uiState.weightUnit,
                refreshSpeed = uiState.refreshSpeed,
                rootHeightPx = rootHeightPx
            )

            AnimatedVisibility(
                visible = uiState.currentMeasurement != null,
                // 与 WeightHero 的收拢动画同一条曲线/时长：数字上移的同时结果卡片向下展开，
                // 两个动作合成一次「向上移动 + 展开」的连续位移，不会各动各的。
                enter = fadeIn(animationSpec = tween(420, easing = FastOutSlowInEasing)) +
                    expandVertically(animationSpec = tween(420, easing = FastOutSlowInEasing)),
                exit = fadeOut(animationSpec = tween(240)) + shrinkVertically(animationSpec = tween(240))
            ) {
                uiState.currentMeasurement?.let { measurement ->
                    Column {
                        Spacer(Modifier.height(6.dp))
                        val member = uiState.availableMembers.firstOrNull { it.id == measurement.memberId }
                        val age = measurement.ageUsed.takeIf { it > 0 } ?: 30
                        val heightCm = measurement.heightCmUsed.takeIf { it > 0 }
                            ?: member?.heightCm ?: 170.0
                        val sex = member?.sex ?: Sex.MALE
                        val weightKg = measurement.weightKg
                        val metricValues = com.example.dianzicheng.domain.MetricKey.entries
                            .associateWith { k ->
                                com.example.dianzicheng.domain.MetricCatalog.valueOf(k, measurement) ?: 0.0
                            }
                        fun metricPath(key: MetricKey): String =
                            buildMetricGuideRoute(key, metricValues, sex, age, weightKg, heightCm)
                        MeasurementResultCard(
                            measurement = measurement,
                            availableMembers = uiState.availableMembers,
                            unit = uiState.weightUnit,
                            onBodyTypeClick = {
                                if (measurement.bodyFatPct > 0.0 && measurement.muscleKg > 0.0) {
                                    onNavigateToBodyType(
                                        buildBodyTypeRoute(
                                            measurement.bodyFatPct, measurement.muscleKg,
                                            measurement.weightKg, sex, age
                                        )
                                    )
                                }
                            },
                            metricRoute = { key -> metricPath(key) },
                            onMetricClick = { key -> onNavigateToMetric(metricPath(key)) }
                        )
                    }
                }
            }

            if (hasResult) {
                Spacer(Modifier.height(16.dp))
                ActionArea(
                    uiState = uiState,
                    onStartScan = onStartScan,
                    onNavigateToPairing = onNavigateToPairing
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    // 空闲态：操作区悬浮贴底（与底部玻璃导航栏形成层次），避免中央大片留白
    if (!hasResult) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                // 固定 bottom padding，不读取 navigationBars insets：
                // 底栏同样固定贴底（12dp），系统「手势提示条」开关不再影响两者，
                // 卡片与底栏的间距恒定。92dp = 底栏 12dp + 胶囊约 64dp + 16dp 呼吸间距。
                .padding(start = 16.dp, end = 16.dp, bottom = 92.dp)
        ) {
            ActionArea(
                uiState = uiState,
                onStartScan = onStartScan,
                onNavigateToPairing = onNavigateToPairing
            )
        }
    }

    }

    // ── 弹窗 ──────────────────────────────────────────────────────────────
    OverlayDialog(
        show = uiState.showNewMemberAlert,
        title = "发现新成员",
        summary = "本次体重与已有成员参考值差距较大，可稍后在「我的」添加成员以获得更准确的体成分计算",
        onDismissRequest = onDismissAlert,
        surface = glassDialogSurfaceForApp()
    ) {
        Button(
            onClick = onDismissAlert,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColorsPrimary()
        ) {
            Text("知道了", fontSize = 16.sp)
        }
    }

    OverlayDialog(
        show = uiState.showSaveConfirmAlert,
        title = "确认保存测量",
        summary = "本次体重与上次相差 ${WeightFormatter.format(uiState.saveConfirmDiffKg, uiState.weightUnit, 1)} ${uiState.weightUnit.label}，请确认是否本人测量",
        onDismissRequest = { onDiscardSave() },
        surface = glassDialogSurfaceForApp()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onDiscardSave,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.surfaceContainerHighest, contentColor = MiuixTheme.colorScheme.onSurfaceContainerHighest)
            ) {
                Text("丢弃", fontSize = 16.sp)
            }
            Button(
                onClick = onConfirmSave,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColorsPrimary()
            ) {
                Text("保存", fontSize = 16.sp)
            }
        }
    }

    if (showMemberSelectDialog) {
        SelectMemberDialog(
            members = uiState.availableMembers,
            currentMemberId = uiState.selectedMember?.id,
            onDismiss = { showMemberSelectDialog = false },
            onSelect = { member ->
                onSelectMember(member)
                showMemberSelectDialog = false
            }
        )
    }

    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
        }
    }
}

/** 连接状态行：彩色圆点 + 设备名。 */
@Composable
private fun ConnectionStatusRow(uiState: ScaleUiState) {
    val palette = hyperPalette
    if (!uiState.isBluetoothEnabled) {
        HyperStatusChip(
            label = "手机蓝牙已关闭",
            dotColor = palette.accentRed,
            contentColor = palette.accentRed
        )
        return
    }
    if (!uiState.isDeviceRemembered) {
        HyperStatusChip(
            label = "未绑定设备 · 自动连接已暂停",
            dotColor = palette.accentOrange
        )
        return
    }
    val (color, label) = when (uiState.connection) {
        BleScaleClient.ConnectionState.IDLE ->
            MiuixTheme.colorScheme.onSurfaceContainerVariant to (uiState.pairedDeviceName?.let { "就绪 · $it" } ?: "未连接")
        BleScaleClient.ConnectionState.SCANNING ->
            MiuixTheme.colorScheme.primary to (uiState.pairedDeviceName?.let { "寻找中 · $it" } ?: "搜索中")
        BleScaleClient.ConnectionState.CONNECTING ->
            palette.accentOrange to (uiState.pairedDeviceName?.let { "连接中 · $it" } ?: "连接中")
        BleScaleClient.ConnectionState.CONNECTED ->
            palette.accentGreen to (uiState.pairedDeviceName?.let { "已连接 · $it" } ?: "已连接")
        BleScaleClient.ConnectionState.MEASURING ->
            palette.accentBlue to (uiState.pairedDeviceName?.let { "测量中 · $it" } ?: "测量中")
    }
    HyperStatusChip(label = label, dotColor = color, contentColor = color)
}

/**
 * 体重显示节流：不量化显示值（量化会产生 14.35→14.40 这种和秤对不上的假值），
 * 而是「变化超过门槛才刷新、刷新就显示秤上真实值」。
 * DISPLAY_MIN_CHANGE：「正常」模式实时动态阶段（未锁定）的门槛，一格一跳、不花眼。
 * FINAL_CHANGE：锁定/完成阶段的门槛，很小，紧跟秤的微调以保证和秤屏幕一致。
 * 「快速」模式不走节流，直接每帧跟随实时体重 + tween 补间（最初的刷新方式）。
 */
private const val DISPLAY_MIN_CHANGE = 0.01f
private const val FINAL_CHANGE = 0.02f

/**
 * 晕染流光光晕：多层柔光径向渐变以不同相位缓慢漂移、相互叠加，形成类似极光的晕染感。
 * 不使用硬边高光弧，避免看起来像一圈细线。独立 Composable 让逐帧动画只重绘光晕本身。
 */
@Composable
private fun FlowingAura(
    diameter: Dp,
    baseAlpha: Float,
    scale: Float,
    active: Boolean
) {
    val flow = rememberInfiniteTransition(label = "auraFlow")
    val phase by flow.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (active) 6200 else 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auraFlowPhase"
    )
    val primary = MiuixTheme.colorScheme.primary
    val cyan = hyperPalette.accentCyan
    val blue = hyperPalette.accentBlue

    Canvas(modifier = Modifier.size(diameter)) {
        val canvas = this.size
        val w = canvas.width
        val h = canvas.height
        val base = maxOf(w, h) / 2f * scale
        val a = phase * 2f * PI.toFloat()

        fun softBlob(cx: Float, cy: Float, radius: Float, color: Color, alpha: Float) {
            drawCircle(
                center = Offset(cx, cy),
                radius = radius,
                brush = Brush.radialGradient(
                    colors = listOf(
                        color.copy(alpha = alpha),
                        color.copy(alpha = alpha * 0.45f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = radius
                )
            )
        }

        // 中央底色：始终以数字中心为圆心，保证「圆圈」与数字同心
        // 中心再单独压淡一档，避免数字背后光斑过实、喧宾夺主
        softBlob(w / 2f, h / 2f, base, primary, baseAlpha * 0.70f)
        // 三团不同颜色/相位的柔光缓慢游走，叠加出晕染流动感
        softBlob(
            w * (0.44f + 0.10f * cos(a)),
            h * (0.44f + 0.09f * sin(a)),
            base * 0.78f, cyan, baseAlpha * 0.60f
        )
        softBlob(
            w * (0.57f + 0.09f * cos(a + 2.1f)),
            h * (0.56f + 0.10f * sin(a + 1.4f)),
            base * 0.70f, blue, baseAlpha * 0.50f
        )
        softBlob(
            w * (0.50f + 0.08f * cos(a + 4.0f)),
            h * (0.48f + 0.08f * sin(a + 3.1f)),
            base * 0.62f, primary, baseAlpha * 0.38f
        )
    }
}

/**
 * 中央体重显示：呼吸光晕 + 超大数字 + 三段式测量进度条。
 */
@Composable
private fun WeightHero(
    weight: Double,
    isStable: Boolean,
    isMeasuring: Boolean,
    isCompact: Boolean,
    impedanceOhm: Double = 0.0,
    measurementStage: Int = 0,
    bodyFatFailed: Boolean = false,
    unit: WeightUnit = WeightUnit.KG,
    refreshSpeed: RefreshSpeed = RefreshSpeed.NORMAL,
    rootHeightPx: Float = 0f
) {
    val palette = hyperPalette
    val transition = rememberInfiniteTransition(label = "weightAura")
    val pulse by transition.animateFloat(
        initialValue = 0.86f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val auraScale = if (isMeasuring) pulse else 1f

    val targetValue = WeightFormatter.convert(weight, unit).toFloat()
    val sampledValue = remember { mutableStateOf(targetValue) }
    val lastEmitted = remember { mutableStateOf(targetValue) }

    // 显示的是「秤上真实值」，绝不量化成 14.40 这种和秤对不上的假数字。
    // 两套门槛：
    //  - 实时动态阶段（人还在秤上、体重未锁定）：用大门槛 DISPLAY_MIN_CHANGE，
    //    变化不够就不刷，抽掉爬升/抖动帧，数字跳得慢。
    //  - 锁定/完成阶段（秤已给出最终值）：用小门槛 FINAL_CHANGE，紧跟秤的每一次
    //    微调（87.45→87.35 这种），保证 App 显示和秤屏幕一致；此时秤本身已稳定、
    //    不会有大量帧，所以不会花眼。
    // 注意：不能用 snapshotFlow 读函数参数（非快照状态），否则会一直停在初始值。
    LaunchedEffect(targetValue, isMeasuring, isStable, measurementStage) {
        val finalized = isStable || measurementStage == 2 || !isMeasuring
        val threshold = if (finalized) FINAL_CHANGE else DISPLAY_MIN_CHANGE
        val shouldRefresh = Math.abs(targetValue - lastEmitted.value) >= threshold
        if (shouldRefresh && targetValue != lastEmitted.value) {
            lastEmitted.value = targetValue
            sampledValue.value = targetValue
        }
    }

    // 按「刷新速度」选择显示方式：
    //  - 快速（FAST）：直接跟随实时体重 + tween 补间，数字连续滚动（最初的刷新方式）。
    //  - 正常（NORMAL）：只显示节流后的离散值 + snap 无补间，数字一格一格跳、不花眼。
    //    补间动画会把一次跳变插值成一串中间小数（87.00→87.05→87.11→…），
    //    两位小数显示时就是快速滚动的数字，所以正常模式必须用 snap 关掉补间。
    val displayTarget = if (refreshSpeed == RefreshSpeed.FAST) targetValue else sampledValue.value
    val display by animateFloatAsState(
        targetValue = displayTarget,
        animationSpec = if (refreshSpeed == RefreshSpeed.FAST) tween(320) else snap(),
        label = "weightValue"
    )

    // 数字与光晕共用的中心锚点：数字行是唯一的居中主体，
    // 光晕/细环同样叠加 contentShiftY 偏移，三者共享同一条水平中线，
    // 保证「背景圆圈圆心 == 数字垂直中心」。
    // 出结果（isCompact）时整块向上移动并收缩：配合结果卡片的 expandVertically，
    // 形成「丝滑向上展开」的观感；空闲/测量中则保持下移的大卡片。
    // 所有尺寸/位移共用同一条缓动曲线，避免数字变大、圆圈变小各自跳一下。
    val motionDp = tween<Dp>(420, easing = FastOutSlowInEasing)
    val motionFloat = tween<Float>(420, easing = FastOutSlowInEasing)

    // 展开态高度不再写死 300dp：按屏幕高度算出「标题/胶囊行」到「底部悬浮操作区」
    // 之间的整段可用高度，让数字中心落在这一段的视觉中线上（旧值会让数字停在屏幕
    // 约 39% 处、下方大片留白）。顶部（状态栏+标题+胶囊）≈160dp，底部悬浮卡片区 ≈190dp。
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val expandedHeroHeight = (screenHeight - 350.dp).coerceIn(280.dp, 560.dp)
    val heroHeight by animateDpAsState(
        targetValue = if (isCompact) 176.dp else expandedHeroHeight,
        animationSpec = motionDp,
        label = "heroHeight"
    )
    // 待测量态：数字精确落在屏幕垂直中心。测量 hero 顶部与根容器高度，
    // 用「屏幕中线 - hero 中线」反推位移；hero 顶部不受位移影响，不会形成反馈环。
    // 出结果态：回到顶部收拢位置，让结果卡片展开，形成向上移动的连续动画。
    var heroTopPx by remember { mutableStateOf(0f) }
    val density = LocalDensity.current
    val idleCenterShift = if (rootHeightPx > 0f && heroTopPx > 0f) {
        val heroCenterPx = heroTopPx + with(density) { expandedHeroHeight.toPx() } / 2f
        with(density) { (rootHeightPx / 2f - heroCenterPx).toDp() }
    } else {
        0.dp
    }
    val contentShiftY by animateDpAsState(
        targetValue = if (isCompact) (-14).dp else idleCenterShift,
        animationSpec = motionDp,
        label = "heroShiftY"
    )
    // 光晕、细环与数字放进同一个居中容器，三者共享容器中心，
    // 不再各自计算偏移，从结构上避免累积误差导致圆心偏高。
    // 字号/光晕/细环一起做尺寸过渡，出结果时是「整体收拢上移」，不是尺寸硬跳
    val fontSize by animateFloatAsState(
        targetValue = if (isCompact) 64f else 82f,
        animationSpec = motionFloat,
        label = "heroFontSize"
    )
    val unitFontSize by animateFloatAsState(
        targetValue = if (isCompact) 20f else 24f,
        animationSpec = motionFloat,
        label = "heroUnitFontSize"
    )
    val auraSize by animateDpAsState(
        targetValue = if (isCompact) 190.dp else 238.dp,
        animationSpec = motionDp,
        label = "auraSize"
    )
    val ringSize by animateDpAsState(
        targetValue = if (isCompact) 172.dp else 214.dp,
        animationSpec = motionDp,
        label = "ringSize"
    )
    // 阶段文字 + 进度条相对数字行中线的下移量
    val footerOffset = if (isCompact) 54.dp else 70.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(heroHeight)
            .onGloballyPositioned { heroTopPx = it.positionInRoot().y },
        contentAlignment = Alignment.Center
    ) {
        // 光晕、细环、数字共用同一个居中容器：容器中心就是圆心，也就是数字中心。
        // 三者一起随 contentShiftY 移动，出结果时整体上移，不再各自算偏移。
        Box(
            modifier = Modifier.offset(y = contentShiftY),
            contentAlignment = Alignment.Center
        ) {
            FlowingAura(
                diameter = auraSize,
                baseAlpha = if (isMeasuring || isStable) 0.16f else 0.11f,
                scale = auraScale,
                active = isMeasuring || isStable
            )
            Box(
                modifier = Modifier
                    .size(ringSize)
                    .clip(CircleShape)
                    .background(Color.Transparent)
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = String.format("%.2f", display.toDouble()),
                    fontSize = fontSize.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (weight > 0) MiuixTheme.colorScheme.onBackground
                    else MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.45f)
                )
                Text(
                    text = unit.label,
                    fontSize = unitFontSize.sp,
                    fontWeight = FontWeight.Medium,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    modifier = Modifier.padding(bottom = (unitFontSize * 0.6f).dp, start = 6.dp)
                )
            }
        }

        // 阶段文字 + 进度条：挂在数字行下方，不参与居中计算
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.offset(y = contentShiftY + footerOffset)
        ) {
            // 三段式测量阶段：0=体重测量中，1=体脂测量中，2=测量完成。
            // 直接使用 ViewModel 状态机的 measurementStage，避免用 currentMeasurement/impedance
            // 残留推断导致「一碰秤就完成」或「先保存体重就提前完成」。
            val stage = measurementStage.coerceIn(0, 2)
            Text(
                text = when (stage) {
                    2 -> "测量完成"
                    1 -> "身体成分测量中"
                    else -> if (isMeasuring) "体重测量中" else "请赤脚站上秤面"
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (stage == 2) palette.accentGreen else MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
            Spacer(Modifier.height(10.dp))
            MeasurementProgressBar(stage = stage, bodyFatFailed = bodyFatFailed)
        }
    }
}

/**
 * 三段式测量进度条（体重测量 → 体脂测量 → 测量完成），全程跟随测量状态。
 * Miuix 风格：整体居中、宽度收敛，节点小巧圆润，颜色遵循主题语义色。
 *
 * @param stage 当前阶段：0=体重测量，1=体脂测量，2=测量完成。
 * @param bodyFatFailed 测量已完成但本次未测出阻抗（体脂测量失败）：中间「体脂测量」节点置灰。
 */
@Composable
private fun MeasurementProgressBar(stage: Int, bodyFatFailed: Boolean = false) {
    val palette = hyperPalette
    val primary = MiuixTheme.colorScheme.primary
    val onSurface = MiuixTheme.colorScheme.onSurfaceContainerVariant
    val labels = listOf("体重测量", "体脂测量", "测量完成")

    // 进行中节点的呼吸动画
    val transition = rememberInfiniteTransition(label = "stagePulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "stagePulseAlpha"
    )

    // 整体居中 + 限制最大宽度，避免在宽屏上被拉伸得过宽
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 节点 + 连接线行（宽度收敛到 200dp）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            labels.forEachIndexed { index, _ ->
                // 体脂测量失败：测量已完成（stage=2）但本次未测出阻抗，
                // 只把中间的「体脂测量」节点置灰，体重与测量完成两点保持正常。
                val bodyFatNodeFailed = bodyFatFailed && stage >= 2 && index == 1
                val isDone = index < stage || stage >= labels.size - 1
                val isActive = index == stage && stage < labels.size - 1
                // 节点圆点（Miuix 风格：小圆点，进行中略大且带光晕）
                Box(
                    modifier = Modifier
                        .size(if (isActive) 9.dp else 7.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                bodyFatNodeFailed -> onSurface.copy(alpha = 0.25f) // 失败：灰色
                                isActive -> primary.copy(alpha = pulseAlpha)
                                isDone -> primary
                                else -> onSurface.copy(alpha = 0.25f)
                            }
                        )
                )
                // 连接线
                if (index < labels.size - 1) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.5.dp)
                            .padding(horizontal = 6.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(
                                when {
                                    // 体脂失败时，体脂节点两侧的连接线也置灰
                                    bodyFatFailed && stage >= 2 && index in 0..1 -> onSurface.copy(alpha = 0.20f)
                                    index < stage -> primary.copy(alpha = 0.85f)
                                    else -> onSurface.copy(alpha = 0.20f)
                                }
                            )
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        // 标签行（与节点行同宽）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 40.dp)
        ) {
            labels.forEachIndexed { index, label ->
                val isActive = index == stage && stage < labels.size - 1
                val isDone = index <= stage
                val bodyFatNodeFailed = bodyFatFailed && stage >= 2 && index == 1
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = if (isActive) FontWeight.Medium else FontWeight.Normal,
                    color = when {
                        bodyFatNodeFailed -> onSurface.copy(alpha = 0.45f) // 失败标签置灰
                        isActive -> primary
                        isDone -> onSurface
                        else -> onSurface.copy(alpha = 0.45f)
                    },
                    modifier = Modifier.weight(1f),
                    textAlign = if (index == 0) TextAlign.Start
                    else if (index == labels.size - 1) TextAlign.End
                    else TextAlign.Center
                )
            }
        }
    }
}

/** 结果指标卡。 */
@Composable
fun MeasurementResultCard(
    measurement: BodyMeasurement,
    availableMembers: List<FamilyMember>,
    unit: WeightUnit = WeightUnit.KG,
    onMetricClick: (MetricKey) -> Unit = {},
    metricRoute: (MetricKey) -> String = { "" },
    onBodyTypeClick: () -> Unit = {}
) {
    val palette = hyperPalette
    val hasBia = measurement.impedanceOhm > 0.0 && measurement.bodyFatPct > 0.0

    // 与详情页共用 MetricCatalog 的参考区间：六格都按本条记录的性别/年龄/身高/体重评估所在区间，
    // 避免首页只给 BMI/体脂/水分评级、下面三格空白。
    val member = availableMembers.firstOrNull { it.id == measurement.memberId }
    val age = measurement.ageUsed.takeIf { it > 0 } ?: 30
    val heightCm = measurement.heightCmUsed.takeIf { it > 0 }
        ?: member?.heightCm ?: 170.0
    val sex = member?.sex ?: Sex.MALE
    val values = com.example.dianzicheng.domain.MetricKey.entries
        .associateWith { k -> com.example.dianzicheng.domain.MetricCatalog.valueOf(k, measurement) ?: 0.0 }
    fun statusFor(key: com.example.dianzicheng.domain.MetricKey): String? {
        val v = values[key] ?: return null
        if (v <= 0.0) return null
        return com.example.dianzicheng.domain.MetricCatalog.evaluate(
            key = key, value = v, sex = sex, age = age,
            weightKg = measurement.weightKg, heightCm = heightCm
        ).band.label
    }

    HyperCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "本次体成分分析",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onSurfaceContainer
                    )
                    Text(
                        text = if (hasBia) "已获取生物电阻抗，指标为实测值" else "未测出阻抗，体成分已智能估算",
                        fontSize = 11.5.sp,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                    )
                }
                HyperPill(
                    text = if (hasBia) "BIA 实测" else "智能估算",
                    contentColor = if (hasBia) palette.accentGreen else palette.accentOrange,
                    containerColor = (if (hasBia) palette.accentGreen else palette.accentOrange).copy(alpha = 0.12f),
                    fontSize = 11f
                )
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCell(
                    label = "BMI",
                    value = if (measurement.bmi > 0.0) String.format("%.1f", measurement.bmi) else "--",
                    status = statusFor(com.example.dianzicheng.domain.MetricKey.BMI),
                    modifier = Modifier.weight(1f),
                    navSourcePath = metricRoute(MetricKey.BMI).takeIf { it.isNotEmpty() },
                    onClick = { onMetricClick(MetricKey.BMI) }
                )
                MetricCell(
                    label = "体脂率",
                    value = if (hasBia) String.format("%.1f%%", measurement.bodyFatPct) else "--",
                    status = statusFor(com.example.dianzicheng.domain.MetricKey.BODY_FAT),
                    modifier = Modifier.weight(1f),
                    navSourcePath = metricRoute(MetricKey.BODY_FAT).takeIf { it.isNotEmpty() },
                    onClick = { onMetricClick(MetricKey.BODY_FAT) }
                )
                MetricCell(
                    label = "水分",
                    value = if (hasBia) String.format("%.1f%%", measurement.waterPct) else "--",
                    status = statusFor(com.example.dianzicheng.domain.MetricKey.WATER),
                    modifier = Modifier.weight(1f),
                    navSourcePath = metricRoute(MetricKey.WATER).takeIf { it.isNotEmpty() },
                    onClick = { onMetricClick(MetricKey.WATER) }
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCell(
                    "肌肉量", if (hasBia) "${WeightFormatter.format(measurement.muscleKg, unit, 1)}${unit.label}" else "--",
                    status = statusFor(com.example.dianzicheng.domain.MetricKey.MUSCLE),
                    modifier = Modifier.weight(1f),
                    navSourcePath = metricRoute(MetricKey.MUSCLE).takeIf { it.isNotEmpty() },
                    onClick = { onMetricClick(MetricKey.MUSCLE) }
                )
                MetricCell(
                    "蛋白质", if (hasBia) String.format("%.1f%%", measurement.proteinPct) else "--",
                    status = statusFor(com.example.dianzicheng.domain.MetricKey.PROTEIN),
                    modifier = Modifier.weight(1f),
                    navSourcePath = metricRoute(MetricKey.PROTEIN).takeIf { it.isNotEmpty() },
                    onClick = { onMetricClick(MetricKey.PROTEIN) }
                )
                MetricCell(
                    "骨量", if (hasBia) "${WeightFormatter.format(measurement.boneMassKg, unit, 1)}${unit.label}" else "--",
                    status = statusFor(com.example.dianzicheng.domain.MetricKey.BONE),
                    modifier = Modifier.weight(1f),
                    navSourcePath = metricRoute(MetricKey.BONE).takeIf { it.isNotEmpty() },
                    onClick = { onMetricClick(MetricKey.BONE) }
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(hyperPalette.trackBackground)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "生物电阻抗",
                    fontSize = 12.5.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (measurement.impedanceOhm > 0.0) "${measurement.impedanceOhm.toInt()} Ω"
                    else "未测出（请赤脚称重）",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (measurement.impedanceOhm > 0.0) MiuixTheme.colorScheme.onSurfaceContainer
                    else palette.accentOrange
                )
            }

            // 体型标志：点击进入体型详情页查看解释（体脂率 × 肌肉量九宫格）
            val bodyEval = if (hasBia) com.example.dianzicheng.ui.evaluateBodyType(
                measurement.bodyFatPct, measurement.muscleKg, measurement.weightKg, sex, age
            ) else null
            if (bodyEval != null) {
                Spacer(Modifier.height(12.dp))
                // 一镜到底源：体型卡从自身位置展开为体型详情页
                val bodyTypePath = com.example.dianzicheng.ui.buildBodyTypeRoute(
                    measurement.bodyFatPct, measurement.muscleKg, measurement.weightKg, sex, age
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (com.example.dianzicheng.ui.nav.LocalInNavDisplay.current) {
                                Modifier.navTransitionSource(
                                    com.example.dianzicheng.ui.nav.AppRoute.BodyType(bodyTypePath),
                                    containerColor = hyperPalette.greenCardVeilColor,
                                    sourceKey = "home_body_type",
                                )
                            } else Modifier
                        )
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.greenCardVeilColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onBodyTypeClick
                        )
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Person,
                        contentDescription = null,
                        tint = palette.accentGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("体型 · ${bodyEval.type.title}", fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold, color = MiuixTheme.colorScheme.onSurfaceContainer)
                        Text("${bodyEval.type.fat.label} · ${bodyEval.type.muscle.label}",
                            fontSize = 10.5.sp, color = MiuixTheme.colorScheme.onSurfaceContainerVariant)
                    }
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

        }
    }
}

@Composable
private fun MetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    status: String? = null,
    navSourcePath: String? = null,
    onClick: () -> Unit = {}
) {
    val tone = com.example.dianzicheng.domain.MetricCatalog.bandToneFor(status ?: "")
    val accent = bandToneColor(tone)
    val palette = hyperPalette
    // 指标格：圆角浅底框 + 大字 + 语义色小圆点表达状态（保留小红点设计，加回框框）。
    Column(
        modifier = modifier
            .height(76.dp)
            .then(
                if (navSourcePath != null && com.example.dianzicheng.ui.nav.LocalInNavDisplay.current) {
                    Modifier.navTransitionSource(
                        com.example.dianzicheng.ui.nav.AppRoute.Metric(navSourcePath),
                        containerColor = hyperPalette.cardVeilColor,
                        sourceKey = "home_metric_$navSourcePath",
                    )
                } else Modifier
            )
            .clip(RoundedCornerShape(14.dp))
            .background(hyperPalette.cardVeilColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Normal,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurfaceContainer,
                maxLines = 1
            )
            // 状态用一个极小的语义色圆点（取代原文字标签），不抢数字视觉
            if (!status.isNullOrEmpty()) {
                Spacer(Modifier.width(5.dp))
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
            }
        }
    }
}

/** 底部操作区。 */
@Composable
private fun ActionArea(
    uiState: ScaleUiState,
    onStartScan: () -> Unit,
    onNavigateToPairing: () -> Unit
) {
    val context = LocalContext.current
    val palette = hyperPalette

    when {
        !uiState.isDeviceRemembered -> {
            HyperCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    // 未绑定卡片压在数字区上方，这里用紧凑排版留出「请赤脚站上秤面」的空间
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(hyperPalette.trackBackground),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bluetooth,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "还未绑定体脂秤",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurfaceContainer
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "绑定后，App 仅连接这台秤，避免误连附近设备",
                        fontSize = 12.5.sp,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onNavigateToPairing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp),
                        colors = ButtonDefaults.buttonColorsPrimary()
                    ) {
                        Icon(Icons.Rounded.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("搜索并绑定设备", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        !uiState.isBluetoothEnabled -> {
            HyperCard(
                modifier = Modifier.fillMaxWidth(),
                color = palette.accentRed.copy(alpha = 0.07f),
                borderColor = palette.accentRed.copy(alpha = 0.25f)
            ) {
                Column {
                    Text(
                        text = "手机蓝牙已关闭",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accentRed
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "需要开启蓝牙才能连接体脂秤并接收体重数据。",
                        fontSize = 12.5.sp,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            try {
                                context.startActivity(
                                    android.content.Intent(android.bluetooth.BluetoothAdapter.ACTION_REQUEST_ENABLE)
                                )
                            } catch (_: Exception) {
                                context.startActivity(
                                    android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(color = palette.accentRed, contentColor = Color.White)
                    ) {
                        Text("开启手机蓝牙", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        uiState.connection == BleScaleClient.ConnectionState.IDLE -> {
            // 不再需要「开始称重」：进首页就已经在待机扫描，这里只剩两种情况——
            // 没绑定过设备（给绑定入口），或自动扫描正在起步（几百毫秒内会切到 SCANNING）。
            if (uiState.pairedDeviceMac.isNullOrEmpty()) {
                Column {
                    Button(
                        onClick = onNavigateToPairing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        cornerRadius = 20.dp
                    ) {
                        Text("绑定体脂秤", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "绑定一次之后，站上秤面就会自动连接并称重",
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                HyperCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ScanningDots(color = MiuixTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "正在准备连接",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MiuixTheme.colorScheme.onSurfaceContainer
                            )
                            Text(
                                text = "站上秤面即可，无需任何操作",
                                fontSize = 12.sp,
                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                            )
                        }
                    }
                }
            }
        }

        uiState.connection == BleScaleClient.ConnectionState.SCANNING -> {
            HyperCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ScanningDots(color = MiuixTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "正在寻找已绑定的设备",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurfaceContainer
                        )
                        Text(
                            text = uiState.pairedDeviceName ?: uiState.pairedDeviceMac ?: "体脂秤",
                            fontSize = 12.sp,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                    }
                    Button(
                        onClick = onStartScan,
                        colors = ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.surfaceContainerHighest, contentColor = MiuixTheme.colorScheme.onSurfaceContainerHighest)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("重试", fontSize = 13.sp)
                    }
                }
            }
        }

        // 连接中：显示进行中状态，不能出现绿色对勾/「已连接」——GATT 可能失败，
        // 此时报成功会与顶部状态胶囊矛盾（图2的问题）。与顶部副标题、状态胶囊保持同一套状态源。
        uiState.connection == BleScaleClient.ConnectionState.CONNECTING -> {
            HyperCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ScanningDots(color = palette.accentOrange)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "正在连接体脂秤",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurfaceContainer
                        )
                        Text(
                            text = "正在与秤建立连接，请稍候",
                            fontSize = 12.sp,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                    }
                }
            }
        }

        // 走到这里只剩 CONNECTED / MEASURING：GATT 已真正连上，才显示成功对勾。
        else -> {
            HyperCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(palette.accentGreen.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = palette.accentGreen,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (uiState.connection == BleScaleClient.ConnectionState.MEASURING) "正在测量" else "已连接，等待称重",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurfaceContainer
                        )
                        Text(
                            text = "站上秤面并保持静止，测量完成后自动保存",
                            fontSize = 12.sp,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                    }
                }
            }
        }
    }
}

/** 三点等待动画。 */
@Composable
private fun ScanningDots(color: Color) {
    val transition = rememberInfiniteTransition(label = "dots")
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(3) { index ->
            val alpha by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(600, delayMillis = index * 160),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dot$index"
            )
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = alpha))
            )
        }
    }
}

/** 成员选择弹窗。 */
@Composable
fun SelectMemberDialog(
    members: List<FamilyMember>,
    currentMemberId: String?,
    onDismiss: () -> Unit,
    onSelect: (FamilyMember?) -> Unit
) {
    val palette = hyperPalette
    OverlayDialog(
        show = true,
        title = "选择绑定成员",
        summary = "选择后用其身高、年龄与性别重算体脂率等指标",
        onDismissRequest = onDismiss,
        surface = glassDialogSurfaceForApp()
    ) {
        Column {
            MemberOption(
                title = "智能匹配",
                subtitle = "按体重自动匹配家庭成员",
                selected = currentMemberId == null,
                icon = Icons.Rounded.AutoAwesome,
                accent = MiuixTheme.colorScheme.primary,
                onClick = { onSelect(null) }
            )
            members.forEach { member ->
                MemberOption(
                    title = member.name,
                    subtitle = "${if (member.sex == Sex.MALE) "男" else "女"} · ${member.heightCm.toInt()}cm",
                    selected = member.id == currentMemberId,
                    icon = Icons.Rounded.Person,
                    accent = if (member.sex == Sex.MALE) palette.accentBlue else palette.accentPurple,
                    onClick = { onSelect(member) }
                )
            }
            if (members.isEmpty()) {
                Text(
                    text = "暂无成员，可在「我的」页面添加家庭成员",
                    fontSize = 12.sp,
                    color = palette.accentOrange,
                    modifier = Modifier.padding(vertical = 10.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.surfaceContainerHighest, contentColor = MiuixTheme.colorScheme.onSurfaceContainerHighest)
            ) {
                Text("关闭", fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun MemberOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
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
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
