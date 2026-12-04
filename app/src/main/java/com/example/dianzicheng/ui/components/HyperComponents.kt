package com.example.dianzicheng.ui.components

import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.EaseOutQuad
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.sp
import com.example.dianzicheng.ui.nav.hero

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.example.dianzicheng.ui.theme.HyperCardRadius
import com.example.dianzicheng.ui.theme.hyperPalette

/**
 * 澎湃 OS 4 风格的页面背景：柔和的多层径向光晕 + 垂直渐变底色。
 * 所有页面统一使用该背景，保证「同一张桌面」的视觉连续性。
 */
@Composable
fun HyperBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val palette = hyperPalette
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.pageTop, palette.pageBottom)))
            .drawBehind {
                // 顶部主光晕：显式 colorStops，保证在边界前完全淡出，避免出现硬边
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to palette.accentBlue.copy(alpha = if (palette.isDark) 0.20f else 0.16f),
                            0.45f to palette.accentBlue.copy(alpha = if (palette.isDark) 0.07f else 0.06f),
                            0.75f to Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, -size.height * 0.06f),
                        radius = size.width * 1.1f
                    ),
                    size = Size(size.width, size.height * 0.62f)
                )
                // 底部辅助光晕（紫调），同样在边界内淡出
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to palette.accentPurple.copy(alpha = if (palette.isDark) 0.14f else 0.10f),
                            0.55f to Color.Transparent
                        ),
                        center = Offset(size.width * 0.9f, size.height),
                        radius = size.width * 0.85f
                    ),
                    topLeft = Offset(0f, size.height * 0.45f),
                    size = Size(size.width, size.height * 0.55f)
                )
            }
    ) {
        content()
    }
}

/**
 * 澎湃 OS 4 卡片容器：大圆角、极轻描边、柔和投影。
 */
@Composable
fun HyperCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = HyperCardRadius,
    color: Color = MiuixTheme.colorScheme.surfaceContainer,
    borderColor: Color = hyperPalette.cardBorder,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val base = modifier
        .shadow(
            elevation = if (hyperPalette.isDark) 0.dp else 10.dp,
            shape = shape,
            ambientColor = hyperPalette.cardShadow,
            spotColor = hyperPalette.cardShadow
        )
        .clip(shape)
        .background(color)
        .border(BorderStroke(1.dp, borderColor), shape)
    Box(
        modifier = if (onClick != null) {
            base.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
        } else base
    ) {
        Box(modifier = Modifier.padding(contentPadding)) { content() }
    }
}

/** 分组标题：澎湃 OS 设置页的小标题样式。 */
@Composable
fun HyperSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 6.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
        )
        trailing?.invoke()
    }
}

/** 页面大标题头：左侧标题 + 副标题，右侧操作区。 */
@Composable
fun HyperPageHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 16.dp, top = 10.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onBackground
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 12.5.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

/** 圆形图标按钮（澎湃 OS 的浅色圆底操作按钮）。 */
@Composable
fun HyperIconButton(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    tint: Color = MiuixTheme.colorScheme.onBackground,
    background: Color = hyperPalette.trackBackground,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/** 通用胶囊标签。 */
@Composable
fun HyperPill(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    contentColor: Color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
    containerColor: Color = hyperPalette.trackBackground,
    borderColor: Color? = null,
    fontSize: Float = 12f,
    /** 内容（图标+文字）在胶囊内水平居中，用于两个等宽胶囊对称排列的场景 */
    centerContent: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val shape = CircleShape
    val base = modifier
        .clip(shape)
        .background(containerColor)
        .then(
            if (borderColor != null) Modifier.border(BorderStroke(1.dp, borderColor), shape)
            else Modifier
        )
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
            } else Modifier
        )
        .padding(horizontal = 12.dp, vertical = 6.dp)

    Row(
        modifier = base,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (centerContent) Arrangement.Center else Arrangement.Start
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size((fontSize + 4).dp)
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = text,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Medium,
            color = contentColor,
            // 不再对内部 Text 使用 weight：在 LazyRow 等无界宽度容器里会压成 0 宽，
            // 胶囊文字会消失。改由调用方用 widthIn(max=...) 限制外层宽度，
            // 这里只需要单行省略即可。
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** 状态点 + 文本的状态胶囊。 */
@Composable
fun HyperStatusChip(
    label: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
    containerColor: Color = dotColor.copy(alpha = 0.10f),
    contentColor: Color = dotColor
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(containerColor)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = contentColor,
            maxLines = 1
        )
    }
}

/**
 * 澎湃 OS 分段控件：浅色轨道 + 白色滑块，滑块带弹性跟手动画。
 */
