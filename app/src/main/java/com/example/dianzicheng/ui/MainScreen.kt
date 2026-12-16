package com.example.dianzicheng.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.dianzicheng.ui.components.GlassMenuHost
import com.example.dianzicheng.ui.components.GlassMenuHostState
import com.example.dianzicheng.ui.components.HyperBackground
import com.example.dianzicheng.ui.components.LocalGlassMenuHost
import com.example.dianzicheng.ui.components.LocalPageBackdrop
import com.example.dianzicheng.ui.nav.LocalNavAnimatedVisibilityScope
import com.example.dianzicheng.ui.nav.LocalSharedTransitionScope
import com.example.dianzicheng.ui.nav.PagerNavigationOffsetSpec
import com.example.dianzicheng.ui.nav.rememberMainPagerState
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.material.GlassStyles
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 底部标签页定义。 */
private data class MainTab(
    val label: String,
    val icon: ImageVector
)

private val mainTabs = listOf(
    MainTab("首页", Icons.Rounded.Home),
    MainTab("趋势", Icons.Rounded.Insights),
    MainTab("我的", Icons.Rounded.Person)
)

/**
 * 应用主框架。
 *
 * 结构对齐澎湃 OS 4 / AppMarket：
 *
 * 1. **页面切换**：三个标签页放在 [HorizontalPager] 里，既可以直接左右滑动，
 *    也可以点底栏用弹簧曲线切过去；不用 NavHost 硬切，滑动时两页同时存在，
 *    不会出现「先变白再出现」的闪断。
 * 2. **模糊**：整页内容（背景光晕 + 页面）用 [rememberLayerBackdrop] 录成
 *    玻璃采样源，底栏拿这份采样做实时背景模糊。
 * 3. **悬浮底栏**：`GlassNavigationBar` + `GlassStyles.BionicMediumRegular`
 *    （OS4 仿生液态材质），自带选中胶囊的弹性位移与边缘折射高光。
 * 4. **子页面**（记录明细 / 测量详情 / 配对）仍走 NavHost，转场用同一条
 *    弹簧曲线横向推入，和标签切换手感统一。
 *
 * 注意底栏必须放在 `layerBackdrop` 节点的**外面**（作为兄弟节点）。
 * 否则底栏会被录进它自己采样的图层里，形成自引用渲染节点，
 * RenderThread 在 `prepareTreeImpl` 里无限递归直接 SIGSEGV。
 */
