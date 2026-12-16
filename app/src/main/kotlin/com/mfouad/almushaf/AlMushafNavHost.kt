package com.mfouad.almushaf

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.mfouad.almushaf.core.designsystem.AppIcons
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.LocalAnimatedVisibilityScope
import com.mfouad.almushaf.core.designsystem.LocalSharedTransitionScope
import com.mfouad.almushaf.core.designsystem.Motion
import com.mfouad.almushaf.feature.audio.AudioRoute
import com.mfouad.almushaf.feature.plans.CarModeRoute
import com.mfouad.almushaf.feature.plans.CarModeScreen
import com.mfouad.almushaf.feature.plans.PlanRoute
import com.mfouad.almushaf.feature.plans.PlanScreen
import com.mfouad.almushaf.feature.plans.PlansHomeSection
import androidx.navigation.toRoute
import com.mfouad.almushaf.feature.audio.CastButton
import com.mfouad.almushaf.feature.audio.DownloadsRoute
import com.mfouad.almushaf.feature.audio.DownloadsScreen
import com.mfouad.almushaf.feature.audio.MiniPlayer
import com.mfouad.almushaf.feature.audio.ReciterRoute
import com.mfouad.almushaf.feature.audio.ReciterScreen
import com.mfouad.almushaf.feature.audio.RecitersScreen
import com.mfouad.almushaf.feature.home.HomeRoute
import com.mfouad.almushaf.feature.home.HomeScreen
import com.mfouad.almushaf.feature.index.IndexRoute
import com.mfouad.almushaf.feature.index.IndexScreen
import com.mfouad.almushaf.feature.khatmah.KhatmahRoute
import com.mfouad.almushaf.feature.khatmah.KhatmahScreen
import com.mfouad.almushaf.feature.memorize.MemorizeRoute
import com.mfouad.almushaf.feature.memorize.MemorizeScreen
import com.mfouad.almushaf.feature.memorize.QuizRoute
import com.mfouad.almushaf.feature.memorize.QuizScreen
import com.mfouad.almushaf.feature.memorize.ReviewRoute
import com.mfouad.almushaf.feature.memorize.ReviewScreen
import com.mfouad.almushaf.feature.reminders.RemindersRoute
import com.mfouad.almushaf.feature.reminders.RemindersScreen
import com.mfouad.almushaf.feature.reader.ReaderRoute
import com.mfouad.almushaf.feature.reader.ReaderScreen
import com.mfouad.almushaf.feature.search.SearchRoute
import com.mfouad.almushaf.feature.search.SearchScreen
import com.mfouad.almushaf.core.data.SearchMode
import com.mfouad.almushaf.feature.settings.AboutRoute
import com.mfouad.almushaf.feature.tafsir.LibraryRoute
import com.mfouad.almushaf.feature.tajweed.TajweedLegend
import com.mfouad.almushaf.feature.tajweed.TajweedRoute
import com.mfouad.almushaf.feature.tajweed.TajweedRuleSheet
import com.mfouad.almushaf.feature.tajweed.TajweedScreen
import com.mfouad.almushaf.feature.tafsir.LibraryScreen
import com.mfouad.almushaf.feature.tafsir.TafsirSheet
import com.mfouad.almushaf.feature.tafsir.TafsirSidePane
import com.mfouad.almushaf.feature.wordtools.WordSheet
import com.mfouad.almushaf.feature.settings.AboutScreen
import com.mfouad.almushaf.feature.settings.SettingsRoute
import com.mfouad.almushaf.feature.settings.SettingsScreen

private data class TopLevel(val route: Any, val label: Int, val icon: ImageVector, val filled: ImageVector, val tag: String)

private val topLevel = listOf(
    TopLevel(HomeRoute, R.string.nav_home, AppIcons.Home, AppIcons.HomeFilled, "nav_home"),
    TopLevel(IndexRoute(), R.string.nav_index, AppIcons.Index, AppIcons.IndexFilled, "nav_index"),
    // Not a tab: opens the mushaf at the last place read.
    TopLevel(ReaderRoute(), R.string.nav_mushaf, AppIcons.Mushaf, AppIcons.Mushaf, "nav_mushaf"),
    // Search, memorisation, recitations, khatmat and statistics are tiles of this section.
    TopLevel(ToolsRoute, R.string.nav_tools, AppIcons.Tools, AppIcons.ToolsFilled, "nav_tools"),
    TopLevel(SettingsRoute, R.string.nav_settings, AppIcons.Settings, AppIcons.SettingsFilled, "nav_settings"),
)

