package com.example.dianzicheng.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf

/**
 * 标记当前 Composable 是否处于 NavDisplay 环境中。
 *
 * Miuix 的 Modifier.navTransitionSource 在无 NavDisplay 时会抛
 * "Route-bound navigation sources require a NavDisplay"。
 * 页面可能独立渲染（截图测试 / Compose Preview），此时必须跳过该 modifier。
 */
val LocalInNavDisplay = compositionLocalOf { false }

@Composable
fun ProvideInNavDisplay(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalInNavDisplay provides true, content = content)
}
