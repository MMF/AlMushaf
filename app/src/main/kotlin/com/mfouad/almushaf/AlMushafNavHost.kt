package com.mfouad.almushaf

import android.app.Activity
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.LocalIsDark
import com.mfouad.almushaf.core.designsystem.Motion
import com.mfouad.almushaf.feature.audio.AudioRoute
import com.mfouad.almushaf.feature.plans.CarModeRoute
import com.mfouad.almushaf.feature.plans.CarModeScreen
import com.mfouad.almushaf.feature.plans.PlanRoute
import com.mfouad.almushaf.feature.plans.PlanScreen
import com.mfouad.almushaf.feature.plans.PlansHomeSection
import androidx.navigation.toRoute
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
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
import com.mfouad.almushaf.feature.onboarding.OnboardingRoute
import com.mfouad.almushaf.feature.reminders.RemindersRoute
import com.mfouad.almushaf.feature.reminders.RemindersScreen
import com.mfouad.almushaf.feature.onboarding.OnboardingScreen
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
import com.mfouad.almushaf.feature.wordtools.WordContent
import com.mfouad.almushaf.feature.settings.AboutScreen
import com.mfouad.almushaf.feature.settings.SettingsRoute
import com.mfouad.almushaf.feature.settings.SettingsScreen

private data class TopLevel(val route: Any, val label: Int, val icon: ImageVector, val selectedIcon: ImageVector, val tag: String)

private val topLevel = listOf(
    TopLevel(HomeRoute, R.string.nav_home, Icons.Outlined.Home, Icons.Filled.Home, "nav_home"),
    TopLevel(IndexRoute(), R.string.nav_index, Icons.Outlined.FormatListNumbered, Icons.Filled.FormatListNumbered, "nav_index"),
    // Not a tab: opens the mushaf at the last place read.
    TopLevel(ReaderRoute(), R.string.nav_mushaf, Icons.AutoMirrored.Outlined.MenuBook, Icons.AutoMirrored.Filled.MenuBook, "nav_mushaf"),
    TopLevel(SearchRoute(), R.string.nav_search, Icons.Outlined.Search, Icons.Filled.Search, "nav_search"),
    TopLevel(SettingsRoute, R.string.nav_settings, Icons.Outlined.Settings, Icons.Filled.Settings, "nav_settings"),
)

