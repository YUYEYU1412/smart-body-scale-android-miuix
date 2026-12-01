package com.example.dianzicheng.ui.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.material.GlassStyles

/**
 * 页面级玻璃采样源。
 *
 * 底栏、下拉面板、玻璃卡片都要「糊住身后的东西」，就得拿到同一份
 * [Backdrop]（由主框架用 `rememberLayerBackdrop` 录制整页内容）。
 * 用 CompositionLocal 下发，省得把 backdrop 一层层塞进每个页面的参数表。
 */
val LocalPageBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/**
 * 澎湃 OS 4 的「玻璃下拉选择」设置行。
 *
 * 点击整行后，选项面板**在原位展开**（不是弹窗遮罩），展开过程带 OS4 的
 * 玻璃形变动画：面板从行高的胶囊逐渐长大成圆角列表，选项文字淡入、
 * 当前项右侧打勾，选中后面板收回并回写行尾数值。
 *
 * 之所以用 [GlassDropdownPreference] 而不是自绘弹窗：
 * 它内部走 `GlassPopupAnchor`，能保证面板始终贴合被点击的那一行，
 * 滚动时还能跟随锚点移动，这是弹窗方案做不到的。
 *
 * @param title 行标题
 * @param items 选项文案
 * @param selectedIndex 当前选中下标
 * @param onSelected 选中回调
 * @param backdrop 玻璃采样源，传页面级的 LayerBackdrop 才能糊住身后内容
 * @param summary 行副标题
 * @param showValue 是否在行尾显示当前选中值
 * @param maxHeight 面板最大高度，超出后内部滚动
 */
@Composable
fun GlassSelectRow(
    title: String,
    items: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    summary: String? = null,
    showValue: Boolean = true,
    maxHeight: Dp? = null,
    insideMargin: PaddingValues = BasicComponentDefaults.InsideMargin,
    startAction: (@Composable () -> Unit)? = null
) {
    val isDark = isSystemInDarkTheme()
    val haptics = LocalHapticFeedback.current

    // 展开期间冻结选项快照：外部列表实时刷新不会重建面板导致它自动关闭
    var expanded by remember { mutableStateOf(false) }
    val displayItems = remember(expanded) { items }

    GlassDropdownPreference(
        onSelectedIndexChange = { index ->
            haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
            onSelected(index)
        },
        items = displayItems,
        selectedIndex = selectedIndex,
        title = title,
        backdrop = backdrop,
        modifier = modifier,
        showValue = showValue,
        renderInRootScaffold = true,
        summary = summary,
        insideMargin = insideMargin,
        startAction = startAction,
        sizing = if (maxHeight != null) GlassPopupSizing(maxHeight = maxHeight) else GlassPopupSizing(),
        // OS4 液态材质 + 更轻的阴影：与底栏、弹窗保持同一套玻璃语言
        visuals = GlassPopupDefaults.visuals(
            style = GlassStyles.BionicMediumRegular,
            alpha = 1f,
            shadow = if (isDark) {
                top.yukonga.miuix.kmp.material.GlassShadows.Float
            } else {
                top.yukonga.miuix.kmp.material.GlassShadows.Regular
            }
        ),
        onExpandedChange = { expanded = it }
    )
}
