package com.hoshino.wenku8reader.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hoshino.wenku8reader.Wenku8Application
import com.hoshino.wenku8reader.R
import com.hoshino.wenku8reader.ui.about.AboutScreen
import com.hoshino.wenku8reader.ui.author.AuthorBooksScreen
import com.hoshino.wenku8reader.ui.bookcase.BookcasePage
import com.hoshino.wenku8reader.ui.components.MainPagerState
import com.hoshino.wenku8reader.ui.components.rememberMainPagerState
import com.hoshino.wenku8reader.ui.components.MiuixMainFloatingBar
import com.hoshino.wenku8reader.ui.components.MaterialMainFloatingBar
import com.hoshino.wenku8reader.ui.navigation.TABS
import com.hoshino.wenku8reader.ui.navigation.usesSideNavigation
import com.hoshino.wenku8reader.ui.navigation.windowWidthClass
import com.hoshino.wenku8reader.ui.detail.DetailScreen
import com.hoshino.wenku8reader.ui.downloads.DownloadsScreen
import com.hoshino.wenku8reader.ui.explore.ExplorePage
import com.hoshino.wenku8reader.ui.explore.SearchScreen
import com.hoshino.wenku8reader.ui.explore.TagBooksScreen
import com.hoshino.wenku8reader.ui.navigation.Routes
import com.hoshino.wenku8reader.ui.reader.ReaderScreen
import com.hoshino.wenku8reader.ui.settings.CustomizationScreen
import com.hoshino.wenku8reader.ui.settings.SettingsPage
import com.hoshino.wenku8reader.ui.settings.AppearanceSettingsPage
import com.hoshino.wenku8reader.ui.settings.NetworkSettingsPage
import com.hoshino.wenku8reader.ui.settings.UpdateSettingsPage
import com.hoshino.wenku8reader.ui.settings.ExperimentalSettingsPage
import com.hoshino.wenku8reader.ui.shelf.ShelfManageScreen
import com.hoshino.wenku8reader.ui.shelf.ShelfUpdatesScreen
import com.hoshino.wenku8reader.ui.shelf.ShelfUpdatesViewModel
import com.hoshino.wenku8reader.ui.account.AccountScreen
import com.hoshino.wenku8reader.ui.settings.StorageSettingsPage
import com.hoshino.wenku8reader.ui.stats.ReadingStatsScreen
import com.hoshino.wenku8reader.ui.toc.TocScreen
import com.hoshino.wenku8reader.ui.update.UpdateDialogHost
import com.hoshino.wenku8reader.ui.theme.isMiuixStyle
import com.hoshino.wenku8reader.ui.components.isMiuixGlassSupported
import com.hoshino.wenku8reader.ui.miuix.MiuixSettingsPage
import com.hoshino.wenku8reader.ui.miuix.MiuixShelfManagePage
import com.hoshino.wenku8reader.ui.miuix.MiuixAccountPage
import com.hoshino.wenku8reader.ui.miuix.MiuixStoragePage
import com.hoshino.wenku8reader.ui.miuix.MiuixBookcasePage
import com.hoshino.wenku8reader.ui.miuix.MiuixAppearancePage
import com.hoshino.wenku8reader.ui.miuix.MiuixNetworkPage
import com.hoshino.wenku8reader.ui.miuix.MiuixUpdatePage
import com.hoshino.wenku8reader.ui.miuix.MiuixExperimentalPage
import com.hoshino.wenku8reader.ui.miuix.MiuixCustomizationPage
import com.hoshino.wenku8reader.ui.miuix.MiuixUpdateDialog
import com.hoshino.wenku8reader.ui.miuix.MiuixExplorePage
import com.hoshino.wenku8reader.ui.miuix.MiuixSearchPage
import com.hoshino.wenku8reader.ui.miuix.MiuixDetailPage
import com.hoshino.wenku8reader.ui.miuix.MiuixTocPage
import com.hoshino.wenku8reader.ui.miuix.MiuixAuthorBooksPage
import com.hoshino.wenku8reader.ui.miuix.MiuixTagBooksPage
import com.hoshino.wenku8reader.ui.miuix.MiuixStatsPage
import com.hoshino.wenku8reader.ui.miuix.MiuixDownloadsPage
import com.hoshino.wenku8reader.ui.miuix.MiuixAboutPage
import com.hoshino.wenku8reader.ui.miuix.LocalFloatingBarInset
import com.hoshino.wenku8reader.ui.miuix.MiuixMainNavigationRail
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.NavigationBar as MiuixNavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem as MiuixNavigationBarItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** 启动更新检查的延迟：等首屏稳定后再发起，避免与启动渲染/首屏请求竞争网络与主线程。 */
private const val STARTUP_UPDATE_CHECK_DELAY_MS = 2000L

