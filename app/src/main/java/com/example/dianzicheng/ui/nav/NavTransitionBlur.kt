package com.example.dianzicheng.ui.nav

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import top.yukonga.miuix.kmp.nav.transition.NavTransitionScope

/**
 * 仅在页面「被覆盖过渡期间」施加背景模糊：展开/收起时下层页面短暂虚化，落位后精确归零。
 *
 * relativeDepth 语义（Miuix NavTransitionScope）：
 * - 正在进入/退出的上层页 d<0（从 -1 到 0），不模糊，保持清晰；
 * - 下层被覆盖页 d>0（0→1 被完全盖住），只在 0<d<1 的窗口内短暂可见，此处虚化。
 *
 * 用对称驼峰 `4·d·(1-d)`：d→0 或 d→1 时归零、中段 d=0.5 达到峰值。
 *
 * 关键（去闪）：不再在 `null ↔ BlurEffect` 之间切换。 graphicsLayer 的 renderEffect
 * 从 null 变为对象是「渲染层结构突变」，RenderThread 需重新配置层，会掉一帧并产生
 * 可见跳变。这里始终保留 BlurEffect 对象，仅让半径平滑地变化到 0（radius=0 等价于
 * 不模糊），保证逐帧连续、零结构抖动。
 *
 * 注意：relativeDepth 是逐帧延迟值，必须在 graphicsLayer {} 块【内部】读取，
 * 模糊与转场逐帧同步、零重组成本。
 *
 * @param scope 当前 entry 的转场作用域（entry 内用 LocalNavTransitionScope.current 获取）
 * @param maxBlurPx 过渡中段的峰值模糊半径（像素）
 */
fun Modifier.navTransitionBlur(
    scope: NavTransitionScope,
    maxBlurPx: Float = 18f,
): Modifier = this.graphicsLayer {
    val d = scope.relativeDepth
    // 只模糊「下层被覆盖页」(0<d<1)；上层进入页(d<0)与稳定态(d<=0 或 d>=1)都不模糊。
    val covered = if (d > 0f && d < 1f) 4f * d * (1f - d) else 0f
    val blur = maxBlurPx * covered
    // 始终设置 BlurEffect，半径平滑归零，避免 null↔对象切换的渲染层突变（闪光）。
    renderEffect = BlurEffect(blur, blur, TileMode.Clamp)
}
