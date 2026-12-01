package com.example.dianzicheng.ui.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.glass.GlassDropdownPopup
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.GlassStyles

/**
 * 全局玻璃菜单宿主的状态。
 *
 * 为什么要有「宿主」这一层：玻璃面板要采样页面内容做模糊，采样源就是
 * `rememberLayerBackdrop` 录制的那一层。如果面板画在页面内部，它就落在
 * 自己正在采样的图层里——渲染树出现自引用，hwui 在 `prepareTreeImpl` 里
 * 无限递归，进程直接 SIGSEGV（表现就是「点一下闪退」）。
 *
 * 所以所有玻璃下拉都必须画在采样节点**外面**（主框架根 Box 里），
 * 页面只负责把「锚点 + 选项」提交上来。
 */
@Stable
class GlassMenuHostState {
    var expanded by mutableStateOf(false)
        private set
    var anchorBounds by mutableStateOf(Rect.Zero)
        private set
    var items by mutableStateOf<List<String>>(emptyList())
        private set
    var selectedIndex by mutableIntStateOf(-1)
        private set
    var onSelect by mutableStateOf<(Int) -> Unit>({})

    fun open(
        anchorBounds: Rect,
        items: List<String>,
        selectedIndex: Int,
        onSelect: (Int) -> Unit
    ) {
        this.anchorBounds = anchorBounds
        this.items = items
        this.selectedIndex = selectedIndex
        this.onSelect = onSelect
        this.expanded = true
    }

    fun dismiss() {
        expanded = false
    }

    /**
     * 选中某一项：只更新勾选并回调，**不收起面板**。
     *
     * 之前选完立刻收起，收起动画期间面板仍铺满全屏的遮罩会吃掉下一次点击，
     * 于是「自己 → 全员」这种快速连切只有第一下生效。
     * 保持面板打开后，连点都落在同一块面板里，勾选实时跟随。
     */
    fun choose(index: Int) {
        selectedIndex = index
        onSelect(index)
    }

    internal fun registerAnchor(bounds: Rect) {
        anchorBounds = bounds
    }
}

val LocalGlassMenuHost = staticCompositionLocalOf { GlassMenuHostState() }

/**
 * 把触发控件的位置登记成菜单锚点。
 *
 * 挂上去之后控件的窗口坐标会持续刷新，点击时直接读
 * [GlassMenuHostState.anchorBounds] 就行，不用把 Rect 一路往上传。
 */
fun Modifier.glassMenuAnchor(host: GlassMenuHostState): Modifier =
    this.onGloballyPositioned { host.registerAnchor(it.boundsInWindow()) }

/**
 * 玻璃菜单宿主：放在主框架根 Box 里（采样节点之外），全屏承载下拉面板。
 *
 * 面板从锚点位置「长」出来：起始是锚点大小的圆角矩形，展开成 24dp 圆角的
 * 玻璃列表，选中项右侧打勾，点外部或返回键收起。
 */
@Composable
fun BoxScope.GlassMenuHost(
    host: GlassMenuHostState,
    modifier: Modifier = Modifier.fillMaxSize(),
    panelWidth: Dp = 176.dp
) {
    val isDark = isSystemInDarkTheme()
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    if (host.items.isEmpty()) return

    // 从触发控件的下沿、以它的左边缘为起点向下展开。
    //
    // 试过「以控件中心为轴居中」：面板宽 208dp 时，胶囊中心距屏幕左边只有 82dp，
    // 居中会让面板左边缘跑到 -22dp，库按安全边距钳回 12dp，结果反而偏得更明显。
    // 改成左沿对齐后位置是确定的：面板永远从胶囊左沿往下铺，不会因为控件靠边而漂移。
    // 面板「右边缘对齐触发控件的右边缘」、向左铺开，从控件下沿往下展开。
    // 库的定位规则本身就是「面板右边缘 = 锚点右边缘」，所以把锚点右边缘取在控件右边缘即可；
    // 面板宽度收窄到 176dp，这样它正好落在「屏幕左沿 ~ 切换按钮」之间，不会顶到屏幕右边。
    val anchor = host.anchorBounds
    val dropAnchor = remember(anchor, panelWidth, density) {
        val width = with(density) { panelWidth.toPx() }
        Rect(
            left = anchor.right - width,
            top = anchor.bottom,
            right = anchor.right,
            bottom = anchor.bottom + anchor.height
        )
    }

    Box(modifier = modifier) {
        GlassDropdownPopup(
            show = host.expanded,
            onDismissRequest = { host.dismiss() },
            anchorBounds = dropAnchor,
            backdrop = LocalPageBackdrop.current,
            sizing = GlassPopupSizing(
                minWidth = panelWidth,
                maxWidth = panelWidth,
                maxHeight = 400.dp
            ),
            visuals = GlassPopupDefaults.visuals(
                style = GlassStyles.BionicMediumRegular,
                shadow = if (isDark) GlassShadows.Float else GlassShadows.Regular
            )
        ) {
            host.items.forEachIndexed { index, label ->
                GlassPopupItem(
                    text = label,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                        host.choose(index)
                    },
                    selected = index == host.selectedIndex
                )
            }
        }
    }
}