/** Pad 上主内容区的最大宽度；阅读器在 ReaderScreen 内另有更窄的正文宽度约束。 */
private val PadContentMaxWidth = 1200.dp

/**
 * 应用外壳。参考 SukiSU-Ultra：
 * - 主界面三个 Tab 用 HorizontalPager 承载，底栏点击以弹簧动画滑动切换（[MainPagerState]）；
 * - 详情 / 阅读器 / 下载 / 标签等子页走 NavHost 导航栈（自带顶栏，无底栏）；
 * - 在非首个 Tab 时按返回键先回首个 Tab，再回退导航栈。
 */
@Composable
fun MainScaffold() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val isMain = route == Routes.MAIN

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { TABS.size })
    val mainPagerState = rememberMainPagerState(pagerState)

    LaunchedEffect(pagerState.currentPage) {
        mainPagerState.syncPage()
    }

    // 启动时按设置检查更新（静默，有新版本才弹窗）
    val appContext = LocalContext.current.applicationContext as Wenku8Application
    val container = appContext.container
    // 底栏形态与液态玻璃来自设置（MD3 与 MIUIX 风格均支持，平板宽度仍用侧边栏）。
    // 这里刻意**只订阅需要的两个布尔**：原来直接 collect 整份 ReaderSettingsState，
    // 于是阅读器里拖一次字号滑杆（走同一个 StateFlow）也会让整个 Scaffold + NavHost 重组。
    // map + distinctUntilChanged 之后，只有这两个开关变化才会触发重组。
    val barStyle by remember(container) {
        container.readerSettings.flow
            .map { it.effectiveFloatingBottomBar to it.effectiveBottomBarGlass }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = container.readerSettings.flow.value.let {
        it.effectiveFloatingBottomBar to it.effectiveBottomBarGlass
    })
    val floatingBarRequested = barStyle.first
    // 悬浮胶囊现在浮在手势条之上（底栏自己加了 navigationBarsPadding），
    // 因此滚动内容的底部余量要把系统导航栏高度一并算进去，最后一项才不会被压住。
    val navigationBarsBottom = WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding()
    // 模糊源：内容由 NavHost 上的 `Modifier.layerBackdrop(backdrop)` 录制。
    //
    // 两个**不要踩的坑**（都验证过）：
    // 1) 不要把 `rememberLayerBackdrop { … drawContent() … }` 与"包裹消费者（底栏）的
    //    layerBackdrop 修饰符"同时使用：那条链会构成渲染树自引用，hwui 在
    //    RenderNode::prepareTreeImpl 里无限递归，实测直接让应用启动即闪退
    //    （crash buffer 里数百层 prepareTreeImpl/SkiaDisplayList 交替）。
    // 2) 消费者（底栏）必须留在被录制层**之外**，否则同样会自我引用。
    val backdrop = rememberLayerBackdrop()
    val updateState by container.updateCenter.state.collectAsStateWithLifecycle()

    // 书架更新通知：容器级共享 VM（探索页红点 + 通知页共用同一份状态）。
    // 回到前台时按 6 小时去抖自动检查（VM 内部节流）。
    val shelfUpdatesVm: ShelfUpdatesViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val shelfUpdatesUi by shelfUpdatesVm.ui.collectAsStateWithLifecycle()
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                shelfUpdatesVm.onForeground()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        delay(STARTUP_UPDATE_CHECK_DELAY_MS)
        // 必须读取**最新**的设置值：原实现在此读取的是 LaunchedEffect(Unit) 首次组合时
        // 捕获的旧快照，导致用户在延迟窗口内关掉「启动检查」仍会被检查（反之亦然）。
        // 更新中心保证"每次进程启动只检查一次"（见 UpdateCenter.check），此处延迟只为避让首屏竞争。
        if (container.readerSettings.flow.value.checkUpdatesOnStartup) {
            container.updateCenter.check(manual = false)
        }
    }
    // 更新弹窗也按风格二选一：MIUIX 用 miuix WindowDialog，Material 用 M3 AlertDialog
    if (isMiuixStyle()) {
        MiuixUpdateDialog(
            state = updateState,
            currentVersionName = container.updateCenter.currentVersionName,
            onUpdate = container.updateCenter::download,
            onLater = container.updateCenter::later,
            onSkip = container.updateCenter::skip,
        )
    } else {
        UpdateDialogHost(
            state = updateState,
            currentVersionName = container.updateCenter.currentVersionName,
            onUpdate = container.updateCenter::download,
            onLater = container.updateCenter::later,
            onSkip = container.updateCenter::skip,
        )
    }

    BackHandler(enabled = isMain && pagerState.currentPage != 0) {
        mainPagerState.animateToPage(0)
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val usesPadNavigation = windowWidthClass(maxWidth).usesSideNavigation
        val showSideNavigation = usesPadNavigation && route != Routes.READER
        val showFloatingBar = floatingBarRequested && !usesPadNavigation
        val glassEnabled = showFloatingBar && barStyle.second && isMiuixGlassSupported
        val selectMainTab: (Int) -> Unit = { index ->
            if (!isMain) nav.popBackStack(Routes.MAIN, inclusive = false)
            if (index != mainPagerState.selectedPage) mainPagerState.animateToPage(index)
        }

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            bottomBar = {
                // 平板宽度改用左侧 NavigationRail；悬浮底栏仍只属于手机形态。
                // 悬浮底栏不占用 bottomBar 槽位，否则胶囊与 inset 会在内容下方留下空白带。
                if (isMain && !usesPadNavigation && !showFloatingBar) {
                    MainBottomBar(
                        mainPagerState = mainPagerState,
                    )
                }
            },
        ) { inner ->
            // 页面切换动效统一取自主题的 motion scheme：
            // Expressive 主题下是带弹性空间感的滑动，标准主题下自动退化为线性过渡。
            val motion = MaterialTheme.motionScheme
            Row(Modifier.fillMaxSize()) {
                if (showSideNavigation) {
                    if (isMiuixStyle()) {
                        MiuixMainNavigationRail(
                            selectedPage = mainPagerState.selectedPage,
                            onSelect = selectMainTab,
                        )
                    } else {
                        MainNavigationRail(
                            selectedPage = mainPagerState.selectedPage,
                            onSelect = selectMainTab,
                        )
                    }
                }
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = nav,
                        startDestination = Routes.MAIN,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .then(
                                if (showSideNavigation) {
                                    Modifier.widthIn(max = PadContentMaxWidth).fillMaxHeight()
                                } else {
                                    Modifier.fillMaxSize()
                                },
                            )
                            .padding(bottom = inner.calculateBottomPadding())
                            // 模糊源只登记页面内容；底栏（消费者）在外层 Box 里，不在这一层内，
                            // 避免"自己模糊自己"的渲染树自引用（见 backdrop 处的说明）。
                            .then(if (glassEnabled) Modifier.layerBackdrop(backdrop) else Modifier),
                        enterTransition = {
                            fadeIn(motion.defaultEffectsSpec()) +
                                slideInHorizontally(motion.defaultSpatialSpec()) { it / 4 }
                        },
                        exitTransition = { fadeOut(motion.fastEffectsSpec()) },
                        popEnterTransition = { fadeIn(motion.defaultEffectsSpec()) },
                        popExitTransition = {
                            fadeOut(motion.fastEffectsSpec()) +
                                slideOutHorizontally(motion.fastSpatialSpec()) { it / 4 }
                        },
                    ) {
            composable(Routes.MAIN) {
                        MainPagerScreen(
                    pagerState = pagerState,
                    floatingBarInset = if (showFloatingBar) 88.dp + navigationBarsBottom else 0.dp,
                    onOpenBook = { id -> nav.navigate(Routes.detail(id)) },
                    onOpenTag = { tag -> nav.navigate(Routes.tag(tag)) },
                    onOpenDownloads = {
                        nav.navigate(Routes.DOWNLOADS) { launchSingleTop = true }
                    },
                    onSearch = { keyword, byAuthor ->
                        nav.navigate(Routes.search(keyword, byAuthor))
                    },
                    onOpenStats = { nav.navigate(Routes.STATS) { launchSingleTop = true } },
                    onOpenShelfManage = { nav.navigate(Routes.SHELF_MANAGE) { launchSingleTop = true } },
                    onOpenCustom = { nav.navigate(Routes.SETTINGS_CUSTOM) },
                    onOpenAbout = { nav.navigate(Routes.ABOUT) },
                    onOpenStorageSettings = { nav.navigate(Routes.STORAGE_SETTINGS) },
                    // 设置分类入口（PiliPlus 模式：主页只放分类，具体设置在二级页）
                    onOpenAppearance = { nav.navigate(Routes.SETTINGS_APPEARANCE) },
                    onOpenNetwork = { nav.navigate(Routes.SETTINGS_NETWORK) },
                    onOpenUpdate = { nav.navigate(Routes.SETTINGS_UPDATE) },
                    onOpenExperimental = { nav.navigate(Routes.SETTINGS_EXPERIMENTAL) },
                    onOpenAccount = { nav.navigate(Routes.ACCOUNT) { launchSingleTop = true } },
                    onOpenUpdates = {
                        nav.navigate(Routes.SHELF_UPDATES) { launchSingleTop = true }
                    },
                    unreadUpdates = shelfUpdatesUi.unreadCount,
                )
            }
            composable(
                Routes.SEARCH,
                arguments = listOf(
                    navArgument("keyword") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument("byAuthor") {
                        type = NavType.BoolType
                        defaultValue = false
                    },
                ),
            ) { entry ->
                val keyword = android.net.Uri.decode(
                    entry.arguments?.getString("keyword") ?: "",
                )
                val byAuthor = entry.arguments?.getBoolean("byAuthor") ?: false
                if (isMiuixStyle()) {
                    MiuixSearchPage(
                        initialKeyword = keyword,
                        initialByAuthor = byAuthor,
                        onBack = { nav.popBackStack() },
                        onOpenBook = { id -> nav.navigate(Routes.detail(id)) },
                    )
                } else {
                    SearchScreen(
                        initialKeyword = keyword,
                        initialByAuthor = byAuthor,
                        onBack = { nav.popBackStack() },
                        onOpenBook = { id -> nav.navigate(Routes.detail(id)) },
                    )
                }
            }
            composable(Routes.STATS) {
                if (isMiuixStyle()) {
                    MiuixStatsPage(
                        onBack = { nav.popBackStack() },
                        onOpenBook = { id -> nav.navigate(Routes.detail(id)) },
                    )
                } else {
                    ReadingStatsScreen(
                        onBack = { nav.popBackStack() },
                        onOpenBook = { id -> nav.navigate(Routes.detail(id)) },
                    )
                }
            }
            composable(Routes.SETTINGS_CUSTOM) {
                // MIUIX 模式使用完全独立的 miuix 阅读设置页（不复用 Material 版）
                if (isMiuixStyle()) {
                    MiuixCustomizationPage(onBack = { nav.popBackStack() })
                } else {
                    CustomizationScreen(onBack = { nav.popBackStack() })
                }
            }
            composable(Routes.STORAGE_SETTINGS) {
                // MIUIX 模式使用完全独立的 miuix 存储页（不复用 Material 版）
                if (isMiuixStyle()) {
                    MiuixStoragePage(onBack = { nav.popBackStack() })
                } else {
                    StorageSettingsPage(onBack = { nav.popBackStack() })
                }
            }
            // 设置分类二级页：同一路由按风格走各自独立的实现
            composable(Routes.SETTINGS_APPEARANCE) {
                if (isMiuixStyle()) {
                    MiuixAppearancePage(onBack = { nav.popBackStack() })
                } else {
                    AppearanceSettingsPage(onBack = { nav.popBackStack() })
                }
            }
            composable(Routes.SETTINGS_NETWORK) {
                if (isMiuixStyle()) {
                    MiuixNetworkPage(onBack = { nav.popBackStack() })
                } else {
                    NetworkSettingsPage(onBack = { nav.popBackStack() })
                }
            }
            composable(Routes.SETTINGS_UPDATE) {
                if (isMiuixStyle()) {
                    MiuixUpdatePage(onBack = { nav.popBackStack() })
                } else {
                    UpdateSettingsPage(onBack = { nav.popBackStack() })
                }
            }
            composable(Routes.SETTINGS_EXPERIMENTAL) {
                if (isMiuixStyle()) {
                    MiuixExperimentalPage(onBack = { nav.popBackStack() })
                } else {
                    ExperimentalSettingsPage(onBack = { nav.popBackStack() })
                }
            }
            composable(Routes.SHELF_MANAGE) {
                // 与设置页同一口径：MIUIX 走完全独立的 miuix 实现，只共用 ViewModel
                if (isMiuixStyle()) {
                    MiuixShelfManagePage(onBack = { nav.popBackStack() })
                } else {
                    ShelfManageScreen(onBack = { nav.popBackStack() })
                }
            }
            composable(Routes.SHELF_UPDATES) {
                ShelfUpdatesScreen(
                    onBack = { nav.popBackStack() },
                    onOpenBook = { id -> nav.navigate(Routes.detail(id)) },
                    vm = shelfUpdatesVm,
                )
            }
            composable(Routes.ACCOUNT) {
                // 与设置页同一口径：MIUIX 走完全独立的 miuix 实现，只共用 ViewModel
                if (isMiuixStyle()) {
                    MiuixAccountPage(onBack = { nav.popBackStack() })
                } else {
                    AccountScreen(onBack = { nav.popBackStack() })
                }
            }
            composable(Routes.ABOUT) {
                if (isMiuixStyle()) {
                    MiuixAboutPage(onBack = { nav.popBackStack() })
                } else {
                    AboutScreen(onBack = { nav.popBackStack() })
                }
            }
            composable(
                Routes.TAG,
                arguments = listOf(navArgument("tag") { type = NavType.StringType }),
            ) { entry ->
                val tag = android.net.Uri.decode(entry.arguments?.getString("tag") ?: "")
                if (isMiuixStyle()) {
                    MiuixTagBooksPage(
                        onBack = { nav.popBackStack() },
                        onOpenBook = { id -> nav.navigate(Routes.detail(id)) },
                    )
                } else {
                    TagBooksScreen(
                        onBack = { nav.popBackStack() },
                        onOpenBook = { id -> nav.navigate(Routes.detail(id)) },
                    )
                }
            }
            composable(Routes.DOWNLOADS) {
                if (isMiuixStyle()) {
                    MiuixDownloadsPage(onBack = { nav.popBackStack() })
                } else {
                    DownloadsScreen(onBack = { nav.popBackStack() })
                }
            }
            composable(
                Routes.AUTHOR,
                arguments = listOf(navArgument("name") { type = NavType.StringType }),
            ) { entry ->
                val name = android.net.Uri.decode(entry.arguments?.getString("name") ?: "")
                if (isMiuixStyle()) {
                    MiuixAuthorBooksPage(
                        authorName = name,
                        onBack = { nav.popBackStack() },
                        onOpenBook = { id -> nav.navigate(Routes.detail(id)) },
                    )
                } else {
                    AuthorBooksScreen(
                        authorName = name,
                        onBack = { nav.popBackStack() },
                        onOpenBook = { id -> nav.navigate(Routes.detail(id)) },
                    )
                }
            }
            composable(
                Routes.TOC,
                arguments = listOf(navArgument("id") { type = NavType.IntType }),
            ) { entry ->
                val id = entry.arguments?.getInt("id") ?: 0
                if (isMiuixStyle()) {
                    MiuixTocPage(
                        onBack = { nav.popBackStack() },
                        onOpenChapter = { bookId, cid -> nav.navigate(Routes.reader(bookId, cid)) },
                    )
                } else {
                    TocScreen(
                        onBack = { nav.popBackStack() },
                        onOpenChapter = { bookId, cid -> nav.navigate(Routes.reader(bookId, cid)) },
                    )
                }
            }
            composable(
                Routes.DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.IntType }),
            ) { entry ->
                val id = entry.arguments?.getInt("id") ?: 0
                if (isMiuixStyle()) {
                    MiuixDetailPage(
                        onBack = { nav.popBackStack() },
                        onRead = { bookId -> nav.navigate(Routes.reader(bookId)) },
                        onOpenAuthor = { name -> nav.navigate(Routes.author(name)) },
                        onOpenTag = { tag -> nav.navigate(Routes.tag(tag)) },
                        onOpenToc = { bookId -> nav.navigate(Routes.toc(bookId)) },
                    )
                } else {
                    DetailScreen(
                        onBack = { nav.popBackStack() },
                        onRead = { bookId -> nav.navigate(Routes.reader(bookId)) },
                        onOpenAuthor = { name -> nav.navigate(Routes.author(name)) },
                        onOpenTag = { tag -> nav.navigate(Routes.tag(tag)) },
                        onOpenToc = { bookId -> nav.navigate(Routes.toc(bookId)) },
                    )
                }
            }
            composable(
                Routes.READER,
                arguments = listOf(
                    navArgument("id") { type = NavType.IntType },
                    navArgument("cid") { type = NavType.StringType; nullable = true; defaultValue = null },
                ),
            ) {
                ReaderScreen(onBack = { nav.popBackStack() })
            }
        }
                    // 悬浮底栏：覆盖在内容之上——玻璃模糊采样的正是它背后的页面内容
                    if (isMain && showFloatingBar) {
                        val barModifier = Modifier
                            .align(Alignment.BottomCenter)
                            // 浮在手势条之上（HyperOS 的做法）
                            .navigationBarsPadding()
                        if (isMiuixStyle()) {
                            MiuixMainFloatingBar(
                                mainPagerState = mainPagerState,
                                backdrop = backdrop,
                                glassEnabled = glassEnabled,
                                modifier = barModifier,
                            )
                        } else {
                            MaterialMainFloatingBar(
                                mainPagerState = mainPagerState,
                                backdrop = backdrop,
                                glassEnabled = glassEnabled,
                                modifier = barModifier,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 三个主 Tab 的分页载体。 */
@Composable
private fun MainPagerScreen(
    pagerState: PagerState,
    /** 悬浮底栏覆盖在内容之上时，各页把它加进**滚动内容**的底部内边距（见 LocalFloatingBarInset）。 */
    floatingBarInset: Dp = 0.dp,
    onOpenBook: (Int) -> Unit,
    onOpenTag: (String) -> Unit,
    onOpenDownloads: () -> Unit,
    onSearch: (String, Boolean) -> Unit,
    onOpenStats: () -> Unit,
    onOpenCustom: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenStorageSettings: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenUpdate: () -> Unit,
    onOpenExperimental: () -> Unit,
    onOpenShelfManage: () -> Unit,
    onOpenAccount: () -> Unit,
    onOpenUpdates: () -> Unit = {},
    unreadUpdates: Int = 0,
) {
    CompositionLocalProvider(LocalFloatingBarInset provides floatingBarInset) {
    HorizontalPager(
        state = pagerState,
        // 只预组合相邻 1 页：原值 2 会让三个主 Tab 在启动瞬间**同时组合**，
        // Explore/Bookcase/Settings 的 LaunchedEffect 与 ViewModel 一并初始化
        //（含书架的全量 JSON 读取与设置页的缓存统计），明显拖慢冷启动。
        beyondViewportPageCount = 1,
    ) { page ->
        when (page) {
            0 ->
                // MIUIX 模式下探索页是独立的 miuix 实现
                if (isMiuixStyle()) {
                    MiuixExplorePage(
                        onOpenBook = onOpenBook,
                        onOpenTag = onOpenTag,
                        onOpenDownloads = onOpenDownloads,
                        onSearch = onSearch,
                        onOpenUpdates = onOpenUpdates,
                        unreadUpdates = unreadUpdates,
                    )
                } else {
                    ExplorePage(
                        onOpenBook = onOpenBook,
                        onOpenTag = onOpenTag,
                        onOpenDownloads = onOpenDownloads,
                        onSearch = onSearch,
                        onOpenUpdates = onOpenUpdates,
                        unreadUpdates = unreadUpdates,
                    )
                }
            1 ->
                // MIUIX 模式下书架是独立的 miuix 实现
                if (isMiuixStyle()) {
                    MiuixBookcasePage(
                        onOpenBook = onOpenBook,
                        onOpenDownloads = onOpenDownloads,
                        onOpenStats = onOpenStats,
                        onOpenShelfManage = onOpenShelfManage,
                    )
                } else {
                    BookcasePage(
                        onOpenBook = onOpenBook,
                        onOpenDownloads = onOpenDownloads,
                        onOpenStats = onOpenStats,
                        onOpenShelfManage = onOpenShelfManage,
                    )
                }
            2 ->
                // MIUIX 模式下设置页是独立的 miuix 实现（不与 Material 版共用任何 UI 代码）
                if (isMiuixStyle()) {
                    MiuixSettingsPage(
                        onOpenAppearance = onOpenAppearance,
                        onOpenReading = onOpenCustom,
                        onOpenNetwork = onOpenNetwork,
                        onOpenUpdate = onOpenUpdate,
                        onOpenStorageSettings = onOpenStorageSettings,
                        onOpenExperimental = onOpenExperimental,
                        onOpenDownloads = onOpenDownloads,
                        onOpenAbout = onOpenAbout,
                        onOpenAccount = onOpenAccount,
                    )
                } else {
                    SettingsPage(
                        onOpenAppearance = onOpenAppearance,
                        onOpenReading = onOpenCustom,
                        onOpenNetwork = onOpenNetwork,
                        onOpenUpdate = onOpenUpdate,
                        onOpenExperimental = onOpenExperimental,
                        onOpenDownloads = onOpenDownloads,
                        onOpenAbout = onOpenAbout,
                        onOpenStorageSettings = onOpenStorageSettings,
                        onOpenAccount = onOpenAccount,
                    )
                }
            // 显式兜底：新增 Tab 时若忘记补分支，这里会立刻暴露而不是静默渲染空白页
            else -> error("未知的 Tab 索引：$page（TABS 与 when 分支不一致）")
        }
    }
    }
}

/**
 * 固定底栏（未开启悬浮底栏时使用）：
 * - Material 3 风格 → M3 `NavigationBar`；
 * - MIUIX 风格 → miuix `NavigationBar`。
 *
 * 悬浮形态（胶囊 + 可选液态玻璃）作为**覆盖层**绘制在内容之上（外层 Box 里的
 * [MiuixMainFloatingBar] / `MaterialMainFloatingBar`），胶囊浮在内容上方才能做
 * "对背后内容的实时模糊+折射"，不占 bottomBar 槽位也不会在底部留下空白带。
 * 切换选中页统一走弹簧动画（[MainPagerState.animateToPage]）。
 */
@Composable
private fun MainBottomBar(
    mainPagerState: MainPagerState,
) {
    if (isMiuixStyle()) {
        MiuixNavigationBar {
            TABS.forEachIndexed { index, dest ->
                val selected = mainPagerState.selectedPage == index
                MiuixNavigationBarItem(
                    selected = selected,
                    onClick = {
                        if (!selected) mainPagerState.animateToPage(index)
                    },
                    icon = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    label = stringResource(dest.labelRes),
                )
            }
        }
        return
    }
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        windowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
    ) {
        TABS.forEachIndexed { index, dest ->
            val selected = mainPagerState.selectedPage == index
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (!selected) {
                        mainPagerState.animateToPage(index)
                    }
                },
                icon = {
                    Icon(
                        if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = stringResource(dest.labelRes),
                    )
                },
                label = {
                    Text(
                        stringResource(dest.labelRes),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

/** Material 3 navigation rail for medium/expanded windows. */
@Composable
private fun MainNavigationRail(
    selectedPage: Int,
    onSelect: (Int) -> Unit,
) {
    NavigationRail(
        modifier = Modifier
            .fillMaxHeight()
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Horizontal +
                        WindowInsetsSides.Top +
                        WindowInsetsSides.Bottom,
                ),
            ),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        header = {
            Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                Icon(
                    Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = stringResource(R.string.app_name),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        },
    ) {
        TABS.forEachIndexed { index, destination ->
            val selected = selectedPage == index
            NavigationRailItem(
                selected = selected,
                onClick = { onSelect(index) },
                icon = {
                    Icon(
                        if (selected) destination.selectedIcon else destination.unselectedIcon,
                        contentDescription = stringResource(destination.labelRes),
                    )
                },
                label = {
                    Text(
                        stringResource(destination.labelRes),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}
