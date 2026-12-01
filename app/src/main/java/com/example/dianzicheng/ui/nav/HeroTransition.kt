package com.example.dianzicheng.ui.nav

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed

/**
 * 共享元素转场（「一镜到底」）所需的两个作用域。
 *
 * Compose 的 `sharedElement` 必须同时拿到：
 * - [SharedTransitionScope]：由 `SharedTransitionLayout` 提供，负责持有动画状态；
 * - [AnimatedVisibilityScope]：当前导航目的地的进出场作用域，决定元素生命周期。
 *
 * 两者都放在 CompositionLocal 里，页面只管在图标上挂 [hero]，不用把 scope
 * 一层层当参数传下去。
 */
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/** 共享元素的键。源图标与目标页里的同名控件靠它配对。 */
object HeroKeys {
    /** 首页右上角「设备与配对」→ 配对页头部。 */
    const val PAIRING = "hero_pairing"

    /** 趋势页右上角「记录明细」→ 记录页头部。 */
    const val RECORDS = "hero_records"
}
val LocalNavAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * 把控件标记为跨页面共享元素。
 *
 * 同名（[key]）的两个控件会在导航时做位置/尺寸插值：点右上角图标进子页面时，
 * 图标不是「消失 + 新页面淡入」，而是自己移动到新页面头部并改变大小，
 * 页面内容围着它推入——这就是一镜到底的观感。
 *
 * 找不到作用域时（比如在预览或独立渲染里）自动退化为普通控件，不会崩。
 */
fun Modifier.hero(key: String): Modifier = composed {
    val sharedScope = LocalSharedTransitionScope.current
    val visibilityScope = LocalNavAnimatedVisibilityScope.current
    if (sharedScope == null || visibilityScope == null) {
        this
    } else {
        with(sharedScope) {
            this@hero.sharedElement(
                rememberSharedContentState(key = key),
                visibilityScope
            )
        }
    }
}