/** A destination that tells its content which visibility scope it is drawn in, for shared elements. */
private inline fun <reified T : Any> androidx.navigation.NavGraphBuilder.screen(
    noinline content: @Composable androidx.compose.animation.AnimatedContentScope.(androidx.navigation.NavBackStackEntry) -> Unit,
) = composable<T> { entry ->
    androidx.compose.runtime.CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) { content(entry) }
}

@Composable
fun AlMushafNavHost(link: AppLink? = null, onLinkHandled: () -> Unit = {}) {
    val navController = rememberNavController()
    val playerExpanded = androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }

    // A reminder or widget asked for a specific place.
    LaunchedEffect(link) {
        if (link != null) {
            when (link) {
                is AppLink.Wird -> if (link.page != null) navController.openReader(ReaderRoute(page = link.page)) else navController.navigate(KhatmahRoute)
                AppLink.Kahf -> navController.openReader(ReaderRoute(surah = 18))
                AppLink.Review -> navController.navigate(MemorizeRoute) { launchSingleTop = true }
                AppLink.ContinueReading -> navController.openReader(ReaderRoute())
                is AppLink.Ayah -> navController.openReader(ReaderRoute(surah = link.surah, ayah = link.ayah))
                AppLink.Index -> navController.navigateTopLevel(IndexRoute())
                AppLink.Search -> navController.navigateTopLevel(SearchRoute())
                AppLink.Recitations -> navController.navigateTopLevel(AudioRoute)
                is AppLink.Plan -> navController.navigate(PlanRoute(link.planId)) { launchSingleTop = true }
                AppLink.CarMode -> navController.navigate(CarModeRoute()) { launchSingleTop = true }
            }
            onLinkHandled()
        }
    }
    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination
    // Search and Recitations are opened from Tools (or Home) but keep the bar, as the sections do.
    val showBar = destination != null && !destination.hasRoute(ReaderRoute::class) &&
        (topLevel.any { destination.hasRoute(it.route::class) } || isUnderTools(destination))

    // Tablets and unfolded phones: a rail at the side instead of the bottom bar, and lists kept
    // to a comfortable reading width instead of stretching across the screen.
    val wide = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600
    // A phone on its side has just enough height for the five sections, with less room between them.
    val railGap = if (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 480) 0.dp else 6.dp
    val inReader = destination?.hasRoute(ReaderRoute::class) == true
    // These draw to every edge themselves and keep their own content clear of bars and cutout.
    val fullBleed = inReader || destination?.hasRoute(CarModeRoute::class) == true
    val openTopLevel: (TopLevel) -> Unit = { item ->
        if (item.route is ReaderRoute) navController.navigate(ReaderRoute()) else navController.navigateTopLevel(item.route)
    }

    // The long-press menu of the bar's centre button.
    val openShortcut: (MushafShortcut) -> Unit = { shortcut ->
        when (shortcut) {
            MushafShortcut.LAST_READ -> navController.openReader(ReaderRoute())
            MushafShortcut.BOOKMARKS -> navController.navigateTopLevel(IndexRoute(tab = 5))
            MushafShortcut.GO_TO -> navController.navigateTopLevel(IndexRoute(jump = true))
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(
        com.mfouad.almushaf.feature.audio.LocalOpenCarMode provides { navController.navigate(CarModeRoute()) { launchSingleTop = true } },
    ) {
    // One shared-transition layout for the whole app: the page miniature grows into the reader,
    // and the mini player into the player, across whatever lies between them.
    androidx.compose.animation.SharedTransitionLayout {
    androidx.compose.runtime.CompositionLocalProvider(
        LocalSharedTransitionScope provides this,
        com.mfouad.almushaf.feature.audio.LocalPlayerExpanded provides playerExpanded,
    ) {
    Box(Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        bottomBar = {
            // The bar leaves downwards as the reader opens and returns the same way.
            androidx.compose.animation.AnimatedVisibility(
                visible = showBar,
                enter = androidx.compose.animation.slideInVertically(Motion.spatial()) { it } + fadeIn(Motion.fade()),
                exit = androidx.compose.animation.slideOutVertically(Motion.fade()) { it } + fadeOut(Motion.quick()),
            ) {
                Column {
                    // When something is playing, the mini player keeps clear of the rise around the
                    // bar's centre button, which reaches up into this column.
                    MiniPlayer(
                        Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            // Beside the rail, not under it: the rail needs its whole height.
                            .then(if (wide) Modifier.padding(start = RailWidth) else Modifier.padding(bottom = 16.dp)),
                    )
                    // The bar leaves room for the system's own under its sections; without it,
                    // that room is kept here, for the mini player and the lists alike.
                    if (wide) Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                    else MainNavBar(destination, openTopLevel, openShortcut)
                }
            }
        },
    ) { padding ->
      androidx.compose.foundation.layout.Row(Modifier.fillMaxSize()) {
        if (wide && showBar) {
            androidx.compose.material3.NavigationRail(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.testTag("nav_rail"),
            ) {
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                topLevel.forEach { item ->
                    val selected = destination?.hasRoute(item.route::class) == true ||
                        (item.route is ToolsRoute && destination != null && isUnderTools(destination))
                    androidx.compose.material3.NavigationRailItem(
                        selected = selected,
                        onClick = { openTopLevel(item) },
                        icon = { Icon(if (selected) item.filled else item.icon, null) },
                        label = { Text(stringResource(item.label), maxLines = 1) },
                        colors = androidx.compose.material3.NavigationRailItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.padding(vertical = railGap).testTag(item.tag),
                    )
                }
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            }
        }
        // In landscape the cutout and the three-button bar are at the sides: every screen is kept
        // clear of them here, once. The rail already stands clear of its own side.
        val sides = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
        val clear = when {
            fullBleed -> Modifier
            wide && showBar -> Modifier
                .consumeWindowInsets(sides.only(WindowInsetsSides.Start))
                .windowInsetsPadding(sides.only(WindowInsetsSides.End))
            else -> Modifier.windowInsetsPadding(sides)
        }
        androidx.compose.foundation.layout.Box(Modifier.weight(1f).fillMaxHeight().then(clear), contentAlignment = androidx.compose.ui.Alignment.TopCenter) {
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            // The mushaf and car mode use the whole screen; everything else keeps a readable width.
            modifier = if (fullBleed) Modifier.fillMaxSize() else Modifier.fillMaxHeight().widthIn(max = 840.dp).fillMaxWidth(),
            // Sections of the bar cross-fade; a screen opened from one rises a little as it fades in
            // and sinks as it leaves, so going deeper and coming back feel like different moves.
            enterTransition = {
                if (isTopLevel(targetState.destination)) fadeIn(Motion.fade())
                else fadeIn(Motion.fade()) + androidx.compose.animation.slideInVertically(Motion.emphasized()) { it / 24 }
            },
            exitTransition = { fadeOut(Motion.quick()) },
            popEnterTransition = { fadeIn(Motion.fade()) },
            popExitTransition = {
                if (isTopLevel(initialState.destination)) fadeOut(Motion.quick())
                else fadeOut(Motion.quick()) + androidx.compose.animation.slideOutVertically(Motion.fade()) { it / 24 }
            },
        ) {
            // The tour of the app: not shown on a first run, opened from Settings by whoever wants it.
            screen<com.mfouad.almushaf.feature.onboarding.JourneyRoute> {
                com.mfouad.almushaf.feature.onboarding.WelcomeJourneyScreen(onFinish = { navController.popBackStack() })
            }
            screen<HomeRoute> {
                HomeScreen(
                    onContinue = { navController.navigate(ReaderRoute()) },
                    onOpenPage = { navController.navigate(ReaderRoute(page = it)) },
                    onOpenIndex = { tab -> navController.navigateTopLevel(IndexRoute(tab = tab)) },
                    onJump = { navController.navigateTopLevel(IndexRoute(jump = true)) },
                    onOpenKhatmah = { navController.navigate(KhatmahRoute) },
                    onOpenMemorize = { navController.navigate(MemorizeRoute) },
                    onOpenRecitations = { navController.navigateTopLevel(AudioRoute) },
                    onOpenStats = { navController.navigate(com.mfouad.almushaf.feature.stats.StatsRoute) { launchSingleTop = true } },
                    onOpenAyah = { surah, ayah -> navController.navigate(ReaderRoute(surah = surah, ayah = ayah)) },
                    plansSection = {
                        PlansHomeSection(
                            onOpenPlan = { navController.navigate(PlanRoute(it)) },
                            onRead = { page -> navController.navigate(ReaderRoute(page = page)) { launchSingleTop = true } },
                            onListen = { sleep -> if (sleep) navController.navigate(CarModeRoute(sleep = true)) },
                        )
                    },
                    modifier = Modifier.padding(padding).consumeWindowInsets(padding),
                )
            }
            screen<IndexRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<IndexRoute>()
                IndexScreen(
                    initialTab = route.tab,
                    openJump = route.jump,
                    onOpenPage = { navController.openReader(ReaderRoute(page = it)) },
                    onOpenAyah = { surah, ayah -> navController.openReader(ReaderRoute(surah = surah, ayah = ayah)) },
                    modifier = Modifier.padding(padding).consumeWindowInsets(padding),
                )
            }
            screen<SettingsRoute> {
                SettingsScreen(
                    reciterAvatar = { com.mfouad.almushaf.feature.audio.ReciterAvatar(it, size = 40.dp) },
                    carSettings = { com.mfouad.almushaf.feature.plans.CarBluetoothSetting() },
                    onOpenAbout = { navController.navigate(AboutRoute) },
                    onOpenPrivacy = { navController.navigate(com.mfouad.almushaf.feature.settings.PrivacyRoute) },
                    onOpenTour = { navController.navigate(com.mfouad.almushaf.feature.onboarding.JourneyRoute) { launchSingleTop = true } },
                    onOpenLibrary = { navController.navigate(LibraryRoute) },
                    onOpenReminders = { navController.navigate(RemindersRoute) },
                    modifier = Modifier.padding(padding).consumeWindowInsets(padding),
                )
            }
            screen<com.mfouad.almushaf.feature.stats.StatsRoute> {
                com.mfouad.almushaf.feature.stats.StatsScreen(
                    onBack = { navController.popBackStack() },
                    onRead = { navController.navigate(ReaderRoute()) { launchSingleTop = true } },
                )
            }
            screen<KhatmahRoute> {
                KhatmahScreen(
                    onBack = { navController.popBackStack() },
                    onRead = { page -> navController.navigate(ReaderRoute(page = page)) { launchSingleTop = true } },
                    onOpenReminders = { navController.navigate(RemindersRoute) },
                )
            }
            screen<MemorizeRoute> {
                MemorizeScreen(
                    onBack = { navController.popBackStack() },
                    onStartReview = { navController.navigate(ReviewRoute) },
                    onStartQuiz = { navController.navigate(QuizRoute) },
                    onOpenAyah = { surah, ayah -> navController.openReader(ReaderRoute(surah = surah, ayah = ayah)) },
                )
            }
            screen<ReviewRoute> { ReviewScreen(onBack = { navController.popBackStack() }) }
            screen<QuizRoute> { QuizScreen(onBack = { navController.popBackStack() }) }
            screen<PlanRoute> { entry ->
                PlanScreen(
                    planId = entry.toRoute<PlanRoute>().planId,
                    onBack = { navController.popBackStack() },
                    onRead = { page -> navController.navigate(ReaderRoute(page = page)) { launchSingleTop = true } },
                    onListen = { sleep -> if (sleep) navController.navigate(CarModeRoute(sleep = true)) },
                )
            }
            screen<CarModeRoute> { entry ->
                CarModeScreen(sleep = entry.toRoute<CarModeRoute>().sleep, onExit = { navController.popBackStack() })
            }
            screen<TajweedRoute> { TajweedScreen(onBack = { navController.popBackStack() }) }
            screen<RemindersRoute> { RemindersScreen(onBack = { navController.popBackStack() }) }
            screen<LibraryRoute> { LibraryScreen(onBack = { navController.popBackStack() }) }
            screen<com.mfouad.almushaf.feature.settings.PrivacyRoute> {
                com.mfouad.almushaf.feature.settings.PrivacyScreen(onBack = { navController.popBackStack() })
            }
            screen<AboutRoute> { AboutScreen(onBack = { navController.popBackStack() }) }
            screen<com.mfouad.almushaf.feature.audio.ListenRoute> {
                com.mfouad.almushaf.feature.audio.ListenScreen(onBack = { navController.popBackStack() })
            }
            screen<com.mfouad.almushaf.feature.memorize.PageTestRoute> {
                com.mfouad.almushaf.feature.memorize.PageTestScreen(onBack = { navController.popBackStack() })
            }
            screen<ToolsRoute> {
                val toolsContext = androidx.compose.ui.platform.LocalContext.current
                ToolsScreen(
                    onOpen = { tool ->
                        when (tool) {
                            Tool.SEARCH -> navController.navigate(SearchRoute()) { launchSingleTop = true }
                            Tool.MEMORIZE -> navController.navigate(MemorizeRoute) { launchSingleTop = true }
                            Tool.PAGE_TEST -> navController.navigate(com.mfouad.almushaf.feature.memorize.PageTestRoute) { launchSingleTop = true }
                            Tool.RECITATIONS -> navController.navigate(AudioRoute) { launchSingleTop = true }
                            Tool.LISTEN -> navController.navigate(com.mfouad.almushaf.feature.audio.ListenRoute()) { launchSingleTop = true }
                            Tool.KHATMAT -> navController.navigate(KhatmahRoute) { launchSingleTop = true }
                            Tool.STATS -> navController.navigate(com.mfouad.almushaf.feature.stats.StatsRoute) { launchSingleTop = true }
                            Tool.TAJWEED -> navController.navigate(TajweedRoute) { launchSingleTop = true }
                            Tool.REMINDERS -> navController.navigate(RemindersRoute) { launchSingleTop = true }
                            Tool.SHARE_APP -> shareApp(toolsContext)
                        }
                    },
                    modifier = Modifier.padding(padding).consumeWindowInsets(padding),
                )
            }
            screen<SearchRoute> {
                SearchScreen(
                    onOpenAyah = { surah, ayah -> navController.openReader(ReaderRoute(surah = surah, ayah = ayah)) },
                    modifier = Modifier.padding(padding).consumeWindowInsets(padding),
                )
            }
            screen<AudioRoute> {
                RecitersScreen(
                    onOpenReciter = { navController.navigate(ReciterRoute(it)) },
                    onOpenDownloads = { navController.navigate(DownloadsRoute) },
                    modifier = Modifier.padding(padding).consumeWindowInsets(padding),
                )
            }
            screen<ReciterRoute> {
                // Whatever is at the bottom, the mini player or the list, stands clear of the system's bar.
                Column(Modifier.fillMaxSize().navigationBarsPadding()) {
                    Box(Modifier.weight(1f)) { ReciterScreen(onBack = { navController.popBackStack() }) }
                    MiniPlayer()
                }
            }
            screen<DownloadsRoute> { DownloadsScreen(onBack = { navController.popBackStack() }) }
            screen<ReaderRoute> {
                ReaderScreen(
                    onBack = { navController.popBackStack() },
                    onOpenIndex = { navController.navigate(IndexRoute()) },
                    miniPlayer = { MiniPlayer() },
                    castButton = { CastButton() },
                    // The same bar as everywhere else, so any section is one tap from the page.
                    navBar = { MainNavBar(destination, openTopLevel, openShortcut) },
                    tafsir = { key, asPane, onClose, onAyahChanged ->
                        val manage = { navController.navigate(LibraryRoute) }
                        if (asPane) {
                            TafsirSidePane(key, onClose, onAyahChanged, manage)
                        } else {
                            TafsirSheet(key, onDismiss = onClose, onAyahChanged = onAyahChanged, onManageLibrary = manage)
                        }
                    },
                    tajweedLegend = { onRule -> TajweedLegend(onRule) },
                    tajweedRuleSheet = { rule, ayahId, onDismiss ->
                        TajweedRuleSheet(rule, ayahId, onDismiss, onOpenLessons = {
                            onDismiss()
                            navController.navigate(TajweedRoute)
                        })
                    },
                    wordSheet = { request ->
                        WordSheet(
                            ayahId = request.ayahId,
                            position = request.position,
                            actions = com.mfouad.almushaf.feature.wordtools.WordSheetActions(
                                bookmarked = request.bookmarked, hasNote = request.hasNote,
                                onShare = request.onShare, onBookmark = request.onBookmark, onNote = request.onNote,
                                onTafsir = request.onTafsir,
                            ),
                            onDismiss = request.onDismiss,
                            onOpenAyah = { surah, ayah ->
                                request.onDismiss()
                                navController.openReader(ReaderRoute(surah = surah, ayah = ayah))
                            },
                            onSearchRoot = { root ->
                                request.onDismiss()
                                navController.navigate(SearchRoute(query = root, mode = SearchMode.ROOT.ordinal))
                            },
                            onListenRepeat = { surah, ayah ->
                                request.onDismiss()
                                navController.navigate(com.mfouad.almushaf.feature.audio.ListenRoute(surah = surah, ayah = ayah)) { launchSingleTop = true }
                            },
                        )
                    },
                )
            }
        }
        }
      }
    }
    // Where the app's own bar is not at the bottom, lists pass under the system's buttons.
    if (!showBar && !fullBleed) com.mfouad.almushaf.core.designsystem.NavigationButtonsVeil(Modifier.align(androidx.compose.ui.Alignment.BottomCenter))
    // The full player lies over everything, the reader included.
    com.mfouad.almushaf.feature.audio.PlayerOverlay()
    }
    }
    }
    }
}

