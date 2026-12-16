package com.mfouad.almushaf.feature.onboarding

import com.mfouad.almushaf.core.audio.ReciterPhotos
import com.mfouad.almushaf.core.designsystem.LocalIsDark
import com.mfouad.almushaf.core.designsystem.SystemBarsBehind
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.audio.RecitationStyle
import com.mfouad.almushaf.core.audio.Reciter
import com.mfouad.almushaf.core.designsystem.AppColors
import com.mfouad.almushaf.core.designsystem.AppIcons
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.BlueColors
import com.mfouad.almushaf.core.designsystem.GreenColors
import com.mfouad.almushaf.core.designsystem.Medallion
import com.mfouad.almushaf.core.designsystem.Motion
import com.mfouad.almushaf.core.designsystem.NightColors
import com.mfouad.almushaf.core.designsystem.PagePalette
import com.mfouad.almushaf.core.designsystem.PaperColors
import com.mfouad.almushaf.core.designsystem.PlayPauseIcon
import com.mfouad.almushaf.core.designsystem.geometricPattern
import com.mfouad.almushaf.core.designsystem.isArabicUi
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.model.PageBackground
import com.mfouad.almushaf.core.model.ThemeMode
import com.mfouad.almushaf.core.mushaf.MushafPage
import com.mfouad.almushaf.core.mushaf.pageBorder
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private enum class Step(val title: Int, val body: Int) {
    THEME(R.string.setup_theme_title, R.string.setup_theme_body),
    RECITER(R.string.setup_reciter_title, R.string.setup_reciter_body),
    TAFSIR(R.string.setup_tafsir_title, R.string.setup_tafsir_body),
    PAGE(R.string.setup_page_title, R.string.setup_page_body),
    DOWNLOADS(R.string.setup_downloads_title, R.string.setup_downloads_body),
}

/** The themes on offer, with the colours each is drawn in for its preview. */
private val Themes = listOf(
    Triple(ThemeMode.LIGHT, PaperColors, R.string.setup_theme_brown),
    Triple(ThemeMode.GREEN, GreenColors, R.string.setup_theme_green),
    Triple(ThemeMode.BLUE, BlueColors, R.string.setup_theme_blue),
    Triple(ThemeMode.DARK, NightColors, R.string.setup_theme_dark),
)

/** The page colours on offer, in the order of the swatches. */
private val PageColours = listOf(
    PageBackground.WHITE to R.string.setup_page_white,
    PageBackground.CREAM to R.string.setup_page_cream,
    PageBackground.SEPIA to R.string.setup_page_sepia,
    PageBackground.GREEN to R.string.setup_page_green,
    PageBackground.BLUE to R.string.setup_page_blue,
    PageBackground.DARK to R.string.setup_page_dark,
)

/**
 * First run: five short steps under an illuminated header, each choice taking effect at once.
 * The theme step recolours the header (and the whole screen) as a theme is tapped; picking a
 * reciter moves straight on; the last step offers the downloads and starts the app.
 */
