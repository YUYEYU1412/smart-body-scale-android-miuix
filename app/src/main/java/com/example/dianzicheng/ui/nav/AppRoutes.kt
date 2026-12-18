package com.example.dianzicheng.ui.nav

import top.yukonga.miuix.kmp.nav.core.NavKey

/**
 * 应用路由（Miuix NavDisplay 的 NavKey）。
 *
 * 迁移说明：本 App 原有的页面回调传的是字符串路由（如 "detail/{id}"、
 * "metric-guide/{key}?values=..."）。为最小化改动、避免触碰各业务页面，
 * 这里把字符串路由包装成 NavKey —— MainScreen 在入口处把字符串解析为
 * AppRoute，entry 内部仍用原有的解析函数还原参数。
 */
sealed interface AppRoute : NavKey {
    /** 主页面（含首页/趋势/我的三个 Pager tab）。 */
    data object Root : AppRoute

    /** 数字记录明细。 */
    data object Records : AppRoute

    /** 测量详情，id 为记录 id。 */
    data class Detail(val id: String) : AppRoute

    /** 指标详情：保存完整路由字符串，entry 内复用既有解析函数。 */
    data class Metric(val path: String) : AppRoute

    /** 体型详情：保存完整路由字符串。 */
    data class BodyType(val path: String) : AppRoute

    /** 设备配对。 */
    data object Pairing : AppRoute
}

/**
 * 把旧的字符串路由解析为 [AppRoute]。
 * null 表示未识别（不会压栈）。
 */
fun appRouteFromPath(path: String): AppRoute? = when {
    path == "main" || path.isEmpty() -> AppRoute.Root
    path == "records" -> AppRoute.Records
    path == "pairing" -> AppRoute.Pairing
    path.startsWith("detail/") -> AppRoute.Detail(path.removePrefix("detail/"))
    path.startsWith("metric-guide/") -> AppRoute.Metric(path)
    path.startsWith("body-type") -> AppRoute.BodyType(path)
    else -> null
}
