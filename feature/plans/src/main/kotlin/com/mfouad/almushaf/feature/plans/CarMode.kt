package com.mfouad.almushaf.feature.plans

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mfouad.almushaf.core.audio.LibraryNode
import com.mfouad.almushaf.core.audio.ListeningLibrary
import com.mfouad.almushaf.core.audio.PlaybackEngine
import com.mfouad.almushaf.core.audio.PlaybackState
import com.mfouad.almushaf.core.audio.PlaylistPlayer
import com.mfouad.almushaf.core.audio.PlaylistState
import com.mfouad.almushaf.core.data.QuranRepository
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import com.mfouad.almushaf.core.designsystem.isArabicUi
import com.mfouad.almushaf.core.model.Surah
import com.mfouad.almushaf.core.model.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.abs

/** Where the chooser is in the library: the folder being shown and its entries. */
data class ChooserState(val open: Boolean = false, val path: List<String> = listOf(ListeningLibrary.ROOT), val entries: List<LibraryNode> = emptyList(), val loading: Boolean = false)

@HiltViewModel
class CarModeViewModel @Inject constructor(
    private val engine: PlaybackEngine,
    private val playlistPlayer: PlaylistPlayer,
    private val library: ListeningLibrary,
    private val quran: QuranRepository,
    private val preferences: UserPreferencesStore,
) : ViewModel() {
    val playback: StateFlow<PlaybackState> = engine.state
    val playlist: StateFlow<PlaylistState> = playlistPlayer.state
    val prefs: StateFlow<UserPreferences> = preferences.preferences.stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    private val _surahs = MutableStateFlow<List<Surah>>(emptyList())
    val surahs: StateFlow<List<Surah>> = _surahs.asStateFlow()
    private val _chooser = MutableStateFlow(ChooserState())
    val chooser: StateFlow<ChooserState> = _chooser.asStateFlow()

    init {
        viewModelScope.launch { _surahs.value = quran.surahs() }
    }

    fun playPause() {
        if (engine.state.value.active) engine.togglePlayPause() else viewModelScope.launch { library.play(ListeningLibrary.CONTINUE) }
    }
    fun nextAyah() = engine.nextAyah()
    fun previousAyah() = engine.previousAyah()
    fun nextSurah() = library.nextSurah()
    fun previousSurah() = library.previousSurah()

    fun openChooser() = show(listOf(ListeningLibrary.ROOT))
    fun closeChooser() { _chooser.value = ChooserState() }

    /** One level up; closes the chooser from the top level. */
    fun chooserBack() {
        val path = _chooser.value.path
        if (path.size <= 1) closeChooser() else show(path.dropLast(1))
    }

    fun choose(node: LibraryNode) {
        when {
            node.browsable -> show(_chooser.value.path + node.id)
            node.playable -> viewModelScope.launch {
                library.play(node.id)
                closeChooser()
            }
        }
    }

    private fun show(path: List<String>) {
        _chooser.value = ChooserState(open = true, path = path, loading = true)
        viewModelScope.launch {
            val entries = library.children(path.last())
            if (_chooser.value.path == path) _chooser.value = ChooserState(open = true, path = path, entries = entries)
        }
    }

    fun setCarBluetooth(address: String, name: String) = viewModelScope.launch { preferences.setCarBluetooth(address, name) }
}

// Car mode is always dark: the Night tokens, on a background a shade nearer black for the road at night.
private val CarBackground = Color(0xFF070605)
private val CarSurface = com.mfouad.almushaf.core.designsystem.NightColors.heroBottom
private val CarInk = Color(0xFFFFFFFF)
private val CarMuted = com.mfouad.almushaf.core.designsystem.NightColors.onHeroSecondary
private val CarAccent = com.mfouad.almushaf.core.designsystem.NightColors.primary
private val CarGold = com.mfouad.almushaf.core.designsystem.NightColors.gold

/**
 * A player for the road, for cars without Android Auto: dark and high-contrast, three very
 * large controls, the surah and reciter in large type, and one "Choose" button that leads to
 * the same short lists a car's own screen would show. Swiping sideways moves between surahs.
 * In sleep mode the screen is dimmed as far as it goes.
 */