@Composable
fun SetupScreen(onFinish: () -> Unit, viewModel: SetupViewModel = hiltViewModel()) {
    val prefs = viewModel.prefs.collectAsStateWithLifecycle().value
    var stepIndex by rememberSaveable { mutableIntStateOf(0) }
    // Which way the last move went, so the next step slides in from the right side.
    var forward by rememberSaveable { mutableStateOf(true) }
    val step = Step.entries[stepIndex]
    val go: (Int) -> Unit = { to ->
        forward = to > stepIndex
        viewModel.stopSample()
        stepIndex = to.coerceIn(0, Step.entries.lastIndex)
    }
    BackHandler(enabled = stepIndex > 0) { go(stepIndex - 1) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // The header is dark in every theme; the steps below it follow the theme being chosen.
    SystemBarsBehind(statusDark = true, navigationDark = LocalIsDark.current)

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).testTag("setup"),
    ) {
        SetupHeader(step = stepIndex, title = stringResource(step.title), body = stringResource(step.body))
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                // Forwards is towards the reading direction's end: leftwards in Arabic.
                val sign = (if (forward) 1 else -1) * (if (rtl) -1 else 1)
                (slideInHorizontally(Motion.spatial()) { sign * it / 3 } + fadeIn(Motion.fade()))
                    .togetherWith(slideOutHorizontally(Motion.spatial()) { -sign * it / 3 } + fadeOut(Motion.quick()))
            },
            modifier = Modifier.weight(1f).fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            label = "setupStep",
        ) { shown ->
            if (prefs == null) return@AnimatedContent
            when (shown) {
                Step.THEME -> ThemeStep(prefs.themeMode, viewModel::setTheme)
                Step.RECITER -> ReciterStep(
                    viewModel = viewModel,
                    selected = prefs.reciterId,
                    onChoose = { id ->
                        viewModel.setReciter(id)
                        go(Step.RECITER.ordinal + 1)
                    },
                )
                Step.TAFSIR -> TafsirStep(viewModel, prefs.tafsirId)
                Step.PAGE -> PageStep(viewModel, prefs.pageBackground, prefs.pageBorder)
                Step.DOWNLOADS -> DownloadsStep(viewModel, prefs.reciterId)
            }
        }
        BottomBar(
            step = stepIndex,
            onBack = { go(stepIndex - 1) },
            onNext = {
                if (stepIndex == Step.entries.lastIndex) viewModel.finish(onFinish) else go(stepIndex + 1)
            },
        )
    }
}

// ---- header and navigation

/** The illuminated band at the top: the app's mark, where the reader is, and what this step asks. */
@Composable
private fun SetupHeader(step: Int, title: String, body: String) {
    val colors = AppTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(Brush.verticalGradient(listOf(colors.heroTop, colors.heroBottom)))
            .geometricPattern(colors.heroGold.copy(alpha = 0.16f))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(horizontal = AppTheme.spacing.gutter)
            .padding(top = 12.dp, bottom = 20.dp)
            .testTag("setup_header"),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(colors.onHero.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(AppIcons.Mushaf, null, tint = colors.heroGold, modifier = Modifier.size(26.dp))
            }
            Column(Modifier.padding(start = 14.dp)) {
                Text(stringResource(R.string.setup_app_name), style = MaterialTheme.typography.titleLarge, color = colors.onHero)
                Text(
                    stringResource(R.string.setup_step_of, localizedNumber(step + 1), localizedNumber(Step.entries.size)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onHeroSecondary,
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, color = colors.onHero, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = colors.onHeroSecondary)
        Spacer(Modifier.height(16.dp))
        // One segment a step: gold up to here, faint beyond.
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Step.entries.forEach { s ->
                val reached = s.ordinal <= step
                val tint by animateColorAsState(
                    if (reached) colors.heroGold else colors.onHero.copy(alpha = 0.22f),
                    Motion.fade(),
                    label = "segment",
                )
                val width by animateDpAsState(if (s.ordinal == step) 34.dp else 18.dp, Motion.spatial(), label = "segmentWidth")
                Box(Modifier.width(width).height(5.dp).clip(CircleShape).background(tint))
            }
        }
    }
}

@Composable
private fun BottomBar(step: Int, onBack: () -> Unit, onNext: () -> Unit) {
    val last = step == Step.entries.lastIndex
    Row(
        Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)).padding(horizontal = AppTheme.spacing.gutter, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (step > 0) {
            TextButton(onClick = onBack, modifier = Modifier.testTag("setup_back")) {
                Text(stringResource(R.string.setup_back), style = MaterialTheme.typography.titleSmall)
            }
        }
        Spacer(Modifier.weight(1f))
        Button(
            onClick = onNext,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = if (last) 28.dp else 32.dp, vertical = 14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AppTheme.colors.primary, contentColor = AppTheme.colors.onPrimary),
            modifier = Modifier.testTag(if (last) "setup_start" else "setup_next"),
        ) {
            Text(
                stringResource(if (last) R.string.setup_start else R.string.setup_next),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.width(8.dp))
            // Arrows point along the reading direction: the icons are mirrored in Arabic.
            Icon(if (last) AppIcons.Check else AppIcons.ArrowForward, null, Modifier.size(20.dp))
        }
    }
}

// ---- step 1: theme

