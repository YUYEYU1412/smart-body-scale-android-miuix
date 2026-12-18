package com.example.dianzicheng.ui.nav

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope

/**
 * 返回到位后，让源控件（按钮/图标）轻微回弹一下，模拟「弹回原位」的手感。
 *
 * 原理：监听当前 entry 的 relativeDepth。当二级页返回、本层从 Covered 恢复到 Top 时
 * （d 从 >0 回落到 ~0），触发一次 spring scale 回弹：先缩到 0.88，再弹回 1。
 *
 * 只在 NavDisplay 环境内生效；独立渲染时是 no-op。
 *
 * @param key 触发键，变化时重置监听（通常传目标路由或固定标识）
 */
fun Modifier.navSourceBounce(key: Any? = null): Modifier = composed {
    if (!LocalInNavDisplay.current) return@composed this

    val scope = LocalNavTransitionScope.current

    val bounce = remember { Animatable(1f) }
    LaunchedEffect(key) {
        // 把 relativeDepth 映射成「是否被覆盖」：覆盖时 true，恢复为顶层时 false
        var wasCovered = false
        snapshotFlow { scope.relativeDepth }
            .map { d -> d > 0.15f }
            .distinctUntilChanged()
            .collect { covered ->
                if (wasCovered && !covered) {
                    // 覆盖 → 恢复的下降沿：弹一下
                    bounce.snapTo(0.88f)
                    bounce.animateTo(
                        1f,
                        spring(dampingRatio = 0.45f, stiffness = 380f),
                    )
                }
                wasCovered = covered
            }
    }

    this.graphicsLayer {
        val s = bounce.value
        scaleX = s
        scaleY = s
    }
}
