package skywa1ker404.absencium.ui.onboarding

import skywa1ker404.absencium.ui.theme.pillBackground
import skywa1ker404.absencium.ui.theme.pillShape
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import skywa1ker404.absencium.ui.theme.CircleShape
import androidx.compose.foundation.verticalScroll
import me.rerere.rikkahub.ui.components.dots.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import skywa1ker404.absencium.data.settings.AppSettings
import skywa1ker404.absencium.data.settings.ColorEngine
import skywa1ker404.absencium.data.settings.ThemeMode
import skywa1ker404.absencium.data.settings.VisualQuality
import skywa1ker404.absencium.ui.REQUIRES_ANDROID_12
import skywa1ker404.absencium.ui.StorageViewModel
import skywa1ker404.absencium.ui.components.AnimatedPopup
import skywa1ker404.absencium.ui.components.AppCard
import skywa1ker404.absencium.ui.components.GreyedOut
import skywa1ker404.absencium.ui.components.ExpandChevron
import skywa1ker404.absencium.ui.components.HintText
import skywa1ker404.absencium.ui.components.OptionCard
import skywa1ker404.absencium.ui.components.PillButton
import skywa1ker404.absencium.ui.components.PopupShell
import skywa1ker404.absencium.ui.components.Reveal
import skywa1ker404.absencium.ui.components.SectionTitle
import skywa1ker404.absencium.ui.components.SliderCard
import skywa1ker404.absencium.ui.components.StepIndicator
import skywa1ker404.absencium.ui.components.SwitchCard
import skywa1ker404.absencium.ui.components.floatingGlass
import skywa1ker404.absencium.ui.containerViewModel
import skywa1ker404.absencium.ui.description
import skywa1ker404.absencium.ui.icons.AppIcons
import skywa1ker404.absencium.ui.label
import skywa1ker404.absencium.ui.settings.AttendanceSections
import skywa1ker404.absencium.ui.settings.AskAiToggle
import skywa1ker404.absencium.ui.profile.ProfileEditor
import skywa1ker404.absencium.ui.settings.GlassBlurSlider
import skywa1ker404.absencium.ui.settings.MomentumToggle
import skywa1ker404.absencium.ui.settings.PresetsPage
import skywa1ker404.absencium.ui.settings.SettingsViewModel
import skywa1ker404.absencium.ui.settings.StorageLocationSection
import skywa1ker404.absencium.ui.settings.StorageModuleToggles
import skywa1ker404.absencium.ui.settings.rememberSettingsViewModel
import skywa1ker404.absencium.ui.splash.AbsenciumMark
import skywa1ker404.absencium.ui.splash.ThemedStage
import skywa1ker404.absencium.ui.theme.LocalBackdrop
import skywa1ker404.absencium.ui.theme.LocalGlassEnabled
import skywa1ker404.absencium.ui.theme.LocalQuality
import skywa1ker404.absencium.ui.theme.isDarkTheme
import skywa1ker404.absencium.ui.theme.isMonetAndBlurSupported
import skywa1ker404.absencium.ui.theme.palette
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.launch
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import skywa1ker404.absencium.data.settings.AppStyle
import skywa1ker404.absencium.ui.settings.AppearancePreview
import skywa1ker404.absencium.ui.settings.DisplaySizeTiles
import skywa1ker404.absencium.ui.settings.StyleTiles
import skywa1ker404.absencium.ui.settings.ThemeModeTiles
import skywa1ker404.absencium.ui.settings.styleName
import skywa1ker404.absencium.ui.settings.ColorEngineChoices
import kotlin.math.roundToInt

/**
 * Pages: 0 welcome, 1 you (the Profile editor), 2 look (a short version of Appearance), 3 notes folder (these four are essential),
 * 4 attendance rules (just the goal and weekends), 5 subjects, 6 timetable (together "your classes"), 7 AI Features (with a quick provider setup) and 8 optional modules. From page 4 on the rest can be skipped.
 */
private const val PAGE_COUNT = 9
private const val ESSENTIAL_PAGES = 4
private const val CLASSES_END = 7
private const val STORAGE_PAGE = 3
private const val LAST_PAGE = PAGE_COUNT - 1

private const val PANEL_NONE = -1
private const val PANEL_QUALITY = 0
private const val PANEL_MODE = 1
private const val PANEL_THEME = 2
private const val PANEL_STYLE = 3
private const val PANEL_SIZE = 4
private const val PANEL_CORNERS = 5