@Composable
private fun ThemeStep(current: ThemeMode, onChoose: (ThemeMode) -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(AppTheme.spacing.gutter),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Themes.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { (mode, palette, label) ->
                    ThemeCard(
                        palette = palette,
                        label = stringResource(label),
                        selected = current == mode || (mode == ThemeMode.LIGHT && current !in Themes.map { it.first }),
                        onClick = { onChoose(mode) },
                        modifier = Modifier.weight(1f).testTag("setup_theme_${mode.name}"),
                    )
                }
            }
        }
        Hint(AppIcons.Settings, stringResource(R.string.setup_theme_hint))
    }
}

/** A theme drawn small: its illuminated band over its page colour, with a card and two lines of "text". */
@Composable
private fun ThemeCard(palette: AppColors, label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = MaterialTheme.shapes.large
    val ring by animateColorAsState(if (selected) AppTheme.colors.primary else AppTheme.extra.hairline, Motion.fade(), label = "ring")
    val scale by animateFloatAsState(if (selected) 1f else 0.96f, Motion.spatial(), label = "scale")
    Column(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .border(if (selected) 2.5.dp else 1.dp, ring, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.05f).background(palette.background)) {
            Box(
                Modifier.fillMaxWidth().height(58.dp)
                    .clipToBounds()
                    .background(Brush.verticalGradient(listOf(palette.heroTop, palette.heroBottom)))
                    .geometricPattern(palette.heroGold.copy(alpha = 0.22f), cell = 18.dp),
            ) {
                Box(
                    Modifier.padding(10.dp).size(22.dp).clip(CircleShape).background(palette.onHero.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) { Icon(AppIcons.Mushaf, null, tint = palette.heroGold, modifier = Modifier.size(13.dp)) }
            }
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(10.dp)
                    .clip(RoundedCornerShape(8.dp)).background(palette.surface).padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(Modifier.fillMaxWidth(0.8f).height(6.dp).clip(CircleShape).background(palette.text.copy(alpha = 0.75f)))
                Box(Modifier.fillMaxWidth(0.55f).height(6.dp).clip(CircleShape).background(palette.textSecondary.copy(alpha = 0.45f)))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.size(width = 22.dp, height = 8.dp).clip(CircleShape).background(palette.primary))
                    Box(Modifier.size(width = 10.dp, height = 8.dp).clip(CircleShape).background(palette.gold))
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().background(AppTheme.colors.surface).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.text, modifier = Modifier.weight(1f))
            CheckMark(selected)
        }
    }
}

// ---- step 2: reciter