@Composable
fun AlMushafNavHost(onboardingDone: Boolean, link: AppLink? = null, onLinkHandled: () -> Unit = {}) {
    val navController = rememberNavController()

    // A reminder or widget asked for a specific place. Ignored during first-run onboarding.
    LaunchedEffect(link) {
        if (link != null && onboardingDone) {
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
    // Recitations is opened from the home screen but keeps the bar, as the other sections do.
    val showBar = destination != null && !destination.hasRoute(ReaderRoute::class) &&
        (topLevel.any { destination.hasRoute(it.route::class) } || destination.hasRoute(AudioRoute::class))

    SystemBarIcons()
    // Tablets and unfolded phones: a rail at the side instead of the bottom bar, and lists kept
    // to a comfortable reading width instead of stretching across the screen.
    val wide = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600
    val inReader = destination?.hasRoute(ReaderRoute::class) == true
    val openTopLevel: (TopLevel) -> Unit = { item ->
        if (item.route is ReaderRoute) navController.navigate(ReaderRoute()) else navController.navigateTopLevel(item.route)
    }

    androidx.compose.runtime.CompositionLocalProvider(
        com.mfouad.almushaf.feature.audio.LocalOpenCarMode provides { navController.navigate(CarModeRoute()) { launchSingleTop = true } },
    ) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBar) {
                Column {
                    MiniPlayer()
                    if (!wide) Hairline()
                    if (!wide) MainNavBar(destination, openTopLevel)
                }
            }
        },
    ) { padding ->
      androidx.compose.foundation.layout.Row(Modifier.fillMaxSize()) {
        if (wide && showBar) {
            androidx.compose.material3.NavigationRail(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.padding(bottom = padding.calculateBottomPadding()).testTag("nav_rail"),
            ) {
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                topLevel.forEach { item ->
                    val selected = destination?.hasRoute(item.route::class) == true
                    androidx.compose.material3.NavigationRailItem(
                        selected = selected,
                        onClick = { openTopLevel(item) },
                        icon = { TopLevelIcon(item, selected) },
                        label = { Text(stringResource(item.label), maxLines = 1) },
                        colors = androidx.compose.material3.NavigationRailItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.padding(vertical = 6.dp).testTag(item.tag),
                    )
                }
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            }
        }
        androidx.compose.foundation.layout.Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = androidx.compose.ui.Alignment.TopCenter) {
        NavHost(
            navController = navController,
            startDestination = if (onboardingDone) HomeRoute else OnboardingRoute,
            // The mushaf uses the whole screen; everything else keeps a readable width.
            modifier = if (inReader) Modifier.fillMaxSize() else Modifier.fillMaxHeight().widthIn(max = 840.dp).fillMaxWidth(),
            // Sections of the bar cross-fade; a screen opened from one rises a little as it fades in
            // and sinks as it leaves, so going deeper and coming back feel like different moves.
            enterTransition = {
                if (isTopLevel(targetState.destination)) fadeIn(tween(Motion.STANDARD))
                else fadeIn(tween(Motion.STANDARD)) + androidx.compose.animation.slideInVertically(tween(Motion.EMPHASIZED)) { it / 24 }
            },
            exitTransition = { fadeOut(tween(Motion.QUICK)) },
            popEnterTransition = { fadeIn(tween(Motion.STANDARD)) },
            popExitTransition = {
                if (isTopLevel(initialState.destination)) fadeOut(tween(Motion.QUICK))
                else fadeOut(tween(Motion.QUICK)) + androidx.compose.animation.slideOutVertically(tween(Motion.STANDARD)) { it / 24 }
            },
        ) {
            composable<OnboardingRoute> {
                OnboardingScreen(
                    onDone = {
                        navController.navigate(HomeRoute) { popUpTo<OnboardingRoute> { inclusive = true } }
                        // Straight to the Quran: reading starts within seconds of the first launch.
                        navController.navigate(ReaderRoute(page = 1))
                    },
                )
            }
            composable<HomeRoute> {
                HomeScreen(
                    onContinue = { navController.navigate(ReaderRoute()) },
                    onOpenPage = { navController.navigate(ReaderRoute(page = it)) },
                    onOpenIndex = { tab -> navController.navigateTopLevel(IndexRoute(tab = tab)) },
                    onJump = { navController.navigateTopLevel(IndexRoute(jump = true)) },
                    onOpenKhatmah = { navController.navigate(KhatmahRoute) },
                    onOpenMemorize = { navController.navigate(MemorizeRoute) },
                    onOpenRecitations = { navController.navigateTopLevel(AudioRoute) },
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
            composable<IndexRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<IndexRoute>()
                IndexScreen(
                    initialTab = route.tab,
                    openJump = route.jump,
                    onOpenPage = { navController.openReader(ReaderRoute(page = it)) },
                    onOpenAyah = { surah, ayah -> navController.openReader(ReaderRoute(surah = surah, ayah = ayah)) },
                    modifier = Modifier.padding(padding).consumeWindowInsets(padding),
                )
            }
            composable<SettingsRoute> {
                SettingsScreen(
                    reciterAvatar = { com.mfouad.almushaf.feature.audio.ReciterAvatar(it, size = 40.dp) },
                    carSettings = { com.mfouad.almushaf.feature.plans.CarBluetoothSetting() },
                    onOpenAbout = { navController.navigate(AboutRoute) },
                    onOpenPrivacy = { navController.navigate(com.mfouad.almushaf.feature.settings.PrivacyRoute) },
                    onOpenLibrary = { navController.navigate(LibraryRoute) },
                    onOpenReminders = { navController.navigate(RemindersRoute) },
                    onOpenTajweed = { navController.navigate(TajweedRoute) },
                    modifier = Modifier.padding(padding).consumeWindowInsets(padding),
                )
            }
            composable<KhatmahRoute> {
                KhatmahScreen(
                    onBack = { navController.popBackStack() },
                    onRead = { page -> navController.navigate(ReaderRoute(page = page)) { launchSingleTop = true } },
                    onOpenReminders = { navController.navigate(RemindersRoute) },
                )
            }
            composable<MemorizeRoute> {
                MemorizeScreen(
                    onBack = { navController.popBackStack() },
                    onStartReview = { navController.navigate(ReviewRoute) },
                    onStartQuiz = { navController.navigate(QuizRoute) },
                    onOpenAyah = { surah, ayah -> navController.openReader(ReaderRoute(surah = surah, ayah = ayah)) },
                )
            }
            composable<ReviewRoute> { ReviewScreen(onBack = { navController.popBackStack() }) }
            composable<QuizRoute> { QuizScreen(onBack = { navController.popBackStack() }) }
            composable<PlanRoute> { entry ->
                PlanScreen(
                    planId = entry.toRoute<PlanRoute>().planId,
                    onBack = { navController.popBackStack() },
                    onRead = { page -> navController.navigate(ReaderRoute(page = page)) { launchSingleTop = true } },
                    onListen = { sleep -> if (sleep) navController.navigate(CarModeRoute(sleep = true)) },
                )
            }
            composable<CarModeRoute> { entry ->
                CarModeScreen(sleep = entry.toRoute<CarModeRoute>().sleep, onExit = { navController.popBackStack() })
            }
            composable<TajweedRoute> { TajweedScreen(onBack = { navController.popBackStack() }) }
            composable<RemindersRoute> { RemindersScreen(onBack = { navController.popBackStack() }) }
            composable<LibraryRoute> { LibraryScreen(onBack = { navController.popBackStack() }) }
            composable<com.mfouad.almushaf.feature.settings.PrivacyRoute> {
                com.mfouad.almushaf.feature.settings.PrivacyScreen(onBack = { navController.popBackStack() })
            }
            composable<AboutRoute> { AboutScreen(onBack = { navController.popBackStack() }) }
            composable<SearchRoute> {
                SearchScreen(
                    onOpenAyah = { surah, ayah -> navController.openReader(ReaderRoute(surah = surah, ayah = ayah)) },
                    modifier = Modifier.padding(padding).consumeWindowInsets(padding),
                )
            }
            composable<AudioRoute> {
                RecitersScreen(
                    onOpenReciter = { navController.navigate(ReciterRoute(it)) },
                    onOpenDownloads = { navController.navigate(DownloadsRoute) },
                    modifier = Modifier.padding(padding).consumeWindowInsets(padding),
                )
            }
            composable<ReciterRoute> {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f)) { ReciterScreen(onBack = { navController.popBackStack() }) }
                    MiniPlayer(Modifier.navigationBarsPadding())
                }
            }
            composable<DownloadsRoute> { DownloadsScreen(onBack = { navController.popBackStack() }) }
            composable<ReaderRoute> {
                ReaderScreen(
                    onBack = { navController.popBackStack() },
                    onOpenIndex = { navController.navigate(IndexRoute()) },
                    miniPlayer = { MiniPlayer() },
                    castButton = { CastButton() },
                    // The same bar as everywhere else, so any section is one tap from the page.
                    navBar = { MainNavBar(destination, openTopLevel) },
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
                    wordContent = { ayahId, position, onDismiss ->
                        WordContent(
                            ayahId = ayahId,
                            position = position,
                            onOpenAyah = { surah, ayah ->
                                onDismiss()
                                navController.openReader(ReaderRoute(surah = surah, ayah = ayah))
                            },
                            onSearchRoot = { root ->
                                onDismiss()
                                navController.navigate(SearchRoute(query = root, mode = SearchMode.ROOT.ordinal))
                            },
                        )
                    },
                )
            }
        }
        }
      }
    }
    }
}