@Composable
fun MainScreen(
    scaleViewModel: ScaleViewModel,
    historyViewModel: HistoryViewModel,
    profileViewModel: ProfileViewModel,
    isPairingComplete: Boolean?,
    onPairingComplete: () -> Unit,
    onResetPairing: () -> Unit = { profileViewModel.resetPairing() }
) {
    if (isPairingComplete == null) {
        HyperBackground {}
        return
    }

    if (!isPairingComplete) {
        // 首次启动：强制走配对流程，不显示底栏
        PairingScreen(
            viewModel = scaleViewModel,
            onPairingComplete = onPairingComplete,
            onNavigateBack = null
        )
        return
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isMainRoute = currentRoute == "main"

    // 导航防抖：600ms 内不重复 navigate，且已在目标页则忽略，避免连点压入多个同页。
    var lastNavClickMs by remember { mutableLongStateOf(0L) }
    fun navigateOnce(route: String) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastNavClickMs < 600L) return
        if (currentRoute == route) return
        lastNavClickMs = now
        navController.navigate(route)
    }

    /**
     * 安全返回：只有导航栈存在上级时才 popBackStack。
     *
     * 白屏根因：快速连点「绑定 → 返回」时配对页返回回调被重复触发，第一次 pop 已回到 main
     * （栈内只剩 main），第二次 pop 把栈底 main 也弹出，导航栈变空导致 NavHost 无内容显示，
     * 且无法自恢复只能重开 App。这里在 pop 前检查是否还有上级，杜绝误弹栈底首页。
     */
    fun popOnce() {
        if (navController.previousBackStackEntry != null) navController.popBackStack()
    }

    // 玻璃采样源：录制「背景光晕 + 页面内容」，底栏与下拉面板从中取像素做模糊
    val pageBackdrop = rememberLayerBackdrop()
    // 玻璃下拉菜单宿主：面板必须画在采样节点之外，否则自引用导致原生崩溃
    val menuHost = remember { GlassMenuHostState() }

    // Pager 状态提到主框架层，底栏（采样节点之外）才能驱动它
    val pagerState = rememberPagerState(pageCount = { mainTabs.size })
    val mainPagerState = rememberMainPagerState(pagerState)

    LaunchedEffect(pagerState.currentPage) {
        mainPagerState.syncPage()
    }

    // 不在首页时，返回键先回首页，再交给系统（与 OS4 一致）
    BackHandler(enabled = isMainRoute && mainPagerState.selectedPage != 0) {
        mainPagerState.animateToPage(0)
    }

    val history by historyViewModel.history.collectAsState()
    val lastViewed by historyViewModel.lastViewedRecordsTime.collectAsState()
    val selectedMemberId by historyViewModel.selectedMemberId.collectAsState()
    val members by historyViewModel.members.collectAsState()
    val weightUnit by profileViewModel.weightUnit.collectAsState()
    val unreadCount = remember(history, lastViewed, selectedMemberId, members) {
        val filtered = if (selectedMemberId == null || members.size <= 1) {
            history
        } else {
            history.filter { it.memberId == selectedMemberId || it.memberId == null }
        }
        filtered.count { it.measuredAtEpochMs > lastViewed }
    }

    // 首页可见即开始待机扫描：用户不用再点「开始称重」，站上秤面就能连上。
    // 只切到首页时触发一次；判重逻辑在 ensureScanning 里（扫描中/已连接/有结果时直接返回）。
    LaunchedEffect(mainPagerState.selectedPage, isMainRoute) {
        if (isMainRoute && mainPagerState.selectedPage == 0) {
            scaleViewModel.ensureScanning()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        CompositionLocalProvider(
            LocalPageBackdrop provides pageBackdrop,
            LocalGlassMenuHost provides menuHost
        ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // 采样节点：只包页面内容，绝不包底栏、也绝不包下拉面板
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(pageBackdrop)
            ) {
                HyperBackground(modifier = Modifier.fillMaxSize()) {
                    // 共享元素（一镜到底）作用域：页面里的图标与目标页同名控件做位置插值
                    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
                    CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                    NavHost(
                            navController = navController,
                            startDestination = "main",
                            modifier = Modifier.fillMaxSize(),
                            enterTransition = {
                                slideInHorizontally(PagerNavigationOffsetSpec) { it / 5 } +
                                    fadeIn(animationSpec = tween(160))
                            },
                            exitTransition = {
                                slideOutHorizontally(PagerNavigationOffsetSpec) { -it / 12 } +
                                    fadeOut(animationSpec = tween(160))
                            },
                            popEnterTransition = {
                                slideInHorizontally(PagerNavigationOffsetSpec) { -it / 12 } +
                                    fadeIn(animationSpec = tween(160))
                            },
                            popExitTransition = {
                                slideOutHorizontally(PagerNavigationOffsetSpec) { it / 5 } +
                                    fadeOut(animationSpec = tween(160))
                            }
                        ) {
                            composable("main") {
                                CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                                MainTabPager(
                                    pagerState = pagerState,
                                    scaleViewModel = scaleViewModel,
                                    historyViewModel = historyViewModel,
                                    profileViewModel = profileViewModel,
                                    onNavigateToPairing = { navigateOnce("pairing") },
                                    onNavigateToRecords = { navigateOnce("records") },
                                    onNavigateToDetail = { id -> navigateOnce("detail/$id") },
                                    onNavigateToMetric = { route -> navigateOnce(route) },
                                    onNavigateToBodyType = { route -> navigateOnce(route) }
                                )
                                }
                            }
                            composable("records") {
                                CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                                HistoryRecordsScreen(
                                    viewModel = historyViewModel,
                                    onNavigateBack = { popOnce() },
                                    onNavigateToDetail = { id -> navigateOnce("detail/$id") }
                                )
                                }
                            }
                            composable(
                                route = "detail/{id}",
                                arguments = listOf(navArgument("id") { type = NavType.StringType })
                            ) { backStackEntry ->
                                val id = backStackEntry.arguments?.getString("id") ?: ""
                                CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                                MeasurementDetailScreen(
                                    measurementId = id,
                                    viewModel = historyViewModel,
                                    onNavigateBack = { popOnce() },
                                    onNavigateToMetric = { route -> navigateOnce(route) },
                                    onNavigateToBodyType = { route -> navigateOnce(route) }
                                )
                                }
                            }
                            composable(
                                route = "metric-guide/{key}?values={values}&meta={meta}",
                                arguments = listOf(
                                    navArgument("key") { type = NavType.StringType },
                                    navArgument("values") { type = NavType.StringType; defaultValue = "" },
                                    navArgument("meta") { type = NavType.StringType; defaultValue = "" }
                                )
                            ) { backStackEntry ->
                                val keyName = backStackEntry.arguments?.getString("key") ?: "BMI"
                                val valuesRaw = backStackEntry.arguments?.getString("values").orEmpty()
                                val metaRaw = backStackEntry.arguments?.getString("meta").orEmpty()
                                val metricKey = runCatching { com.example.dianzicheng.domain.MetricKey.valueOf(keyName) }
                                    .getOrDefault(com.example.dianzicheng.domain.MetricKey.BMI)
                                val values = com.example.dianzicheng.ui.metricGuideValuesFromQuery(valuesRaw)
                                val (sex, age, weightKg, heightCm) = com.example.dianzicheng.ui.metricGuideMetaFromQuery(metaRaw)
                                CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                                    MetricGuideScreen(
                                        initialMetric = metricKey,
                                        values = values,
                                        sex = sex,
                                        age = age,
                                        weightKg = weightKg,
                                        heightCm = heightCm,
                                        onNavigateBack = { popOnce() },
                                        unit = weightUnit
                                    )
                                }
                            }
                            composable(
                                route = "body-type?fat={fat}&muscle={muscle}&weight={weight}&sex={sex}&age={age}",
                                arguments = listOf(
                                    navArgument("fat") { type = NavType.StringType; defaultValue = "0" },
                                    navArgument("muscle") { type = NavType.StringType; defaultValue = "0" },
                                    navArgument("weight") { type = NavType.StringType; defaultValue = "0" },
                                    navArgument("sex") { type = NavType.StringType; defaultValue = "1" },
                                    navArgument("age") { type = NavType.StringType; defaultValue = "30" }
                                )
                            ) { backStackEntry ->
                                val fat = backStackEntry.arguments?.getString("fat")?.toDoubleOrNull() ?: 0.0
                                val muscle = backStackEntry.arguments?.getString("muscle")?.toDoubleOrNull() ?: 0.0
                                val weight = backStackEntry.arguments?.getString("weight")?.toDoubleOrNull() ?: 0.0
                                val sex = if (backStackEntry.arguments?.getString("sex") == "1")
                                    com.example.dianzicheng.domain.Sex.MALE
                                else com.example.dianzicheng.domain.Sex.FEMALE
                                val age = backStackEntry.arguments?.getString("age")?.toIntOrNull() ?: 30
                                CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                                    BodyTypeScreen(
                                        bodyFatPct = fat,
                                        muscleKg = muscle,
                                        weightKg = weight,
                                        sex = sex,
                                        age = age,
                                        onNavigateBack = { popOnce() }
                                    )
                                }
                            }
                            composable("pairing") {
                                CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                                PairingScreen(
                                    viewModel = scaleViewModel,
                                    onPairingComplete = { popOnce() },
                                    onNavigateBack = { popOnce() }
                                )
                                }
                            }
                        }
                    }
                    }
                }
            }

            // 悬浮玻璃底栏：与采样节点同级，绘制在内容之上
            AnimatedVisibility(
                visible = isMainRoute,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(tween(220)),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(160)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                // GlassNavigationBar 会吃满父约束，必须按内容宽度显式收窄，
                // 否则玻璃胶囊会被拉成一条通栏色块，失去悬浮感
                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    val barWidth = bottomBarWidth(maxWidth, mainTabs.size)
                    GlassNavigationBar(
                        items = mainTabs.mapIndexed { index, tab ->
                            GlassNavigationItem(
                                icon = tab.icon,
                                label = tab.label,
                                contentDescription = tab.label,
                                badge = if (index == 1 && unreadCount > 0) {
                                    {
                                        Badge {
                                            Text(if (unreadCount > 99) "99+" else unreadCount.toString())
                                        }
                                    }
                                } else {
                                    null
                                }
                            )
                        },
                        selectedIndex = mainPagerState.selectedPage,
                        onSelect = { index -> mainPagerState.animateToPage(index) },
                        backdrop = pageBackdrop,
                        style = GlassStyles.BionicMediumRegular,
                        // 关键：关掉 Miuix 组件内置的 navigationBars insets 处理。
                        // GlassNavigationBar(defaultWindowInsetsPadding=true) 内部会读
                        // WindowInsets.navigationBars.getBottom()，系统「手势提示条」开关时
                        // 该值变化，组件会自己抬高 —— 这就是底栏顶到卡片的真正原因。
                        // 设为 false 后底栏位置完全由外部 modifier 决定，手势条开关都不动。
                        defaultWindowInsetsPadding = false,
                        // 组件关闭内置 insets 后，需自己补回原本内部的 ≥24dp 底部间距，
                        // 使底栏距屏幕底保持约 48dp（与无手势条时的原始效果一致）。
                        modifier = Modifier
                            .width(barWidth)
                            .padding(bottom = 36.dp),
                        selectedColor = MiuixTheme.colorScheme.primary,
                        unselectedColor = MiuixTheme.colorScheme.onSurfaceContainer
                    )
                }
            }

            // 玻璃下拉面板：位于采样层之外、底栏之上
            GlassMenuHost(menuHost)
        }
        }

        // 首次完善资料引导（由根 Scaffold 承载弹窗）
        FirstRunProfileOnboarding(
            onSave = { name, sex, heightCm, birthDateEpochMs ->
                profileViewModel.upsertPrimaryMember(name, sex, heightCm, birthDateEpochMs)
            }
        )
    }
}