/** Pixels of one-way scrolling before the Back and Next buttons fold to icons, and before they open again. */
private const val CompactTravelPx = 90f
private const val ExpandTravelPx = 60f

/**
 * The first-run setup. Its Profile page is the real Profile editor, and the other pages are short versions of their Settings pages; the whole screen follows the look being chosen. It asks for the essentials, then offers optional steps that can be skipped. The app shows it until it is
 * finished; the feature tour comes after it.
 */
@Composable
fun OnboardingScreen() {
    val settingsViewModel = rememberSettingsViewModel()
    val storageViewModel = containerViewModel { StorageViewModel(it) }
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val storage by storageViewModel.state.collectAsStateWithLifecycle()

    val pagerState = rememberPagerState(pageCount = { PAGE_COUNT })
    val scope = rememberCoroutineScope()
    val page = pagerState.currentPage
    val storageChosen = storage.mode != null
    var finishing by remember { mutableStateOf(false) }
    var showSkipDialog by rememberSaveable { mutableStateOf(false) }
    // Which of the four look options is open on the Look page. Kept here so changing the theme cannot close it.
    var panel by rememberSaveable { mutableIntStateOf(PANEL_NONE) }
    // Held as State and read only by the buttons, so scrolling does not recompose the pages.
    val compactState = remember { mutableStateOf(false) }

    fun goTo(target: Int) {
        scope.launch { pagerState.animateScrollToPage(target) }
    }

    fun finish() {
        if (finishing) return
        finishing = true
        settingsViewModel.completeOnboarding()
    }

    BackHandler(enabled = page > 0 && !finishing) {
        compactState.value = false
        goTo(page - 1)
    }

    // The notes folder is mandatory: a swipe past it settles back on it.
    val limit = if (storageChosen) LAST_PAGE else STORAGE_PAGE
    LaunchedEffect(pagerState.settledPage, limit) {
        if (pagerState.settledPage > limit) pagerState.animateScrollToPage(limit)
    }
    // Swiping sideways works like Next and Back and folds both buttons to icons.
    val dragged by pagerState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(dragged) { if (dragged) compactState.value = true }

    val scrollConnection = remember {
        object : NestedScrollConnection {
            // One-way distance; it restarts when the direction changes so small wobbles never flip the buttons.
            private var travelled = 0f

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val dy = available.y
                if (dy == 0f) return Offset.Zero
                if (travelled * dy < 0f) travelled = 0f
                travelled += dy
                if (travelled < -CompactTravelPx && !compactState.value) {
                    compactState.value = true
                } else if (travelled > ExpandTravelPx && compactState.value) {
                    compactState.value = false
                }
                return Offset.Zero
            }
        }
    }

    val glass = LocalGlassEnabled.current
    val backdrop = if (glass) rememberLayerBackdrop() else null

    // Every popup of every page frosts the page behind it under Liquid Glass, as on the app's own screens.
    CompositionLocalProvider(LocalBackdrop provides backdrop) {
    Box(modifier = Modifier.fillMaxSize().nestedScroll(scrollConnection)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
        ) {
            ThemedStage(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StepIndicator(current = page, total = PAGE_COUNT, barWidth = 8.dp, activeWidth = 24.dp, gap = 6.dp)
                        Crossfade(targetState = if (page < ESSENTIAL_PAGES) "Essential" else if (page < CLASSES_END) "Your classes" else "Optional", label = "stage") { stage ->
                            Text(
                                text = stage,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .pillBackground(MaterialTheme.colorScheme.primaryContainer)
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                            )
                        }
                    }

                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.weight(1f),
                        key = { it },
                    ) { index ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            when (index) {
                                0 -> WelcomePage()
                                1 -> {
                                    PageHeader("About you", "The same profile you can edit later. Everything is optional and stays on this phone.")
                                    ProfileEditor(autoSave = true)
                                }
                                2 -> LookPage(settings, settingsViewModel, panel) { panel = it }
                                3 -> {
                                    PageHeader("Where your notes live", "Choose a folder for your notes, PDFs and recordings. This one is required.")
                                    StorageLocationSection(storageViewModel)
                                    if (!storageChosen) HintText("Choose a folder to continue.")
                                }
                                4 -> {
                                    PageHeader("Attendance rules", "Set the attendance goal you want to stay above, and which weekend days are holidays.")
                                    AttendanceSections(settings, settingsViewModel)
                                }
                                5 -> {
                                    PageHeader("Your subjects", "Add what you study this semester.")
                                    SubjectsPage()
                                }
                                6 -> {
                                    PageHeader("Your timetable", "Add when each subject meets. Everything here can be changed later.")
                                    TimetablePage(settings)
                                }
                                7 -> {
PageHeader("AI Features", "Optional. Connect an AI to explain notes and read photos. You can skip this and do it later.")
                                    AskAiToggle(settings, settingsViewModel, ready = true)
                                    Reveal(visible = settings.askAiEnabled) { AiConfigurationBlock() }
                                    HintText(
                                        if (settings.askAiEnabled) "You can also do this later in Settings, Absencium AI."
                                        else "Turn AI Features on to connect a provider. Nothing is sent until you do.",
                                    )
                                }
                                else -> {
                                    PageHeader("Optional modules", "All off by default. Turn on what you want; each can be changed later in Settings.")
                                    MomentumToggle(settings, settingsViewModel)
                                    StorageModuleToggles(settings, settingsViewModel)
                                }
                            }
                            // Room so the last card can scroll clear of the floating buttons.
                            Spacer(modifier = Modifier.height(130.dp))
                        }
                    }
                }
            }
        }

        OnboardingBar(
            page = page,
            compactState = compactState,
            nextEnabled = (page != STORAGE_PAGE || storageChosen) && !finishing,
            backdrop = backdrop,
            onBack = {
                compactState.value = false
                goTo(page - 1)
            },
            onNext = {
                compactState.value = false
                if (page == LAST_PAGE) finish() else goTo(page + 1)
            },
            onSkip = { showSkipDialog = true },
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        // The skip question is a popup in this screen's own layer, so it can frost the page behind it.
        CompositionLocalProvider(LocalBackdrop provides backdrop) {
        AnimatedPopup(if (showSkipDialog) true else null) {
        PopupShell(onDismissRequest = { showSkipDialog = false }) {
            Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Skip the rest of the setup?", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Subjects, timetable and every setting can be added later in the app.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                ) {
                    PillButton(text = "No", onClick = { showSkipDialog = false }, tonal = true)
                    PillButton(
                        text = "Yes, Skip",
                        onClick = {
                            showSkipDialog = false
                            finish()
                        },
                    )
                }
            }
        }
        }
        }
    }
    }
}