@Composable
fun <T> HyperSegmentedControl(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = hyperPalette
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    val count = options.size.coerceAtLeast(1)
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.trackBackground)
            .padding(4.dp)
    ) {
        val itemWidth = maxWidth / count
        val offset by animateFloatAsState(
            targetValue = selectedIndex.toFloat(),
            animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessLow),
            label = "segmentOffset"
        )
        Box(
            modifier = Modifier
                .offset(x = itemWidth * offset)
                .width(itemWidth)
                .fillMaxHeight()
                .shadow(
                    elevation = if (palette.isDark) 0.dp else 4.dp,
                    shape = RoundedCornerShape(11.dp),
                    ambientColor = palette.cardShadow,
                    spotColor = palette.cardShadow
                )
                .clip(RoundedCornerShape(11.dp))
                .background(MiuixTheme.colorScheme.surfaceContainer)
        )
        Row(modifier = Modifier.fillMaxSize()) {
            options.forEach { option ->
                val isSelected = option == selected
                val color by animateColorAsState(
                    targetValue = if (isSelected) MiuixTheme.colorScheme.primary
                    else MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    label = "segmentColor"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(11.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(option) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label(option),
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = color,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * 子页面统一的「返回」控件：固定在标题栏**右上角**。
 *
 * 之前返回键在左上、取消键在右上，同一套导航里出现两种位置，
 * 手指要来回找；现在所有子页面（记录明细、测量详情、配对）都收在右上角，
 * 与澎湃 OS 的「完成/返回」惯例一致。
 */
@Composable
fun SubPageBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "返回"
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.primary,
            maxLines = 1
        )
    }
}

/** 空状态占位。 */
@Composable
fun HyperEmptyState(
    title: String,
    description: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(74.dp)
                .clip(CircleShape)
                .background(hyperPalette.trackBackground),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = MiuixTheme.colorScheme.onSurfaceContainer
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = description,
            fontSize = 12.5.sp,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 「绑定体脂秤」页确立的页面骨架：图标块大标题 + 呼吸状态条 + 分组标签 + 整宽按钮卡片
// 记录明细等子页面全部复用这套组件，保证动效与间距逐像素一致
// ─────────────────────────────────────────────────────────────────────────────

/**
 * 呼吸圆点：蓝牙配对页扫描时的状态指示。
 *
 * [animate] 为 true 时在 40%–100% 透明度之间循环，节奏 800ms 往返；
 * 关闭动画时保持实心，用于「静止但仍有效」的状态。
 */
@Composable
fun HyperPulseDot(color: Color, animate: Boolean = true, size: androidx.compose.ui.unit.Dp = 8.dp) {
    val transition = rememberInfiniteTransition(label = "pulseDot")
    val alpha by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseDotAlpha"
    )
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(color.copy(alpha = if (animate) alpha else 1f))
    )
}

/**
 * 页面顶部状态条：浅色底 + 呼吸点 + 一行说明。
 *
 * 配对页用它显示「已发现附近设备」，记录页用它显示「最近一次测量」，
 * 视觉上都是同一块「当前状态」区域，用户在不同页面看到的是同一个东西。
 */
@Composable
fun HyperStatusBanner(
    text: String,
    modifier: Modifier = Modifier,
    tint: Color = MiuixTheme.colorScheme.primary,
    animateDot: Boolean = true
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tint.copy(alpha = 0.10f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HyperPulseDot(color = tint, animate = animateDot)
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = tint,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
    }
}

/** 列表分组小标题：12sp 半粗、次要色、左侧缩进 6dp。 */
@Composable
fun HyperSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
        modifier = modifier.padding(start = 6.dp, top = 2.dp, bottom = 2.dp)
    )
}

/**
 * 子页面大标题栏：42dp 圆角图标块 + 26sp 标题 + 12sp 副标题 + 右上角返回。
 *
 * 以「绑定体脂秤」页为基准抽出，配对页与记录明细页共用，
 * 保证两个页面的标题字号、图标尺寸、间距完全一致。
 *
 * @param heroKey 传了就参与共享元素转场（图标从上一页飞过来）
 */
@Composable
fun HyperPageHeroHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    iconTint: Color = MiuixTheme.colorScheme.primary,
    heroKey: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .then(if (heroKey != null) Modifier.hero(heroKey) else Modifier)
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(iconTint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
        actions()
        if (onBack != null) {
            SubPageBackButton(onClick = onBack)
        }
    }
}

/**
 * 空状态大图：脉冲环 + 圆形图标 + 标题 + 说明。
 *
 * 与「绑定体脂秤」页搜索中的雷达块同构（同样的 104dp 脉冲环、76dp 圆底、
 * 15sp 标题），记录明细没有数据时复用它，两个页面的空状态是同一个视觉。
 */
@Composable
fun HyperHeroEmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    tint: Color = MiuixTheme.colorScheme.primary,
    animate: Boolean = true
) {
    val transition = rememberInfiniteTransition(label = "emptyHero")
    val pulseScale by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseOutQuad),
            repeatMode = RepeatMode.Restart
        ),
        label = "emptyScale"
    )
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseOutQuad),
            repeatMode = RepeatMode.Restart
        ),
        label = "emptyAlpha"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 40.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(104.dp), contentAlignment = Alignment.Center) {
            if (animate) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(tint.copy(alpha = pulseAlpha))
                )
            }
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = description,
            fontSize = 12.sp,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}