@Composable
fun CarModeScreen(sleep: Boolean, onExit: () -> Unit, viewModel: CarModeViewModel = hiltViewModel()) {
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val playlist by viewModel.playlist.collectAsStateWithLifecycle()
    val surahs by viewModel.surahs.collectAsStateWithLifecycle()
    val chooser by viewModel.chooser.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val arabic = isArabicUi()

    // The screen stays on; in sleep mode it is as dim as the device allows.
    DisposableEffect(sleep) {
        view.keepScreenOn = true
        val window = (context as? Activity)?.window
        val before = window?.attributes?.screenBrightness
        if (sleep && window != null) window.attributes = window.attributes.apply { screenBrightness = 0.01f }
        onDispose {
            view.keepScreenOn = false
            if (sleep && window != null && before != null) window.attributes = window.attributes.apply { screenBrightness = before }
        }
    }
    BackHandler(enabled = chooser.open) { viewModel.chooserBack() }

    val surah = surahs.getOrNull(playback.surah - 1)
    val title = when {
        playlist.active && playlist.title.isNotEmpty() -> playlist.title
        surah != null -> if (arabic) "سورة ${surah.nameArabic}" else "Surah ${surah.nameLatin}"
        else -> stringResource(R.string.car_nothing)
    }
    val line2 = when {
        !playback.active -> stringResource(R.string.car_nothing_hint)
        playback.preparing -> stringResource(R.string.car_preparing)
        playlist.active && surah != null -> (if (arabic) surah.nameArabic else surah.nameLatin) + "  ·  " + (playback.reciter?.let { if (arabic) it.nameAr else it.nameEn }.orEmpty())
        else -> playback.reciter?.let { if (arabic) it.nameAr else it.nameEn }.orEmpty()
    }

    Box(Modifier.fillMaxSize().background(CarBackground).testTag("car_mode")) {
        BoxWithConstraints(
            Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp)
                // Sideways swipe: next or previous surah, in the direction the mushaf turns.
                .pointerInput(Unit) {
                    var total = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { total = 0f },
                        onDragEnd = { if (total > 140f) viewModel.nextSurah() else if (total < -140f) viewModel.previousSurah() },
                    ) { _, drag -> total += drag }
                },
        ) {
            val landscape = maxWidth > maxHeight
            val big = if (landscape) minOf(maxHeight * 0.38f, 150.dp) else minOf(maxWidth * 0.36f, 150.dp)
            val titleBlock: @Composable (Modifier) -> Unit = { m ->
                Column(m, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(
                        title, color = CarInk, fontSize = if (landscape) 40.sp else 44.sp, lineHeight = 54.sp, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.testTag("car_title"),
                    )
                    Text(line2, color = CarMuted, fontSize = 24.sp, lineHeight = 34.sp, textAlign = TextAlign.Center, maxLines = 2, modifier = Modifier.padding(top = 10.dp))
                }
            }
            val controls: @Composable (Modifier) -> Unit = { m ->
                // Previous on the right in Arabic, as the direction of reading; the icons follow.
                Row(m, horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                    BigButton(Icons.Filled.SkipPrevious, stringResource(R.string.car_previous), big * 0.72f, CarSurface, CarInk, "car_previous", viewModel::previousAyah)
                    if (playback.preparing) {
                        Box(Modifier.size(big), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = CarAccent, strokeWidth = 6.dp, modifier = Modifier.size(big * 0.6f)) }
                    } else {
                        BigButton(
                            if (playback.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            stringResource(if (playback.playing) R.string.car_pause else R.string.car_play),
                            big, CarAccent, com.mfouad.almushaf.core.designsystem.NightColors.onPrimary, "car_play_pause", viewModel::playPause,
                        )
                    }
                    BigButton(Icons.Filled.SkipNext, stringResource(R.string.car_next), big * 0.72f, CarSurface, CarInk, "car_next", viewModel::nextAyah)
                }
            }
            val bottom: @Composable (Modifier) -> Unit = { m ->
                Row(m, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    WideButton(stringResource(R.string.car_choose), CarGold, Color(0xFF2A2109), Modifier.weight(1.4f).testTag("car_choose"), viewModel::openChooser)
                    WideButton(stringResource(R.string.car_exit), CarSurface, CarInk, Modifier.weight(1f).testTag("car_exit"), onExit)
                }
            }
            if (landscape) {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    titleBlock(Modifier.weight(1f).padding(end = 16.dp))
                    Column(Modifier.weight(1.2f), verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)) {
                        controls(Modifier.fillMaxWidth())
                        bottom(Modifier.fillMaxWidth())
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    titleBlock(Modifier.fillMaxWidth().weight(1f))
                    controls(Modifier.fillMaxWidth().padding(vertical = 24.dp))
                    Spacer(Modifier.height(20.dp))
                    bottom(Modifier.fillMaxWidth())
                }
            }
        }
        if (chooser.open) Chooser(chooser, onBack = viewModel::chooserBack, onClose = viewModel::closeChooser, onChoose = viewModel::choose)
    }
}