/**
 * 三个标签页的横向容器。
 *
 * Pager 状态由主框架持有，所以进出子页面、旋转屏幕后回到主界面，
 * 还停在原来那一页、原来的滚动位置。
 */
@Composable
private fun MainTabPager(
    pagerState: PagerState,
    scaleViewModel: ScaleViewModel,
    historyViewModel: HistoryViewModel,
    profileViewModel: ProfileViewModel,
    onNavigateToPairing: () -> Unit,
    onNavigateToRecords: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToMetric: (String) -> Unit,
    onNavigateToBodyType: (String) -> Unit
) {
    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        overscrollEffect = null,
        // 预加载相邻页，保证刚进 App 点底栏切页时目标页已组合好、不卡顿。
        // 启动流畅度改为通过延迟非关键初始化（BLE/Wi-Fi 扫描）解决，
        // 而不是关闭预加载——后者会让首次切页现场组合整页，反而更卡。
        beyondViewportPageCount = 1
    ) { page ->
        when (page) {
            0 -> DashboardScreen(
                viewModel = scaleViewModel,
                onNavigateToPairing = onNavigateToPairing,
                onNavigateToMetric = onNavigateToMetric,
                onNavigateToBodyType = onNavigateToBodyType
            )

            1 -> HistoryScreen(
                viewModel = historyViewModel,
                onNavigateToDetail = onNavigateToDetail,
                onNavigateToRecords = onNavigateToRecords,
                onNavigateToMetric = onNavigateToMetric,
                onNavigateToBodyType = onNavigateToBodyType
            )

            else -> ProfileScreen(
                viewModel = profileViewModel,
                onNavigateToPairing = onNavigateToPairing,
                // 解绑必须断开 BLE 连接并复位连接状态，否则清空 MAC 后蓝牙回调仍可能
                // 访问已失效的配对状态，偶发闪退。forgetDevice 内部会清 MAC。
                onResetPairing = { scaleViewModel.forgetDevice() }
            )
        }
    }
}

/**
 * 悬浮底栏宽度：每项 76dp 给足点击区，整条触到屏幕边缘时按溢出量线性收缩，
 * 每项最窄 68dp。这样 3 个标签是居中的胶囊，加到 5、6 个也不会顶满屏幕。
 */
private fun bottomBarWidth(maxWidth: Dp, tabCount: Int): Dp {
    val perItemMax = 76.dp
    val perItemMin = 68.dp
    val natural = perItemMax * tabCount + 16.dp
    val allowed = maxWidth - 32.dp
    val overflow = natural - allowed
    if (overflow <= 0.dp) return natural
    val maxCompress = (perItemMax - perItemMin) * tabCount
    val compress = if (overflow < maxCompress) overflow else maxCompress
    return natural - compress
}
