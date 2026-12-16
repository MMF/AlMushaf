package com.mfouad.almushaf.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

/** Whether what is drawn behind each system bar is dark, so that its icons must be light. */
@Immutable
data class BehindBars(val statusDark: Boolean, val navigationDark: Boolean = statusDark)

/**
 * What lies behind the system bars at the moment. The app draws behind both of them, so their
 * icons must suit whatever is there: normally the app theme, but a screen with a background of
 * its own (the mushaf page, car mode, the splash) says so with [SystemBarsBehind]. The last
 * one to appear counts. The activity alone reads this and styles the window, so no two screens
 * ever set the bars against each other.
 */
@Stable
class SystemBarsState {
    private val requests = mutableStateListOf<MutableState<BehindBars>>()

    fun current(theme: BehindBars): BehindBars = requests.lastOrNull()?.value ?: theme

    internal fun add(request: MutableState<BehindBars>) { requests.add(request) }
    internal fun remove(request: MutableState<BehindBars>) { requests.remove(request) }
}

val LocalSystemBars = staticCompositionLocalOf { SystemBarsState() }

/** While this is shown, the bars' icons suit the given backgrounds instead of the app theme. */
@Composable
fun SystemBarsBehind(statusDark: Boolean, navigationDark: Boolean = statusDark) {
    val bars = LocalSystemBars.current
    val wanted = BehindBars(statusDark, navigationDark)
    val request = remember { mutableStateOf(wanted) }
    SideEffect { request.value = wanted }
    DisposableEffect(bars) {
        bars.add(request)
        onDispose { bars.remove(request) }
    }
}

/**
 * A veil in the page's own colour behind the three navigation buttons, so they stay readable
 * while a list passes under them. It has no height with gesture navigation, whose handle the
 * system keeps visible by itself, nor when the buttons stand at the side.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NavigationButtonsVeil(modifier: Modifier = Modifier) {
    Spacer(
        modifier.fillMaxWidth()
            .background(AppTheme.colors.background.copy(alpha = 0.9f))
            .windowInsetsBottomHeight(WindowInsets.tappableElement),
    )
}

/**
 * The same veil behind the status bar, for a screen whose whole content scrolls, title and all,
 * so that the clock and the text passing under it are not drawn over each other.
 */
@Composable
fun StatusBarVeil(modifier: Modifier = Modifier) {
    Spacer(
        modifier.fillMaxWidth()
            .background(AppTheme.colors.background.copy(alpha = 0.9f))
            .windowInsetsTopHeight(WindowInsets.statusBars),
    )
}

/**
 * For a bottom sheet that leaves the top of the screen uncovered. A sheet has a window of its
 * own and colours the status icons to suit itself; here they suit what is above it instead,
 * such as a dark mushaf page in a light app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun partialSheetProperties(): ModalBottomSheetProperties {
    val dark = LocalIsDark.current
    val above = LocalSystemBars.current.current(theme = BehindBars(dark))
    return ModalBottomSheetProperties(isAppearanceLightStatusBars = !above.statusDark, isAppearanceLightNavigationBars = !dark)
}