/** A section's symbol; the mushaf is shown as the photograph of the open book. */
@Composable
private fun TopLevelIcon(item: TopLevel, selected: Boolean) {
    if (item.route is ReaderRoute) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(R.drawable.ic_mushaf_photo),
            contentDescription = null,
            modifier = Modifier.size(30.dp),
        )
    } else {
        Icon(if (selected) item.selectedIcon else item.icon, null)
    }
}

private fun isTopLevel(destination: androidx.navigation.NavDestination): Boolean =
    topLevel.any { it.route !is ReaderRoute && destination.hasRoute(it.route::class) }

/** The app's main navigation bar; also shown inside the reader when its bars are visible. */
@Composable
private fun MainNavBar(destination: androidx.navigation.NavDestination?, onOpen: (TopLevel) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        topLevel.forEach { item ->
            val selected = destination?.hasRoute(item.route::class) == true
            NavigationBarItem(
                selected = selected,
                // Already in the mushaf: its own item does nothing there.
                onClick = { if (!(selected && item.route is ReaderRoute)) onOpen(item) },
                icon = { TopLevelIcon(item, selected) },
                // Labels stay on one line.
                label = { Text(stringResource(item.label), maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.testTag(item.tag),
            )
        }
    }
}

/** Switches between the bottom-bar sections, keeping each one's state. */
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
        popUpTo<HomeRoute> { saveState = route !is IndexRoute && route !is SearchRoute }
        launchSingleTop = true
        restoreState = route !is IndexRoute && route !is SearchRoute
    }
}

/** Opens the reader, replacing any reader already on the stack so "back" never walks through old pages. */
private fun NavHostController.openReader(route: ReaderRoute) {
    navigate(route) {
        popUpTo<ReaderRoute> { inclusive = true }
    }
}

/** Dark or light system-bar icons to match the app theme (the reader manages its own). */
@Composable
private fun SystemBarIcons() {
    val dark = LocalIsDark.current
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }
}