@Composable
private fun PageHeader(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = title, style = MaterialTheme.typography.headlineMedium)
        Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ---------------------------------------------------------------------------------------------------------------------
// Page 2: the logo and the look options
// ---------------------------------------------------------------------------------------------------------------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LookPage(
    settings: AppSettings,
    viewModel: SettingsViewModel,
    panel: Int,
    onPanel: (Int) -> Unit,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    // A phone with little memory gets Performance suggested; the choice stays the student's.
    val suggested = remember {
        val manager = context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
        if (manager?.isLowRamDevice == true) VisualQuality.PERFORMANCE else VisualQuality.QUALITY
    }
    val glassOk = isMonetAndBlurSupported
    val panelBox = remember { BringIntoViewRequester() }
    // The panel that opens slides into view, so a tap near the top never leaves its choices below the fold.
    LaunchedEffect(panel) {
        if (panel != PANEL_NONE) {
            delay(180)
            panelBox.bringIntoView()
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // The logo is drawn in the theme being chosen below, so it changes as the options do.
        AbsenciumMark(size = 112.dp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Absencium",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "Make it yours first. Everything here can be changed later in Settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }

    fun toggle(target: Int) = onPanel(if (panel == target) PANEL_NONE else target)
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OptionTile(
            icon = AppIcons.Tune,
            title = "Visual quality",
            value = settings.visualQuality.label().removeSuffix(" mode"),
            open = panel == PANEL_QUALITY,
            modifier = Modifier.weight(1f).fillMaxHeight(),
            onClick = { toggle(PANEL_QUALITY) },
        )
        OptionTile(
            icon = AppIcons.Contrast,
            title = "Theme mode",
            value = settings.themeMode.label(),
            open = panel == PANEL_MODE,
            modifier = Modifier.weight(1f).fillMaxHeight(),
            onClick = { toggle(PANEL_MODE) },
        )
    }
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OptionTile(
            icon = AppIcons.Palette,
            title = "Themes",
            value = when {
                settings.appStyle == AppStyle.DOT_MATRIX -> "Black and white"
                settings.colorEngine == ColorEngine.PRESET -> settings.themePreset.palette().name
                else -> settings.colorEngine.label()
            },
            open = panel == PANEL_THEME,
            swatch = listOf(colors.primary, colors.secondary, colors.tertiary),
            modifier = Modifier.weight(1f).fillMaxHeight(),
            onClick = { toggle(PANEL_THEME) },
        )
        OptionTile(
            icon = AppIcons.AutoAwesome,
            title = "Style",
            value = styleName(settings.appStyle),
            open = panel == PANEL_STYLE,
            modifier = Modifier.weight(1f).fillMaxHeight(),
            onClick = { toggle(PANEL_STYLE) },
        )
    }
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OptionTile(
            icon = AppIcons.FormatSize,
            title = "Text size",
            value = settings.displaySize.label,
            open = panel == PANEL_SIZE,
            modifier = Modifier.weight(1f).fillMaxHeight(),
            onClick = { toggle(PANEL_SIZE) },
        )
        val cornersFixed = settings.appStyle == AppStyle.PIXELATED
        OptionTile(
            icon = AppIcons.ViewAgenda,
            title = "Corners",
            value = if (cornersFixed) "Set by Pixelated" else "${settings.cornerRadiusDp} dp",
            open = panel == PANEL_CORNERS,
            enabled = !cornersFixed,
            modifier = Modifier.weight(1f).fillMaxHeight(),
            onClick = { toggle(PANEL_CORNERS) },
        )
    }

    // Only one panel is open at a time; each opens below the grid with the app's springy expansion.
    Column(modifier = Modifier.fillMaxWidth().bringIntoViewRequester(panelBox)) {
        Reveal(visible = panel == PANEL_QUALITY) {
            PanelColumn {
                VisualQuality.entries.forEach { level ->
                    OptionCard(
                        title = level.label(),
                        subtitle = if (level == suggested) "${level.description()}\nSuggested for this phone" else level.description(),
                        selected = settings.visualQuality == level,
                        onClick = { viewModel.setVisualQuality(level) },
                    )
                }
            }
        }
        Reveal(visible = panel == PANEL_MODE) {
            PanelColumn {
                ThemeModeTiles(selected = settings.themeMode, onSelect = viewModel::setThemeMode)
                Reveal(visible = settings.themeMode != ThemeMode.LIGHT) {
                    SwitchCard(
                        title = "Pure black in dark mode",
                        subtitle = "Black backgrounds. Saves power on OLED screens.",
                        checked = settings.pureBlack,
                        onCheckedChange = { viewModel.setPureBlack(it) },
                    )
                }
            }
        }
        Reveal(visible = panel == PANEL_THEME) {
            PanelColumn {
                if (settings.appStyle == AppStyle.DOT_MATRIX) {
                    HintText("Dot matrix is black and white with one red accent, so it has no colour themes. Pick another style to choose colours.")
                } else {
                    ColorEngineChoices(
                        settings = settings,
                        onSelect = viewModel::setColorEngine,
                        onPresetSelected = viewModel::setThemePreset,
                        onGlassToggle = viewModel::setLiquidGlass,
                        onFrostedToggle = viewModel::setFrostedOverlays,
                        showGlass = false,
                    )
                }
            }
        }
        Reveal(visible = panel == PANEL_STYLE) {
            PanelColumn {
                StyleTiles(selected = settings.appStyle, onSelect = viewModel::setAppStyle)
                HintText(
                    when (settings.appStyle) {
                        AppStyle.DEFAULT -> "The standard Absencium look."
                        AppStyle.LIQUID_GLASS -> if (glassOk) "Translucent frosted glass on your colour theme." else REQUIRES_ANDROID_12
                        AppStyle.PIXELATED -> "Stepped, square corners on your colour theme."
                        AppStyle.DOT_MATRIX -> "Black and white with one red accent and a dot-matrix font."
                    },
                )
                Reveal(visible = settings.appStyle == AppStyle.LIQUID_GLASS && glassOk) {
                    GreyedOut(disabled = settings.visualQuality == VisualQuality.PERFORMANCE) {
                        PanelColumn(topPadding = 0.dp) {
                            GlassBlurSlider(settings.glassBlurDp) { viewModel.setGlassBlur(it) }
                            SwitchCard(
                                title = "Frosted popups",
                                subtitle = "Profile, search, Add note and dialogs",
                                checked = settings.frostedOverlays,
                                onCheckedChange = { viewModel.setFrostedOverlays(it) },
                            )
                        }
                    }
                }
            }
        }
        Reveal(visible = panel == PANEL_SIZE) {
            PanelColumn {
                DisplaySizeTiles(selected = settings.displaySize, onSelect = viewModel::setDisplaySize)
                HintText("Scales text, icons and spacing everywhere in Absencium.")
            }
        }
        Reveal(visible = panel == PANEL_CORNERS) {
            PanelColumn {
                SliderCard(
                    title = "Corner radius",
                    subtitle = "How round cards, sheets and buttons are",
                    value = settings.cornerRadiusDp,
                    range = AppSettings.MIN_CORNER_RADIUS..AppSettings.MAX_CORNER_RADIUS,
                    valueLabel = { "${it}dp" },
                    onValueChangeFinished = viewModel::setCornerRadius,
                )
            }
        }
    }

    // What the choices above add up to: a small app that works, so a look can be felt before it is kept.
    AppearancePreview(settings)
    PillButton(
        text = "Reset the look",
        tonal = true,
        compact = true,
        onClick = {
            val d = AppSettings()
            viewModel.setThemeMode(d.themeMode)
            viewModel.setColorEngine(d.colorEngine)
            viewModel.setAppStyle(d.appStyle)
            viewModel.setVisualQuality(d.visualQuality)
            viewModel.setDisplaySize(d.displaySize)
            viewModel.setCornerRadius(d.cornerRadiusDp)
            viewModel.setPureBlack(d.pureBlack)
            viewModel.setGlassBlur(d.glassBlurDp)
            viewModel.setFrostedOverlays(d.frostedOverlays)
            onPanel(PANEL_NONE)
        },
    )
}