@Composable
private fun ReciterStep(viewModel: SetupViewModel, selected: Int, onChoose: (Int) -> Unit) {
    val reciters by viewModel.reciters.collectAsStateWithLifecycle()
    val playing by viewModel.samplePlaying.collectAsStateWithLifecycle()
    val loading by viewModel.sampleLoading.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    // The tapped card is marked first, so the choice is seen before the next step slides in.
    var chosen by remember { mutableIntStateOf(0) }
    if (reciters.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = AppTheme.colors.gold) }
        return
    }
    // Opens on the reciter already chosen (the hint is item 0).
    val list = rememberLazyListState(initialFirstVisibleItemIndex = (reciters.indexOfFirst { it.id == selected } + 1).coerceAtLeast(0))
    LazyColumn(
        state = list,
        contentPadding = PaddingValues(AppTheme.spacing.gutter),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("setup_reciters"),
    ) {
        item {
            Hint(AppIcons.Headphones, stringResource(R.string.setup_reciter_hint))
            Spacer(Modifier.height(4.dp))
        }
        items(reciters, key = { it.id }) { reciter ->
            ReciterCard(
                reciter = reciter,
                selected = if (chosen != 0) chosen == reciter.id else selected == reciter.id,
                playing = playing == reciter.id,
                loading = loading == reciter.id,
                onListen = { viewModel.toggleSample(reciter.id) },
                onClick = {
                    if (chosen == 0) {
                        chosen = reciter.id
                        scope.launch {
                            delay(380)
                            onChoose(reciter.id)
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun ReciterCard(
    reciter: Reciter,
    selected: Boolean,
    playing: Boolean,
    loading: Boolean,
    onListen: () -> Unit,
    onClick: () -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    val field by animateColorAsState(if (selected) AppTheme.colors.primarySoft else AppTheme.colors.surface, Motion.fade(), label = "field")
    val ring by animateColorAsState(if (selected) AppTheme.colors.primary else AppTheme.extra.hairline, Motion.fade(), label = "ring")
    Row(
        Modifier.fillMaxWidth().clip(shape).background(field).border(if (selected) 2.dp else 1.dp, ring, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(12.dp)
            .testTag("setup_reciter_${reciter.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Portrait(reciter, 60.dp, highlighted = playing)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(
                if (isArabicUi()) reciter.nameAr else reciter.nameEn,
                style = MaterialTheme.typography.titleMedium,
                color = AppTheme.colors.text,
            )
            Text(
                listOfNotNull(styleLabel(reciter.style), reciter.riwayah.takeIf { it.isNotBlank() && !isArabicUi() })
                    .joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.colors.textSecondary,
            )
        }
        // Listen: a round button of its own, so hearing a reciter never chooses them.
        Box(
            Modifier.size(46.dp).clip(CircleShape)
                .background(if (playing) AppTheme.colors.primary else AppTheme.colors.raised)
                .clickable(onClickLabel = stringResource(R.string.setup_listen), role = Role.Button, onClick = onListen)
                .testTag("setup_listen_${reciter.id}"),
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = if (playing) AppTheme.colors.onPrimary else AppTheme.colors.primary)
            } else {
                PlayPauseIcon(playing = playing, tint = if (playing) AppTheme.colors.onPrimary else AppTheme.colors.primary, size = 22.dp)
            }
        }
    }
}

@Composable
private fun styleLabel(style: RecitationStyle): String? = when (style) {
    RecitationStyle.MURATTAL -> stringResource(R.string.setup_style_murattal)
    RecitationStyle.MUJAWWAD -> stringResource(R.string.setup_style_mujawwad)
    RecitationStyle.MUALLIM -> stringResource(R.string.setup_style_muallim)
    else -> null
}

/** The reciter's bundled photograph in a circle (gold-ringed while they are heard), or a plain figure. */
@Composable
private fun Portrait(reciter: Reciter, size: Dp, highlighted: Boolean) {
    val context = LocalContext.current
    val path = reciter.image
    val bitmap by produceState<ImageBitmap?>(null, path) {
        value = path?.let { ReciterPhotos.load(context, it) }?.asImageBitmap()
    }
    val ring by animateColorAsState(if (highlighted) AppTheme.colors.gold else AppTheme.extra.hairline, Motion.fade(), label = "portraitRing")
    Box(
        Modifier.size(size).clip(CircleShape).background(AppTheme.colors.raised)
            .border(if (highlighted) 2.5.dp else 1.dp, ring, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        val b = bitmap
        if (b != null) {
            Image(b, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(size))
        } else {
            Icon(AppIcons.Person, null, Modifier.size(size * 0.55f), tint = AppTheme.colors.textSecondary)
        }
    }
}

// ---- step 3: tafsir

@Composable
private fun TafsirStep(viewModel: SetupViewModel, selected: String) {
    val arabic = isArabicUi()
    LazyColumn(
        contentPadding = PaddingValues(AppTheme.spacing.gutter),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().testTag("setup_tafasir"),
    ) {
        items(viewModel.tafasir, key = { it.id }) { pack ->
            val isSelected = pack.id == selected
            val shape = MaterialTheme.shapes.large
            val field by animateColorAsState(if (isSelected) AppTheme.colors.primarySoft else AppTheme.colors.surface, Motion.fade(), label = "field")
            val ring by animateColorAsState(if (isSelected) AppTheme.colors.primary else AppTheme.extra.hairline, Motion.fade(), label = "ring")
            Row(
                Modifier.fillMaxWidth().clip(shape).background(field).border(if (isSelected) 2.dp else 1.dp, ring, shape)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { viewModel.setTafsir(pack.id) })
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("setup_tafsir_${pack.id}"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(42.dp).clip(CircleShape).background(if (isSelected) AppTheme.colors.primary else AppTheme.colors.raised),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(AppIcons.Tafsir, null, tint = if (isSelected) AppTheme.colors.onPrimary else AppTheme.colors.primary, modifier = Modifier.size(22.dp))
                }
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(if (arabic) pack.nameAr else pack.nameEn, style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.text)
                    val note = when {
                        pack.id == RECOMMENDED_TAFSIR -> stringResource(R.string.setup_tafsir_recommended)
                        !arabic -> pack.authorEn
                        pack.language != "ar" -> stringResource(R.string.setup_tafsir_english)
                        else -> null
                    }
                    if (note != null) {
                        Text(
                            note,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (pack.id == RECOMMENDED_TAFSIR) AppTheme.colors.goldInk else AppTheme.colors.textSecondary,
                        )
                    }
                }
                CheckMark(isSelected)
            }
        }
        item {
            Spacer(Modifier.height(4.dp))
            Hint(AppIcons.Library, stringResource(R.string.setup_tafsir_hint))
        }
    }
}

/** Al-Muyassar: short and plain, the one to start with. */
private const val RECOMMENDED_TAFSIR = "tafsir-16"

// ---- step 4: the page

@Composable
private fun PageStep(viewModel: SetupViewModel, background: PageBackground, border: Boolean) {
    val page by viewModel.page.collectAsStateWithLifecycle()
    val palette = PagePalette.of(background, false)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(AppTheme.spacing.gutter),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // The page as the reader will see it, drawn at a phone's size and scaled down so its
        // proportions (and the border's) are the real ones.
        val paper by animateColorAsState(palette.background, Motion.fade(), label = "paper")
        val shape = RoundedCornerShape(12.dp)
        Box(
            Modifier.size(width = 196.dp, height = 314.dp).clip(shape).background(paper)
                .border(1.dp, AppTheme.extra.hairline, shape).testTag("setup_page_preview"),
            contentAlignment = Alignment.Center,
        ) {
            val p = page
            if (p != null) {
                Box(
                    Modifier.requiredSize(width = 380.dp, height = 608.dp)
                        .graphicsLayer { scaleX = 196f / 380f; scaleY = 196f / 380f }
                        .then(if (border) Modifier.pageBorder(palette) else Modifier),
                ) {
                    MushafPage(
                        layout = p.layout,
                        fonts = p.fonts,
                        palette = palette,
                        modifier = Modifier.fillMaxSize().padding(vertical = 28.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            PageColours.forEach { (bg, label) ->
                Swatch(
                    palette = PagePalette.of(bg, false),
                    label = stringResource(label),
                    selected = bg == background,
                    onClick = { viewModel.setPageBackground(bg) },
                    modifier = Modifier.weight(1f).testTag("setup_bg_${bg.name}"),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(AppTheme.colors.surface)
                .border(1.dp, AppTheme.extra.hairline, MaterialTheme.shapes.large)
                .toggleable(value = border, role = Role.Checkbox, onValueChange = viewModel::setPageBorder)
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .testTag("setup_border"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = border, onCheckedChange = null, modifier = Modifier.padding(8.dp))
            Text(stringResource(R.string.setup_page_border), style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.text)
        }
        Spacer(Modifier.height(12.dp))
        Hint(AppIcons.Palette, stringResource(R.string.setup_page_hint), iconAsButton = true)
    }
}

@Composable
private fun Swatch(palette: PagePalette, label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val ring by animateColorAsState(if (selected) AppTheme.colors.primary else AppTheme.extra.hairline, Motion.fade(), label = "ring")
    val size by animateDpAsState(if (selected) 46.dp else 40.dp, Motion.spatial(), label = "swatch")
    Column(
        modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(50.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(size).clip(CircleShape).background(palette.background)
                    .border(if (selected) 2.5.dp else 1.dp, ring, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.animation.AnimatedVisibility(selected, enter = scaleIn(Motion.spatial()) + fadeIn(Motion.fade()), exit = fadeOut(Motion.quick())) {
                    Icon(AppIcons.Check, null, tint = palette.accent, modifier = Modifier.size(20.dp))
                }
            }
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) AppTheme.colors.text else AppTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

// ---- step 5: downloads

@Composable
private fun DownloadsStep(viewModel: SetupViewModel, reciterId: Int) {
    val reciters by viewModel.reciters.collectAsStateWithLifecycle()
    val pages by viewModel.downloadPages.collectAsStateWithLifecycle()
    val recitation by viewModel.downloadRecitation.collectAsStateWithLifecycle()
    val reciter = reciters.firstOrNull { it.id == reciterId }
    val arabic = isArabicUi()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(AppTheme.spacing.gutter),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Medallion(Modifier.size(112.dp).padding(bottom = 4.dp)) {
            Icon(AppIcons.Mushaf, null, tint = AppTheme.colors.heroGold, modifier = Modifier.size(38.dp).align(Alignment.Center))
        }
        DownloadOption(
            icon = AppIcons.Mushaf,
            title = stringResource(R.string.setup_download_pages),
            body = stringResource(R.string.setup_download_pages_body),
            checked = pages,
            onChange = { viewModel.downloadPages.value = it },
            tag = "setup_download_pages",
        )
        DownloadOption(
            icon = AppIcons.Headphones,
            title = stringResource(
                R.string.setup_download_recitation,
                reciter?.let { if (arabic) it.nameAr else it.nameEn }.orEmpty(),
            ),
            body = reciter?.sizes?.sum()?.takeIf { it > 0 }
                ?.let { stringResource(R.string.setup_download_recitation_body, sizeText(it, arabic)) }
                ?: stringResource(R.string.setup_download_recitation_body_unsized),
            checked = recitation,
            onChange = { viewModel.downloadRecitation.value = it },
            tag = "setup_download_recitation",
        )
        Hint(AppIcons.Download, stringResource(R.string.setup_downloads_hint))
    }
}

@Composable
private fun DownloadOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    tag: String,
) {
    val shape = MaterialTheme.shapes.large
    val field by animateColorAsState(if (checked) AppTheme.colors.primarySoft else AppTheme.colors.surface, Motion.fade(), label = "field")
    val ring by animateColorAsState(if (checked) AppTheme.colors.primary else AppTheme.extra.hairline, Motion.fade(), label = "ring")
    Row(
        Modifier.fillMaxWidth().clip(shape).background(field).border(if (checked) 2.dp else 1.dp, ring, shape)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange)
            .padding(16.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(if (checked) AppTheme.colors.primary else AppTheme.colors.raised),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = if (checked) AppTheme.colors.onPrimary else AppTheme.colors.primary, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.text)
            Spacer(Modifier.height(2.dp))
            Text(body, style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.textSecondary)
        }
        Checkbox(checked = checked, onCheckedChange = null)
    }
}

/** "1.2 GB" or "850 MB", in the UI's digits. */
@Composable
private fun sizeText(bytes: Long, arabic: Boolean): String {
    val locale = if (arabic) Locale.forLanguageTag("ar-u-nu-arab") else Locale.ENGLISH
    val mb = bytes / 1_000_000.0
    return if (mb >= 1000) {
        stringResource(R.string.setup_size_gb, String.format(locale, "%.1f", mb / 1000))
    } else {
        stringResource(R.string.setup_size_mb, String.format(locale, "%.0f", mb))
    }
}

// ---- shared pieces

/** A check in a disc when selected, an empty ring when not. */
@Composable
private fun CheckMark(selected: Boolean) {
    val field by animateColorAsState(if (selected) AppTheme.colors.primary else Color.Transparent, Motion.fade(), label = "check")
    Box(
        Modifier.size(24.dp).clip(CircleShape).background(field)
            .border(1.5.dp, if (selected) AppTheme.colors.primary else AppTheme.colors.textSecondary.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Icon(AppIcons.Check, null, tint = AppTheme.colors.onPrimary, modifier = Modifier.size(16.dp))
    }
}

/**
 * A quiet note under the choices. With [iconAsButton] the icon is drawn as the reader's round
 * toolbar button, so it can be recognised there.
 */
@Composable
private fun Hint(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, iconAsButton: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(AppTheme.colors.raised).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(36.dp).clip(CircleShape)
                .background(if (iconAsButton) AppTheme.colors.surface else Color.Transparent)
                .then(if (iconAsButton) Modifier.border(1.dp, AppTheme.extra.hairline, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = AppTheme.colors.goldInk, modifier = Modifier.size(20.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
            color = AppTheme.colors.textSecondary,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}
