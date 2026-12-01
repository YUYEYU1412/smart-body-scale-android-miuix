package com.example.dianzicheng.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

/**
 * 澎湃 OS 4 设计语言扩展色板。
 *
 * Miuix 的 [Colors] 提供了系统级语义色，这里补充澎湃 OS 4 特有的
 * 强调色、健康指标配色与玻璃拟态所需的描边 / 高光色。
 */
@Immutable
data class HyperOsPalette(
    val accentBlue: Color,
    val accentGreen: Color,
    val accentOrange: Color,
    val accentRed: Color,
    val accentPurple: Color,
    val accentCyan: Color,
    val cardBorder: Color,
    val cardShadow: Color,
    val glassTint: Color,
    val glassHighlight: Color,
    val trackBackground: Color,
    val pageTop: Color,
    val pageBottom: Color,
    val isDark: Boolean,
)

val LocalHyperOsPalette = staticCompositionLocalOf {
    HyperOsPalette(
        accentBlue = Color(0xFF3482FF),
        accentGreen = Color(0xFF12B76A),
        accentOrange = Color(0xFFFF8A00),
        accentRed = Color(0xFFE94634),
        accentPurple = Color(0xFF8B5CF6),
        accentCyan = Color(0xFF06B6D4),
        cardBorder = Color(0x0F000000),
        cardShadow = Color(0x14000000),
        glassTint = Color(0xCCFFFFFF),
        glassHighlight = Color(0x99FFFFFF),
        trackBackground = Color(0x0F000000),
        pageTop = Color(0xFFF8FAFF),
        pageBottom = Color(0xFFEEF2FA),
        isDark = false,
    )
}

/** 便于在任意 Composable 中读取澎湃调色板。 */
val hyperPalette: HyperOsPalette
    @Composable get() = LocalHyperOsPalette.current

private fun hyperLightColors(): Colors = lightColorScheme(
    primary = Color(0xFF3482FF),
    onPrimary = Color.White,
    primaryVariant = Color(0xFF3482FF),
    onPrimaryVariant = Color(0xB3FFFFFF),
    primaryContainer = Color(0xFFE8F1FF),
    onPrimaryContainer = Color(0xFF1667E0),
    secondaryContainer = Color(0xFFF1F3F8),
    onSecondaryContainer = Color(0xFF6B7280),
    background = Color(0xFFF5F7FC),
    onBackground = Color(0xFF0B0B0C),
    onBackgroundVariant = Color(0xFF8A8F9C),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0B0B0C),
    surfaceVariant = Color(0xFFFFFFFF),
    onSurfaceSecondary = Color(0xCC0B0B0C),
    onSurfaceVariantSummary = Color(0x9917171A),
    onSurfaceVariantActions = Color(0x6617171A),
    surfaceContainer = Color(0xFFFFFFFF),
    onSurfaceContainer = Color(0xFF0B0B0C),
    onSurfaceContainerVariant = Color(0xFF8A8F9C),
    surfaceContainerHigh = Color(0xFFF2F4F9),
    onSurfaceContainerHigh = Color(0xFF6B7280),
    surfaceContainerHighest = Color(0xFFEDEFF5),
    onSurfaceContainerHighest = Color(0xFF0B0B0C),
    outline = Color(0xFFE3E6EE),
    dividerLine = Color(0x14000000),
    tertiaryContainer = Color(0xFFE9F7F0),
    onTertiaryContainer = Color(0xFF12B76A),
)

private fun hyperDarkColors(): Colors = darkColorScheme(
    primary = Color(0xFF4C93FF),
    onPrimary = Color.White,
    primaryVariant = Color(0xFF2F7BF0),
    onPrimaryVariant = Color(0xCCFFFFFF),
    primaryContainer = Color(0xFF11305C),
    onPrimaryContainer = Color(0xFFBBD6FF),
    secondaryContainer = Color(0xFF232428),
    onSecondaryContainer = Color(0xFF9AA0AC),
    // 弹窗背景色（OverlayDialog 默认取 colorScheme.background）。原本是纯黑 #000000，
    // 与页面 HyperBackground 的纯黑渐变几乎融为一体，深色下弹窗边界看不清。
    // 提亮到 #232428，让弹窗明显浮在页面之上；根 Scaffold 背景被
    // HyperBackground 的 fillMaxSize 渐变完全覆盖，不受影响。
    background = Color(0xFF232428),
    onBackground = Color(0xFFF2F3F5),
    onBackgroundVariant = Color(0xFF8C9099),
    surface = Color(0xFF141518),
    onSurface = Color(0xFFF2F3F5),
    surfaceVariant = Color(0xFF1C1D21),
    onSurfaceSecondary = Color(0xCCF2F3F5),
    onSurfaceVariantSummary = Color(0x99F2F3F5),
    onSurfaceVariantActions = Color(0x66F2F3F5),
    surfaceContainer = Color(0xFF17181C),
    onSurfaceContainer = Color(0xFFF2F3F5),
    onSurfaceContainerVariant = Color(0xFF9AA0AC),
    surfaceContainerHigh = Color(0xFF232428),
    onSurfaceContainerHigh = Color(0xFF9AA0AC),
    surfaceContainerHighest = Color(0xFF2B2C31),
    onSurfaceContainerHighest = Color(0xFFF2F3F5),
    outline = Color(0x2BFFFFFF),
    dividerLine = Color(0x1FFFFFFF),
    tertiaryContainer = Color(0xFF10301F),
    onTertiaryContainer = Color(0xFF3FD68A),
)

private val lightPalette = HyperOsPalette(
    accentBlue = Color(0xFF3482FF),
    accentGreen = Color(0xFF12B76A),
    accentOrange = Color(0xFFFF8A00),
    accentRed = Color(0xFFE94634),
    accentPurple = Color(0xFF8B5CF6),
    accentCyan = Color(0xFF06B6D4),
    cardBorder = Color(0x0D0B0B0C),
    cardShadow = Color(0x0F1B2A4A),
    glassTint = Color(0xBFFFFFFF),
    glassHighlight = Color(0xB3FFFFFF),
    trackBackground = Color(0x0F101828),
    pageTop = Color(0xFFF8FAFF),
    pageBottom = Color(0xFFEDF1F9),
    isDark = false,
)

private val darkPalette = HyperOsPalette(
    accentBlue = Color(0xFF4C93FF),
    accentGreen = Color(0xFF2ED47A),
    accentOrange = Color(0xFFFFA23A),
    accentRed = Color(0xFFFF6B5B),
    accentPurple = Color(0xFFA78BFA),
    accentCyan = Color(0xFF22D3EE),
    cardBorder = Color(0x1FFFFFFF),
    cardShadow = Color(0x66000000),
    glassTint = Color(0x6617181C),
    glassHighlight = Color(0x22FFFFFF),
    trackBackground = Color(0x1FFFFFFF),
    pageTop = Color(0xFF0A0B0D),
    pageBottom = Color(0xFF000000),
    isDark = true,
)

/**
 * 应用主题：Miuix 组件体系 + 澎湃 OS 4 色板。
 */
@Composable
fun 电子秤Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) hyperDarkColors() else hyperLightColors()
    val palette = if (darkTheme) darkPalette else lightPalette
    CompositionLocalProvider(LocalHyperOsPalette provides palette) {
        MiuixTheme(colors = colors, content = content)
    }
}

/** 数字专用字重，澎湃 OS 的“大字号 + 粗字重”观感。 */
val HyperNumberWeight = FontWeight.Bold
val HyperCardRadius = 22.dp
val HyperGroupRadius = 18.dp
