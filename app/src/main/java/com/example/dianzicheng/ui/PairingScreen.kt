package com.example.dianzicheng.ui

import android.Manifest
import com.example.dianzicheng.ui.components.HyperPageHeroHeader
import com.example.dianzicheng.ui.components.HyperSectionLabel
import com.example.dianzicheng.ui.components.HyperStatusBanner
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.EaseOutQuad
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.dianzicheng.data.ble.BleScaleClient
import com.example.dianzicheng.domain.ScaleModel
import com.example.dianzicheng.ui.components.HyperBackground
import com.example.dianzicheng.ui.components.HyperCard
import com.example.dianzicheng.ui.components.SubPageBackButton
import com.example.dianzicheng.ui.nav.HeroKeys
import com.example.dianzicheng.ui.nav.hero
import com.example.dianzicheng.ui.components.HyperPill
import com.example.dianzicheng.ui.theme.hyperPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 设备绑定页。
 *
 * 保留原实现的全部交互：
 * - 进入即扫描（具备权限时）；
 * - 优先展示体脂秤，正在称重的秤置顶高亮；
 * - 其它蓝牙设备折叠展示；
 * - 绑定后 400ms 平滑返回；
 * - 蓝牙 / 定位关闭的引导卡片。
 */
@Composable
fun PairingScreen(
    viewModel: ScaleViewModel,
    onPairingComplete: () -> Unit,
    onNavigateBack: (() -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val palette = hyperPalette
    val coroutineScope = rememberCoroutineScope()

    var bindingMac by remember { mutableStateOf<String?>(null) }
    var boundSuccess by remember { mutableStateOf(false) }
    var showOtherDevices by remember { mutableStateOf(false) }

    val requiredPermissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    fun hasBlePermissions(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
    } else {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        if (hasBlePermissions()) {
            viewModel.startPairingScan()
        }
    }

    LaunchedEffect(Unit) {
        if (hasBlePermissions()) {
            viewModel.startPairingScan()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            // 无条件重置配对模式：旧实现只在 SCANNING 时才重置，若扫描失败停在 IDLE
            // 就退出配对页，isPairingMode 会残留为 true，之后 scanCallback 永远走
            // 「配对模式只收集不连接」分支，界面显示「就绪」却再也不会自动连接已绑定的秤。
            // stopPairingScan 内部已判断 !isPairingMode 直接返回，重复调用无副作用，
            // 也不会影响刚刚绑定成功（manualConnect 已把 isPairingMode 置 false）的连接。
            viewModel.stopPairingScan()
        }
    }

    val onBindDevice: (BleScaleClient.DiscoveredScaleDevice) -> Unit = { scale ->
        bindingMac = scale.address
        boundSuccess = true
        viewModel.pairAndConnectDevice(scale)
        coroutineScope.launch {
            delay(400)
            onPairingComplete()
        }
    }

    val confirmedScales = remember(uiState.discoveredScales) {
        uiState.discoveredScales.filter { it.isConfirmedScale || it.isWifiScale }
    }
    val otherDevices = remember(uiState.discoveredScales) {
        uiState.discoveredScales.filter { !it.isConfirmedScale && !it.isWifiScale }
    }
    val liveWeighingScale = remember(confirmedScales) {
        confirmedScales.firstOrNull { it.liveWeightKg != null && it.liveWeightKg > 0.0 }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        HyperBackground {
            Column(modifier = Modifier.fillMaxSize()) {
                // 顶部：本页确立的「图标块 + 26sp 标题」骨架，记录明细页复用同一组件
                HyperPageHeroHeader(
                    icon = Icons.Rounded.Bluetooth,
                    title = "绑定体脂秤",
                    subtitle = "仅连接您的秤，避免误连附近的设备",
                    heroKey = HeroKeys.PAIRING,
                    onBack = onNavigateBack
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                ) {
                    if (!uiState.isBluetoothEnabled) {
                        StateCard(
                            icon = Icons.Rounded.Bluetooth,
                            accent = palette.accentRed,
                            title = "手机蓝牙已关闭",
                            description = "开启蓝牙后才能搜索并连接体脂秤。",
                            actionText = "开启蓝牙",
                            onAction = {
                                try {
                                    context.startActivity(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                                } catch (_: Exception) {
                                    context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                                }
                            }
                        )
                        return@Column
                    }
                    if (!uiState.isLocationEnabled && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                        StateCard(
                            icon = Icons.Rounded.LocationOff,
                            accent = palette.accentOrange,
                            title = "系统定位已关闭",
                            description = "Android 11 及以下扫描蓝牙广播必须开启定位服务。",
                            actionText = "前往设置",
                            onAction = {
                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                            }
                        )
                        return@Column
                    }

                    RadarHero(
                        isScanning = uiState.connection == BleScaleClient.ConnectionState.SCANNING,
                        hasDevices = confirmedScales.isNotEmpty()
                    )

                    Spacer(Modifier.height(12.dp))

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        liveWeighingScale?.let { activeScale ->
                            item(key = "active_${activeScale.address}") {
                                DeviceCard(
                                    scale = activeScale,
                                    highlight = true,
                                    isBinding = bindingMac == activeScale.address,
                                    isBound = boundSuccess && bindingMac == activeScale.address,
                                    onBind = { onBindDevice(activeScale) }
                                )
                            }
                        }

                        val normalConfirmed = confirmedScales.filter { it.address != liveWeighingScale?.address }
                        if (normalConfirmed.isNotEmpty()) {
                            item(key = "header_confirmed") {
                                HyperSectionLabel(
                                    text = if (liveWeighingScale != null) "其它附近的体脂秤（${normalConfirmed.size}）"
                                    else "发现附近体脂秤（${normalConfirmed.size}）"
                                )
                            }
                            items(normalConfirmed, key = { it.address }) { scale ->
                                DeviceCard(
                                    scale = scale,
                                    highlight = false,
                                    isBinding = bindingMac == scale.address,
                                    isBound = boundSuccess && bindingMac == scale.address,
                                    onBind = { onBindDevice(scale) }
                                )
                            }
                        }

                        if (confirmedScales.isEmpty()) {
                            item(key = "guidance") {
                                HyperCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                        Text(
                                            text = "没有找到体脂秤？",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MiuixTheme.colorScheme.onSurfaceContainer
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        listOf(
                                            "1. 双脚踩上秤面，唤醒屏幕后再搜索",
                                            "2. 确认体脂秤未被其它手机连接",
                                            "3. 靠近秤 1 米以内，远离微波炉等干扰源",
                                            "4. 检查系统蓝牙与定位权限是否已授权"
                                        ).forEach {
                                            Text(
                                                text = it,
                                                fontSize = 12.sp,
                                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                                modifier = Modifier.padding(vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (otherDevices.isNotEmpty()) {
                            item(key = "others_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(hyperPalette.trackBackground)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) { showOtherDevices = !showOtherDevices }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "其它未识别的蓝牙设备（${otherDevices.size}）",
                                        fontSize = 12.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (showOtherDevices) "收起" else "展开",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MiuixTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (showOtherDevices) {
                                items(otherDevices, key = { it.address }) { other ->
                                    DeviceCard(
                                        scale = other,
                                        highlight = false,
                                        isBinding = bindingMac == other.address,
                                        isBound = boundSuccess && bindingMac == other.address,
                                        onBind = { onBindDevice(other) }
                                    )
                                }
                            }
                        }
                    }

                    // 手势条区域留白：按钮圆角贴屏幕底会被手势条压掉一截
                    Column(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(bottom = 20.dp)
                    ) {
                        Button(
                            onClick = {
                                if (hasBlePermissions()) {
                                    viewModel.startPairingScan()
                                } else {
                                    permissionLauncher.launch(requiredPermissions)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            colors = ButtonDefaults.buttonColors(
                                color = MiuixTheme.colorScheme.secondaryVariant,
                                contentColor = MiuixTheme.colorScheme.onSecondaryVariant
                            )
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("重新搜索设备", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (onNavigateBack == null) {
                            // 按钮间留出统一间距，避免上下两个按钮贴在一起
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = onPairingComplete,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                colors = ButtonDefaults.buttonColors(
                                    color = MiuixTheme.colorScheme.surfaceContainerHighest,
                                    contentColor = MiuixTheme.colorScheme.onSurfaceContainerVariant
                                )
                            ) {
                                Text(
                                    "暂不绑定，先去主页",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun RadarHero(isScanning: Boolean, hasDevices: Boolean) {
    val palette = hyperPalette
    if (hasDevices) {
        HyperStatusBanner(
            text = "已发现附近设备 · 踩上秤即可即时读取示数",
            tint = palette.accentGreen,
            animateDot = isScanning
        )
        return
    }

    val transition = rememberInfiniteTransition(label = "radar")
    val pulseScale by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseOutQuad),
            repeatMode = RepeatMode.Restart
        ),
        label = "scale"
    )
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseOutQuad),
            repeatMode = RepeatMode.Restart
        ),
        label = "alpha"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(104.dp), contentAlignment = Alignment.Center) {
            if (isScanning) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(MiuixTheme.colorScheme.primary.copy(alpha = pulseAlpha))
                )
            }
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(
                        MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Bluetooth,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (isScanning) "正在寻找附近的体脂秤…" else "点击下方按钮开始搜索",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "请双脚踩上秤面唤醒屏幕，屏幕亮起后会发射蓝牙广播",
            fontSize = 12.sp,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DeviceCard(
    scale: BleScaleClient.DiscoveredScaleDevice,
    highlight: Boolean,
    isBinding: Boolean,
    isBound: Boolean,
    onBind: () -> Unit
) {
    val palette = hyperPalette
    val accent = if (highlight) palette.accentGreen else MiuixTheme.colorScheme.primary
    HyperCard(
        modifier = Modifier.fillMaxWidth(),
        color = if (highlight) palette.accentGreen.copy(alpha = 0.08f) else MiuixTheme.colorScheme.surfaceContainer,
        borderColor = if (highlight) palette.accentGreen.copy(alpha = 0.30f) else palette.cardBorder
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (scale.isWifiScale) Icons.Rounded.Wifi else Icons.Rounded.Bluetooth,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = scale.name.ifBlank { "未命名设备" },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurfaceContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(scale.address)
                            if (scale.rssi != 0) append(" · 信号 ${scale.rssi} dBm")
                            if (scale.protocolName.isNotBlank()) append(" · ${scale.protocolName}")
                        },
                        fontSize = 11.sp,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        maxLines = 1,
                        // 地址 + 信号 + 协议拼起来很长，必须省略号收尾，
                        // 否则会被右侧标签挤成「D0:5C:00:25:4C:CC · 信」这种硬截断
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (scale.matchedModel != ScaleModel.AUTO) {
                    HyperPill(
                        text = scale.matchedModel.displayName,
                        contentColor = accent,
                        containerColor = accent.copy(alpha = 0.12f),
                        fontSize = 10f
                    )
                }
            }

            if (scale.liveWeightKg != null && scale.liveWeightKg > 0.0) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.accentGreen.copy(alpha = 0.12f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = String.format("%.2f", scale.liveWeightKg),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accentGreen
                    )
                    Text(
                        text = " kg · 实时读数",
                        fontSize = 12.sp,
                        color = palette.accentGreen,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onBind,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 46.dp),
                enabled = !isBinding || isBound,
                colors = if (highlight) {
                    ButtonDefaults.buttonColors(color = palette.accentGreen, contentColor = Color.White)
                } else {
                    ButtonDefaults.buttonColorsPrimary()
                }
            ) {
                if (isBound) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("绑定成功", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                } else {
                    Text(if (isBinding) "正在绑定…" else "立即绑定", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun StateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    title: String,
    description: String,
    actionText: String,
    onAction: () -> Unit
) {
    HyperCard(
        modifier = Modifier.fillMaxWidth(),
        color = accent.copy(alpha = 0.07f),
        borderColor = accent.copy(alpha = 0.22f)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = description,
                fontSize = 12.5.sp,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onAction,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(color = accent, contentColor = Color.White)
            ) {
                Text(actionText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