@Composable
private fun PanelColumn(topPadding: Dp = 12.dp, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = topPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) { content() }
}

/**
 * A button-shaped option of the Look page: icon, what it controls, what is chosen, and a chevron that turns when open. [swatch] adds
 * a few colour dots (the theme's own colours) beside the icon.
 */
@Composable
private fun OptionTile(
    icon: ImageVector,
    title: String,
    value: String,
    open: Boolean,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    swatch: List<Color> = emptyList(),
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    AppCard(
        modifier = modifier.graphicsLayer { alpha = if (enabled) 1f else 0.5f },
        onClick = if (enabled) onClick else null,
        highlighted = open || active,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(22.dp))
                if (swatch.isNotEmpty()) {
                    Row(modifier = Modifier.padding(start = 10.dp), horizontalArrangement = Arrangement.spacedBy((-4).dp)) {
                        swatch.forEach { c -> Box(modifier = Modifier.size(14.dp).clip(pillShape()).background(c).border(1.dp, colors.surface, pillShape())) }
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                if (enabled) ExpandChevron(expanded = open)
            }
            Text(text = title, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            Text(text = value, style = MaterialTheme.typography.titleSmall, maxLines = 2)
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------------
// The bottom buttons: Back, Skip and Next
// ---------------------------------------------------------------------------------------------------------------------

private val BarHeight = 56.dp
private val BackWidth = 100.dp
private val NextWidth = 116.dp
private val SkipSize = 52.dp
private val BarGap = 10.dp

/**
 * Next, and once the setup has moved on, Back beside it, like the navigation pill: each button is a pane of glass (or a
 * plain tonal pill) that shows its label while the page is still and folds to just its icon while the page is scrolled
 * or swiped. Tapping either opens both again.
 *
 * Back springs in when the first Next is tapped, pushing Next to the right. On the optional pages a round Skip springs
 * in between them; it never grows a label. Widths animate with the Expressive spring, so everything slides and bounces
 * instead of jumping.
 */
@Composable
private fun OnboardingBar(
    page: Int,
    compactState: State<Boolean>,
    nextEnabled: Boolean,
    backdrop: LayerBackdrop?,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val q = LocalQuality.current
    val compact = compactState.value
    val hasBack = page > 0
    val hasSkip = page >= ESSENTIAL_PAGES
    val spring = q.spring<Dp>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)

    val backWidth by animateDpAsState(if (!hasBack) 0.dp else if (compact) BarHeight else BackWidth, spring, label = "backWidth")
    val nextWidth by animateDpAsState(if (compact) BarHeight else NextWidth, spring, label = "nextWidth")
    val skipWidth by animateDpAsState(if (hasSkip) SkipSize else 0.dp, spring, label = "skipWidth")
    val backGap by animateDpAsState(if (hasBack) BarGap else 0.dp, spring, label = "backGap")
    val skipGap by animateDpAsState(if (hasSkip) BarGap else 0.dp, spring, label = "skipGap")
    val last = page == LAST_PAGE

    Row(
        modifier = modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (backWidth > 0.5.dp) {
            BarButton(
                width = backWidth,
                compactWidth = BarHeight,
                expandedWidth = BackWidth,
                label = "Back",
                icon = AppIcons.ChevronLeft,
                iconFirst = true,
                primary = false,
                enabled = true,
                backdrop = backdrop,
                onClick = onBack,
            )
        }
        Spacer(modifier = Modifier.width(backGap.coerceAtLeast(0.dp)))
        if (skipWidth > 0.5.dp) {
            // The circle pops: its scale follows the bouncy width, so it overshoots a little when it arrives.
            val pop = (skipWidth.value / SkipSize.value).coerceAtLeast(0f)
            Box(
                modifier = Modifier
                    .width(skipWidth.coerceAtLeast(0.dp))
                    .height(SkipSize)
                    .graphicsLayer {
                        scaleX = pop
                        scaleY = pop
                        alpha = pop.coerceIn(0f, 1f)
                    },
                contentAlignment = Alignment.Center,
            ) {
                BarButton(
                    width = SkipSize,
                    compactWidth = SkipSize,
                    expandedWidth = SkipSize,
                    label = null,
                    icon = AppIcons.SkipNext,
                    iconFirst = true,
                    primary = false,
                    enabled = true,
                    backdrop = backdrop,
                    description = "Skip the rest of the setup",
                    height = SkipSize,
                    onClick = onSkip,
                )
            }
        }
        Spacer(modifier = Modifier.width(skipGap.coerceAtLeast(0.dp)))
        BarButton(
            width = nextWidth,
            compactWidth = BarHeight,
            expandedWidth = NextWidth,
            label = if (last) "Finish" else "Next",
            icon = if (last) AppIcons.Check else AppIcons.ChevronRight,
            iconFirst = false,
            primary = true,
            enabled = nextEnabled,
            backdrop = backdrop,
            onClick = onNext,
        )
    }
}

@Composable
private fun BarButton(
    width: Dp,
    compactWidth: Dp,
    expandedWidth: Dp,
    label: String?,
    icon: ImageVector,
    iconFirst: Boolean,
    primary: Boolean,
    enabled: Boolean,
    backdrop: LayerBackdrop?,
    onClick: () -> Unit,
    description: String? = null,
    height: Dp = BarHeight,
) {
    val q = LocalQuality.current
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = q.spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "barPress",
    )
    val tint = if (primary) colors.primaryContainer else colors.surfaceContainerHigh
    val content = if (primary) colors.onPrimaryContainer else colors.onSurface
    // 0 while folded to the icon, 1 when fully open; the label's width follows it so nothing is cut mid-morph.
    val span = (expandedWidth.value - compactWidth.value).coerceAtLeast(1f)
    val openness = ((width.value - compactWidth.value) / span).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .width(width.coerceAtLeast(0.dp))
            .height(height)
            .graphicsLayer {
                scaleX = press
                scaleY = press
                alpha = if (enabled) 1f else 0.5f
            }
            .floatingGlass(backdrop, pillShape(), tint)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.wrapContentWidth(Alignment.CenterHorizontally, unbounded = true),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (iconFirst) Icon(icon, contentDescription = description ?: label, tint = content, modifier = Modifier.size(24.dp))
            if (label != null) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = content,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .collapseWidth { openness }
                        .padding(start = if (iconFirst) 6.dp else 0.dp, end = if (iconFirst) 0.dp else 6.dp)
                        .graphicsLayer { alpha = openness },
                )
            }
            if (!iconFirst) Icon(icon, contentDescription = description ?: label, tint = content, modifier = Modifier.size(24.dp))
        }
    }
}

/** Lays its content out at full size but reports only [fraction] of its width, so a label can fold away smoothly. */
private fun Modifier.collapseWidth(fraction: () -> Float): Modifier =
    this.layout { measurable, constraints ->
        val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
        val shown = (placeable.width * fraction().coerceIn(0f, 1f)).roundToInt()
        layout(shown, placeable.height) { placeable.place(0, 0) }
    }.clipToBounds()
