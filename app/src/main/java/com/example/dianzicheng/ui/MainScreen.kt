package com.example.dianzicheng.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.composable
import com.example.dianzicheng.ui.components.GlassMenuHost
import com.example.dianzicheng.ui.components.GlassMenuHostState
import com.example.dianzicheng.ui.components.HyperBackground
import com.example.dianzicheng.ui.components.LocalGlassMenuHost
import com.example.dianzicheng.ui.components.LocalPageBackdrop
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
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import com.example.dianzicheng.ui.theme.hyperPalette
import com.example.dianzicheng.ui.theme.cardVeilColor
import com.example.dianzicheng.ui.nav.navTransitionBlur

/** 返回冷却：略大于 550ms 转场时长，保证一段返回动画播完再执行下一段。 */
private const val POP_COOLDOWN_MS = 580L

/**
 * 二级页不透明底：用澎湃渐变色（pageTop→pageBottom，均为不透明色）作为实底，
 * 既能物理遮住下层页面透出的鬼影，又保留与首页一致的渐变壁纸质感。
 * 注意：这里不能直接用 MiuixTheme.colorScheme.surface 纯色，否则外层 HyperBackground
 * 的光晕渐变会被盖掉，页面变「平白」。
 */
@androidx.compose.runtime.Composable
private fun opaquePageBackground(): androidx.compose.ui.Modifier {
    val palette = hyperPalette
    return androidx.compose.ui.Modifier.background(
        Brush.verticalGradient(listOf(palette.pageTop, palette.pageBottom))
    )
}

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

    // Miuix NavDisplay 导航栈：配合 NavTransitions.MiuixDefault 实现统一的一镜到底转场
    // （页面缩放 + 圆角裁剪 + dim 遮罩 + 背景模糊），与示范项目同款架构。
    val navBackStack = remember {
        top.yukonga.miuix.kmp.nav.core.navBackStackOf(
            com.example.dianzicheng.ui.nav.AppRoute.Root,
        )
    }
    val currentRoute = navBackStack.lastOrNull()
    val isMainRoute = currentRoute is com.example.dianzicheng.ui.nav.AppRoute.Root

    // 一镜到底展开转场：containerColor 必须匹配页面背景，否则返回时容器色先盖住页面、
    // 动画结束后才露出真实背景，出现「闪白一下再恢复」。
    // 页面实际是 hyperPalette.pageTop→pageBottom 渐变，取 pageTop 作为容器色最接近，避免色差闪烁。
    // 官方规定：源控件不可用或无 opaque 颜色时会静默降级为横向滑动（MiuixDefault）。
    // 全局 veil 色 = 页面背景色；源标记 veil 色 = 卡片色（cardVeilColor）。
    // 返回时 Miuix 会把 veil 从页面色 lerp 回卡片色，形成「过渡回按钮颜色」的平滑衔接。
    val expansionBg = hyperPalette.pageTop
    // 自动读取设备屏幕圆角，转场展开时页面四角跟随系统圆角（与示范项目同款）
    val systemCornerRadius = top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius()
    // 转场动效：点击跳转/返回(programmatic) 用 550ms，曲线仍是官方 response=0.8/damping=0.95
    // 的物理缓动（NavProgrammaticEasing，示范项目同款），只把时长从默认 500ms 调到 550ms。
    // 手势 commit/cancel 保持官方默认 Spring（临界阻尼、无过冲）。
    // 返回到位后源图标的轻微回弹由 NavSourceBounce 单独提供，与转场曲线独立。
    // 必须 remember：Miuix 用 transition 对象身份判断 sourcePolicy，
    // 每次重组重建会丢失 Expansion 绑定、静默降级为横向滑动。
    val navMotion = remember {
        top.yukonga.miuix.kmp.nav.transition.NavMotion(
            commit = top.yukonga.miuix.kmp.nav.transition.NavSettleSpec.Spring(),
            cancel = top.yukonga.miuix.kmp.nav.transition.NavSettleSpec.Spring(),
            programmatic = top.yukonga.miuix.kmp.nav.transition.NavSettleSpec.Tween(
                durationMillis = 550,
                easing = top.yukonga.miuix.kmp.nav.runtime.NavProgrammaticEasing,
            ),
        )
    }
    val expansionTransition = remember(expansionBg, navMotion) {
        top.yukonga.miuix.kmp.nav.transition.NavTransitions.expansion(
            containerColor = expansionBg,
            motion = navMotion,
        )
    }

    // 导航防抖：600ms 内不重复压栈，且已在目标页则忽略，避免连点压入多个同页。
    var lastNavClickMs by remember { mutableLongStateOf(0L) }
    fun navigateOnce(path: String) {
        val route = com.example.dianzicheng.ui.nav.appRouteFromPath(path) ?: return
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastNavClickMs < 600L) return
        if (currentRoute == route) return
        lastNavClickMs = now
        com.example.dianzicheng.ui.nav.AnimationBooster.elevated()
        navBackStack.add(route)
    }

    // 返回队列：连续返回（如「下一页→详情→列表」连按两次）若在上一段 550ms 动画
    // 尚未结束时弹出下一级，会打断 Miuix 的 settle 与锚点捕获，导致最后一段降级为横滑、
    // 表现为「返回动画丢失」。这里给返回加冷却：冷却期内的返回请求不丢弃，而是排队，
    // 等当前动画播完后再执行，保证每一段返回动画都完整播放。
    var lastPopAtMs by remember { mutableLongStateOf(0L) }
    var pendingPops by remember { mutableIntStateOf(0) }

    /** 真正执行一次弹栈（只有栈内存在上级才弹，杜绝误弹栈底首页导致白屏）。 */
    fun commitPop() {
        if (navBackStack.size > 1) {
            com.example.dianzicheng.ui.nav.AnimationBooster.elevated()
            navBackStack.removeLastOrNull()
            lastPopAtMs = android.os.SystemClock.elapsedRealtime()
        }
    }

    /** 安全返回：动画期内排队，动画结束后依次执行，避免打断转场。 */
    fun popOnce() {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastPopAtMs < POP_COOLDOWN_MS && lastPopAtMs != 0L) {
            pendingPops++
        } else {
            commitPop()
        }
    }

    // 消费排队的返回：每次等到冷却结束再弹一级，循环直到队列清空。
    LaunchedEffect(lastPopAtMs, pendingPops) {
        while (pendingPops > 0) {
            val wait = POP_COOLDOWN_MS - (android.os.SystemClock.elapsedRealtime() - lastPopAtMs)
            if (wait > 0) delay(wait)
            if (pendingPops > 0) {
                pendingPops--
                commitPop()
            }
        }
    }

    // 玻璃采样源：录制「背景光晕 + 页面内容」，底栏与下拉面板从中取像素做模糊
    val pageBackdrop = rememberLayerBackdrop()
    // 登记到全局，供根 Scaffold 里渲染的 OverlayDialog 玻璃表面采样（CompositionLocal
    // 在弹窗的远端 composition 读不到，详见 PageBackdropHolder 注释）。
    com.example.dianzicheng.ui.components.PageBackdropHolder.backdrop = pageBackdrop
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

    // 关键：provider 必须包住整个 Scaffold，而不是放在 Scaffold 内部。
    // OverlayDialog 默认 renderInRootScaffold=true，弹窗 surface 渲染在根 Scaffold 的
    // overlay 层；若 provider 在 Scaffold 内部，弹窗就读不到 LocalPageBackdrop，
    // glassDialogSurface 会降级为不透明底（玻璃效果消失）。示范项目 Megurine 正是
    // 把 backdrop provider 放在最外层 Scaffold 之前。
    CompositionLocalProvider(
        LocalPageBackdrop provides pageBackdrop,
        LocalGlassMenuHost provides menuHost
    ) {
    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            // 采样节点：只包页面内容，绝不包底栏、也绝不包下拉面板
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(pageBackdrop)
            ) {
                HyperBackground(modifier = Modifier.fillMaxSize()) {
                    // 共享元素（一镜到底）作用域：页面里的图标与目标页同名控件做位置插值
                    // Miuix NavDisplay：统一的一镜到底转场（缩放 + 圆角裁剪 + dim 遮罩 + 背景模糊）
                    // 与示范项目 Megurine 完全同款架构，所有二级页面共享同一套转场。
                    com.example.dianzicheng.ui.nav.ProvideInNavDisplay {
                    top.yukonga.miuix.kmp.nav.core.NavDisplay(
                        backStack = navBackStack,
                        modifier = Modifier.fillMaxSize(),
                        onBack = { popOnce() },
                        // Expansion：新页面从被点控件位置展开铺满全屏（一镜到底），
                        // 显式 containerColor，避免无源时静默降级为横向滑动。
                        transition = expansionTransition,
                        effects = top.yukonga.miuix.kmp.nav.core.NavDisplayEffects(
                            enableCornerClip = true,
                            cornerClipRadius = systemCornerRadius,
                            dimAmount = 0.16f,
                            // 官方示范项目同款：卡片展开缩放时露出的屏幕边缘用页面实底色填充，
                            // 避免透出下层页面造成鬼影/色块。取不透明 pageTop 与页面背景一致。
                            backdropColor = expansionBg,
                        ),
                    ) {
                        entry<com.example.dianzicheng.ui.nav.AppRoute.Root> {
                            val blurScope = top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope.current
                            Box(Modifier.fillMaxSize().then(opaquePageBackground()).navTransitionBlur(blurScope)) {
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
                        entry<com.example.dianzicheng.ui.nav.AppRoute.Records> {
                            Box(Modifier.fillMaxSize().then(opaquePageBackground()).navTransitionBlur(top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope.current)) {
                                HistoryRecordsScreen(
                                    viewModel = historyViewModel,
                                    onNavigateBack = { popOnce() },
                                    onNavigateToDetail = { id -> navigateOnce("detail/$id") }
                                )
                            }
                        }
                        entry<com.example.dianzicheng.ui.nav.AppRoute.Detail> { route ->
                            Box(Modifier.fillMaxSize().then(opaquePageBackground()).navTransitionBlur(top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope.current)) {
                                MeasurementDetailScreen(
                                    measurementId = route.id,
                                    viewModel = historyViewModel,
                                    onNavigateBack = { popOnce() },
                                    onNavigateToMetric = { r -> navigateOnce(r) },
                                    onNavigateToBodyType = { r -> navigateOnce(r) }
                                )
                            }
                        }
                        entry<com.example.dianzicheng.ui.nav.AppRoute.Metric> { route ->
                            val path = route.path
                            val keyRaw = path.removePrefix("metric-guide/").substringBefore("?")
                            val query = path.substringAfter("?", "")
                            val valuesRaw = query.substringAfter("values=", "").substringBefore("&")
                            // 截到下一个 & 前：分析行入口会带 &src=analysis 区分 destination，
                            // 防止污染 meta 末段（heightCm）解析。普通入口 meta 在末尾，行为不变。
                            val metaRaw = query.substringAfter("meta=", "").substringBefore("&")
                            val metricKey = runCatching { com.example.dianzicheng.domain.MetricKey.valueOf(keyRaw) }
                                .getOrDefault(com.example.dianzicheng.domain.MetricKey.BMI)
                            val values = com.example.dianzicheng.ui.metricGuideValuesFromQuery(valuesRaw)
                            val (sex, age, weightKg, heightCm) = com.example.dianzicheng.ui.metricGuideMetaFromQuery(metaRaw)
                            Box(Modifier.fillMaxSize().then(opaquePageBackground()).navTransitionBlur(top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope.current)) {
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
                        entry<com.example.dianzicheng.ui.nav.AppRoute.BodyType> { route ->
                            val query = route.path.substringAfter("?", "")
                            val fat = query.substringAfter("fat=", "").substringBefore("&").toDoubleOrNull() ?: 0.0
                            val muscle = query.substringAfter("muscle=", "").substringBefore("&").toDoubleOrNull() ?: 0.0
                            val weight = query.substringAfter("weight=", "").substringBefore("&").toDoubleOrNull() ?: 0.0
                            val sex = if (query.substringAfter("sex=", "").substringBefore("&") == "1")
                                com.example.dianzicheng.domain.Sex.MALE
                            else com.example.dianzicheng.domain.Sex.FEMALE
                            val age = query.substringAfter("age=", "").toIntOrNull() ?: 30
                            Box(Modifier.fillMaxSize().then(opaquePageBackground()).navTransitionBlur(top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope.current)) {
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
                        entry<com.example.dianzicheng.ui.nav.AppRoute.Pairing> {
                            PairingScreen(
                                viewModel = scaleViewModel,
                                onPairingComplete = { popOnce() },
                                onNavigateBack = { popOnce() }
                            )
                        }
                    }
                    } // ProvideInNavDisplay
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

        // 首次完善资料引导（由根 Scaffold 承载弹窗）
        FirstRunProfileOnboarding(
            onSave = { name, sex, heightCm, birthDateEpochMs ->
                profileViewModel.upsertPrimaryMember(name, sex, heightCm, birthDateEpochMs)
            }
        )
    }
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
