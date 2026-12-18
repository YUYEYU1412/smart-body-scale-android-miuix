package com.example.dianzicheng.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialogDefaults
import top.yukonga.miuix.kmp.glass.glassDialogSurface
import top.yukonga.miuix.kmp.layout.DialogSurfaceScope
import top.yukonga.miuix.kmp.material.GlassColorBlendMode
import top.yukonga.miuix.kmp.material.GlassColorLayer
import top.yukonga.miuix.kmp.material.GlassMaterial
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 全局持有当前页面采样源。
 *
 * 为什么不用 CompositionLocal：OverlayDialog 的 surface 内容由根 Scaffold 的
 * popupHost 在另一处 composition 渲染（renderInRootScaffold=true 走
 * LocalRootDialogStates），surface lambda 执行时读 LocalPageBackdrop 会拿到 null，
 * 于是 glassDialogSurface 静默降级为不透明底。用一个稳定的全局引用来传，
 * 弹窗无论在哪渲染都能拿到同一份 backdrop。
 */
object PageBackdropHolder {
    var backdrop: Backdrop? = null
}

/**
 * 全应用统一的「玻璃弹窗表面」，严格走 Miuix 官方 [glassDialogSurface]。
 *
 * 材质基于 Miuix dialogGlass 的混合模式，雾层浓度调为 45%(0x73)：
 * GlassDialogDefaults.material() 内部经 dynamicGlassMaterial 叠了一层 alpha=0.72 的
 * 实色 tint，裸 dialogGlass 的雾层又是 0x99(60%)——两者都会把背后内容盖住。
 * 这里用自定义 45% 雾层，背后虚化内容适度透出，呈现 HyperOS 通透毛玻璃。
 */
@Composable
fun glassDialogSurfaceForApp(): @Composable DialogSurfaceScope.() -> Modifier {
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    // 玻璃雾层浓度 45%（0x73）+ 重度模糊 48dp：
    // 模糊半径是关键——20dp 时背后深色文字只是半透露出、混成灰蒙蒙的「脏」色；
    // 48dp 把背后内容彻底糊成柔和色块，看不出文字轮廓，玻璃才干净通透。
    val material = remember(isDark) {
        if (isDark) {
            GlassMaterial(
                blurRadius = 48.dp,
                first = GlassColorLayer(Color(0x1A000000), GlassColorBlendMode.PlusDarker),
                second = GlassColorLayer(Color(0x73565656), GlassColorBlendMode.Luminosity),
                third = GlassColorLayer(Color(0x73202020), GlassColorBlendMode.SoftLight),
            )
        } else {
            GlassMaterial(
                blurRadius = 48.dp,
                first = GlassColorLayer(Color(0x05000000), GlassColorBlendMode.PlusDarker),
                second = GlassColorLayer(Color(0x73FFFFFF), GlassColorBlendMode.SoftLight),
                third = GlassColorLayer(Color(0x73FFFFFF), GlassColorBlendMode.HardLight),
            )
        }
    }
    return glassDialogSurface(
        backdrop = PageBackdropHolder.backdrop,
        material = material,
        stroke = GlassDialogDefaults.stroke(),
        containerColor = GlassDialogDefaults.containerColor(),
    )
}