/** The width Material gives a navigation rail. */
private val RailWidth = 80.dp

/** Search and Recitations: full sections reached from the Tools grid, which stays marked in the bar. */
private fun isUnderTools(destination: androidx.navigation.NavDestination): Boolean =
    destination.hasRoute(SearchRoute::class) || destination.hasRoute(AudioRoute::class)

private fun isTopLevel(destination: androidx.navigation.NavDestination): Boolean =
    topLevel.any { it.route !is ReaderRoute && destination.hasRoute(it.route::class) }

/** The app's main navigation bar (see MainNavBar.kt), wired to the destinations. */
@Composable
private fun MainNavBar(
    destination: androidx.navigation.NavDestination?,
    onOpen: (TopLevel) -> Unit,
    onShortcut: (MushafShortcut) -> Unit,
) {
    val centre = topLevel.indexOfFirst { it.route is ReaderRoute }
    val selected = if (destination != null && isUnderTools(destination)) {
        topLevel.indexOfFirst { it.route is ToolsRoute }
    } else {
        topLevel.indexOfFirst { destination?.hasRoute(it.route::class) == true }
    }
    MainNavBar(
        items = topLevel.map { NavItem(it.tag, it.label, it.icon, it.filled, it.tag) },
        centre = centre,
        selectedIndex = selected,
        // Already in the mushaf: its own button does nothing there.
        onOpen = { index -> if (!(index == selected && index == centre)) onOpen(topLevel[index]) },
        onShortcut = onShortcut,
    )
}

/**
 * Switches between the bottom-bar sections. A section always opens on its own first screen:
 * whatever was opened inside it before (a tool, a plan, a list) is not brought back.
 */
private fun NavHostController.navigateTopLevel(route: Any) {
    if (route is HomeRoute) {
        // Home is always at the bottom of the stack: go back to it, whatever lies above.
        if (!popBackStack<HomeRoute>(inclusive = false)) {
            navigate(HomeRoute) { popUpTo(graph.id) { inclusive = true } }
        }
        return
    }
    navigate(route) {
        // Home, not the graph's start: right after onboarding the start destination is no longer on the stack.
        popUpTo<HomeRoute>()
        launchSingleTop = true
    }
}

/** Opens the reader, replacing any reader already on the stack so "back" never walks through old pages. */
private fun NavHostController.openReader(route: ReaderRoute) {
    navigate(route) {
        popUpTo<ReaderRoute> { inclusive = true }
    }
}