@Composable
private fun BigButton(icon: ImageVector, label: String, size: androidx.compose.ui.unit.Dp, fill: Color, ink: Color, tag: String, onClick: () -> Unit) {
    // The icons keep their meaning whatever the layout direction.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            Modifier.size(size).clip(CircleShape).background(fill).clickable(role = Role.Button, onClickLabel = label, onClick = onClick).testTag(tag),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, label, tint = ink, modifier = Modifier.size(size * 0.56f)) }
    }
}

@Composable
private fun WideButton(text: String, fill: Color, ink: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.heightIn(min = 84.dp).clip(RoundedCornerShape(26.dp)).background(fill).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = ink, fontSize = 28.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
}

/** The library as large rows: the same short lists Android Auto shows. */
@Composable
private fun Chooser(state: ChooserState, onBack: () -> Unit, onClose: () -> Unit, onChoose: (LibraryNode) -> Unit) {
    Column(Modifier.fillMaxSize().background(CarBackground).safeDrawingPadding().testTag("car_chooser")) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(72.dp).clip(CircleShape).background(CarSurface).clickable(role = Role.Button, onClick = onBack).testTag("car_chooser_back"),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.car_back), tint = CarInk, modifier = Modifier.size(36.dp)) }
            Text(stringResource(R.string.car_choose), color = CarInk, fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(horizontal = 18.dp))
            Box(
                Modifier.size(72.dp).clip(CircleShape).background(CarSurface).clickable(role = Role.Button, onClick = onClose),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Close, stringResource(R.string.car_exit), tint = CarInk, modifier = Modifier.size(36.dp)) }
        }
        if (state.loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = CarAccent) }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.entries, key = { it.id }) { node ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 88.dp).clip(RoundedCornerShape(22.dp)).background(CarSurface)
                            .clickable(enabled = !node.notice, role = Role.Button) { onChoose(node) }
                            .padding(horizontal = 22.dp, vertical = 12.dp).testTag("car_item_${node.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(node.title, color = if (node.notice) CarGold else CarInk, fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            node.subtitle?.let { Text(it, color = CarMuted, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        }
                        if (node.browsable) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = CarMuted, modifier = Modifier.size(40.dp))
                        if (node.playable) Icon(Icons.Filled.PlayArrow, null, tint = CarAccent, modifier = Modifier.size(40.dp))
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

/** Lets the user mark one paired Bluetooth device as their car. Shown in Settings. */
@Composable
fun CarBluetoothSetting(modifier: Modifier = Modifier, viewModel: CarModeViewModel = hiltViewModel()) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var picking by rememberSaveable { mutableStateOf(false) }
    var denied by rememberSaveable { mutableStateOf(false) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        denied = !granted
        picking = granted
    }
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).testTag("car_bluetooth")) {
        Text(stringResource(R.string.car_bluetooth), style = androidx.compose.material3.MaterialTheme.typography.bodyLarge)
        Text(
            prefs.carBluetoothName.ifEmpty { stringResource(R.string.car_bluetooth_none) },
            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium, color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
        )
        Text(
            stringResource(R.string.car_bluetooth_hint),
            style = androidx.compose.material3.MaterialTheme.typography.bodySmall, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row {
            TextButton(onClick = {
                if (Build.VERSION.SDK_INT >= 31 && ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    ask.launch(Manifest.permission.BLUETOOTH_CONNECT)
                } else {
                    picking = true
                }
            }, modifier = Modifier.testTag("car_bluetooth_choose")) { Text(stringResource(R.string.car_bluetooth_choose)) }
            if (prefs.carBluetoothAddress.isNotEmpty()) {
                TextButton(onClick = { viewModel.setCarBluetooth("", "") }) { Text(stringResource(R.string.car_bluetooth_clear)) }
            }
        }
        if (denied) Text(stringResource(R.string.car_bluetooth_permission), style = androidx.compose.material3.MaterialTheme.typography.bodySmall, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
        if (picking) {
            val devices = remember { pairedDevices(context) }
            if (devices.isEmpty()) {
                Text(stringResource(R.string.car_bluetooth_empty), style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
            }
            devices.forEach { (address, name) ->
                Text(
                    name,
                    style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) {
                        viewModel.setCarBluetooth(address, name)
                        picking = false
                    }.padding(vertical = 12.dp),
                )
            }
        }
    }
}

/** Address and name of every paired device; empty when Bluetooth is unavailable or not permitted. */
private fun pairedDevices(context: Context): List<Pair<String, String>> = try {
    val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
    adapter?.bondedDevices.orEmpty().map { it.address to (it.name ?: it.address) }.sortedBy { it.second }
} catch (_: SecurityException) {
    emptyList()
}
