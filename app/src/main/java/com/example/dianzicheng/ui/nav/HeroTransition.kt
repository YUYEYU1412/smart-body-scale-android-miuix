package com.example.dianzicheng.ui.nav

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.spring
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.zIndex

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
    /** 首页右上角「设备与配对」→ 配对页头部（图标级共享）。 */
    const val PAIRING = "hero_pairing"

    /** 首页蓝牙按钮 → 配对页整页容器（容器级一镜到底展开）。 */
    const val PAIRING_SURFACE = "hero_pairing_surface"

    /** 趋势页「记录明细」→ 记录页头部。 */
    const val RECORDS = "hero_records"

    /** 记录页卡片 / 趋势洞察 → 测量详情页头部（按记录 id 区分）。 */
    fun detail(id: String) = "hero_detail_$id"

    /** 指标格 / 洞察卡 → 指标详情页头部（按指标 key 区分）。 */
    fun metric(key: String) = "hero_metric_$key"

    /** 体型卡 → 体型详情页头部。 */
    fun bodyType(tag: String) = "hero_bodytype_$tag"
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
                visibilityScope,
                // 非线性弹簧：从按钮位置展开时快启轻停、不振荡，与全局转场曲线一致
                boundsTransform = HeroBoundsTransform,
            )
        }
    }
}

/**
 * 容器级「一镜到底」：让整个页面容器从源控件的矩形位置/尺寸插值为目标矩形。
 * 用于「点右上角小按钮 → 页面从该按钮展开铺满全屏」，返回时缩回按钮。
 *
 * @param key 与源控件同源的共享键
 * @param clipShape 展开过程中容器的裁剪形状（通常圆角矩形）
 */
fun Modifier.heroBounds(
    key: String,
    clipShape: Shape? = null,
): Modifier = composed {
    val sharedScope = LocalSharedTransitionScope.current
    val visibilityScope = LocalNavAnimatedVisibilityScope.current
    if (sharedScope == null || visibilityScope == null) {
        this
    } else {
        with(sharedScope) {
            var m = this@heroBounds.sharedBounds(
                rememberSharedContentState(key = key),
                visibilityScope,
                // 进入：轻微放大 + 淡入（层级浮现感，对齐华为文档的兄弟组件转场）
                enter = androidx.compose.animation.fadeIn(
                    animationSpec = androidx.compose.animation.core.tween(220)
                ) + androidx.compose.animation.scaleIn(
                    animationSpec = androidx.compose.animation.core.tween(
                        320,
                        easing = androidx.compose.animation.core.FastOutSlowInEasing,
                    ),
                    initialScale = 0.94f,
                ),
                exit = androidx.compose.animation.fadeOut(
                    animationSpec = androidx.compose.animation.core.tween(160)
                ) + androidx.compose.animation.scaleOut(
                    animationSpec = androidx.compose.animation.core.tween(
                        200,
                        easing = androidx.compose.animation.core.FastOutSlowInEasing,
                    ),
                    targetScale = 0.96f,
                ),
                boundsTransform = HeroBoundsTransform,
                resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
            )
            if (clipShape != null) {
                m = m.clip(clipShape).renderInSharedTransitionScopeOverlay()
            }
            m.zIndex(1f)
        }
    }
}

/** 全局共享元素边界插值曲线：高刚度、近临界阻尼的非线性弹簧。 */
private val HeroBoundsTransform = BoundsTransform { _, _ ->
    spring<Rect>(
        dampingRatio = 0.86f,
        stiffness = 300f,
        visibilityThreshold = Rect(0f, 0f, 1f, 1f),
    )
}
