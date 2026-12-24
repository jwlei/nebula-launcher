package com.supernova.launcher.onboarding

import android.app.WallpaperManager
import com.supernova.launcher.ui.theme.AccentTheme
import android.content.ComponentName
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Toast
import android.widget.TextView
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.supernova.launcher.HomeRole
import com.supernova.launcher.R
import com.supernova.launcher.appGraph
import com.supernova.launcher.data.AutoBackupName
import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.DeviceProfile
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.databinding.ActivityOnboardingBinding
import com.supernova.launcher.runLogged
import com.supernova.launcher.ui.LabelFont
import com.supernova.launcher.ui.LabelStyler
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.ColorPreset
import com.supernova.launcher.ui.theme.ColorPresets
import com.supernova.launcher.ui.theme.PresetPick
import com.supernova.launcher.ui.PressScale
import com.supernova.launcher.ui.WideScreen
import com.supernova.launcher.ui.BlurSupport
import com.supernova.launcher.ui.settings.AboutLinks
import com.supernova.launcher.ui.settings.EnumLabels
import com.supernova.launcher.ui.settings.preview.MiniGridView
import com.supernova.launcher.ui.theme.AccentColor
import com.supernova.launcher.ui.theme.ThemeEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

// The first-run wizard. A welcome page (the import line, Design my home
// screen, the privacy policy), then six choices - a preset, a colour, the
// icons' shape and finish, how much a page holds, and the app names - each
// a few tiles under a live preview of the home screen over the real
// wallpaper, and last the finished home with Set as my home screen. Every
// choice is applied the moment it is tapped, so the preview is the home
// screen itself, and every one is a bundle of settings Settings already has
// (OnboardingChoices). Nothing asks for a permission or the keyboard.
//
// The fresh-install home screen is planted as the wizard opens, so it is
// there under the first run and in the preview; picking another grid
// plants it again on that grid. The starting picks come with the planting
// only: a run that opens again, after one left unfinished, shows the home
// screen as it now is and changes nothing until something is picked (#583).
// Nebula: a grid picked then plants it again only while it is still as
// planted (PlantedLayout), whichever run planted it, where upstream leaves
// that to the run that did.
// Finishing, skipping or restoring a backup writes onboarding_done and
// homePromptShown together, so the launcher's own home prompt never asks
// again; a restore writes them as it lands, not once the home-role prompt
// answers, which a process restart loses. Settings' "Quick start" re-runs it
// with EXTRA_RERUN: the same pages over the current setup, back to Settings
// at the end.
class OnboardingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOnboardingBinding
    private val viewModel: LauncherViewModel by viewModels { LauncherViewModel.Factory(appGraph) }
    private val isRerun by lazy { intent.getBooleanExtra(EXTRA_RERUN, false) }
    private val profile by lazy { DeviceProfile.forDevice(this) }
    private val accents by lazy { AccentColor.curated.associateWith { ThemeEngine.accentColor(this, it) } }
    private var seedJob: Job? = null

    private var step = STEP_WELCOME

    // The preset step's Shuffle was the last pick there, so it, not a
    // preset, shows as chosen.
    private val shuffle = ShufflePick()
    private val homeAsk = HomeAsk()

    // The current step's tiles.
    private var tiles = OnboardingTiles(this)

    // The current step's text that follows the settings (the colour's name,
    // the shape's).
    private var liveText: Pair<TextView, (LauncherPrefs) -> CharSequence>? = null

    // The backup brought its own home screen and settings: nothing is left
    // to set up but making it the home app, as the last page would.
    private val backup = com.supernova.launcher.ui.BackupTransfer(
        this, { viewModel },
        onRestored = { viewModel.markOnboardingComplete() },
        onImported = { askHomeRoleThen(::finishOnboarding) }
    )

    // What Set as my home screen does once the default-home prompt answers
    // waits in OnboardingHomeHandover, which the home screen can answer too.
    private val requestHomeRole =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            val then = OnboardingHomeHandover.answered(this)
            // Nebula: a no keeps the run on its last step, which says so
            // (HomeAsk); after an import, asked from Welcome, it goes there.
            if (then != null && homeAsk.wasDeclined(this)) goTo(STEP_DONE) else then?.invoke()
        }

    // A choice just tapped, as the settings will be once its write lands:
    // the tiles and the preview show it at once rather than a round trip
    // through the store later.
    private var pendingPrefs: LauncherPrefs? = null
    private val clearPending = Runnable {
        pendingPrefs = null
        refreshChoices(prefs)
        rebindPreview()
    }

    // Nebula: a Quick start had a choice tapped, and was left with Done.
    private var rerunChanged = false
    private var leftWithDone = false

    // The settings as the screen shows them. Nebula: with the grid and dock of
    // the home screen the run sets up (RunHome).
    private val prefs: LauncherPrefs get() = home.shown(storedPrefs)
    private val storedPrefs: LauncherPrefs get() = pendingPrefs ?: viewModel.state.value.prefs
    private val home by lazy { RunHome(isRerun, wide = DeviceProfile.isWide(this)) }
    private val sizedHome: SizedHome get() = SizedHome(home.screen(storedPrefs), profile)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AccentTheme.apply(this, viewModel.state.value.prefs)
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // Nebula: on a wide screen, the preview beside the choices.
        OnboardingColumns.apply(binding)
        step = savedInstanceState?.getInt(KEY_STEP, STEP_WELCOME) ?: openingStep()
        shuffle.restore(savedInstanceState)
        homeAsk.restore(savedInstanceState)
        setUpWindow()
        setUpPreview()

        listOf(binding.onboardingWelcome.welcomeGetStarted, binding.onboardingNext).forEach(PressScale::attach)
        binding.onboardingWelcome.welcomeGetStarted.setOnClickListener { goTo(STEP_PRESET) }
        binding.onboardingWelcome.welcomeImport.setOnClickListener { backup.pickImportFile() }
        binding.onboardingWelcome.welcomePrivacy.setOnClickListener {
            AboutLinks.open(this, getString(R.string.about_privacy_url))
        }
        binding.onboardingBack.setOnClickListener { goTo(step - 1) }
        binding.onboardingSkip.setOnClickListener { goTo(STEP_DONE) }
        OnboardingSpeech.buttons(binding)
        binding.onboardingNext.setOnClickListener {
            if (step == STEP_DONE) askHomeRoleThen { finishOnboarding() } else goTo(step + 1)
        }
        onBackPressedDispatcher.addCallback(this) {
            when {
                step > STEP_WELCOME -> goTo(step - 1)
                isRerun -> finish()
                // The first run can't be backed out of: Back stays on the
                // welcome page.
                else -> Unit
            }
        }
        repeat(CHOICE_STEPS) {
            val params = LinearLayout.LayoutParams(dp(SEGMENT_DP), dp(SEGMENT_HEIGHT_DP))
            if (it > 0) params.marginStart = dp(SEGMENT_GAP_DP)
            binding.onboardingProgress.addView(View(this), params)
        }
        showStep(animate = false)
        startRun(savedInstanceState)
        // The preview and the chosen tiles follow the settings and the layout
        // as they change.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state
                    .filter { it.loaded }
                    .map { Triple(it.prefs, home.layout(it.prefs, it.model), it.iconGeneration) }
                    .distinctUntilChanged()
                    .collectLatest { (stored, model, _) ->
                        // The tapped choice has landed.
                        if (stored == pendingPrefs) {
                            pendingPrefs = null
                            binding.root.removeCallbacks(clearPending)
                        }
                        refreshChoices(prefs)
                        val icons = withContext(Dispatchers.Default) { iconsFor(model) }
                        lastPreview = Triple(prefs, model, icons)
                        binding.onboardingPreview.bind(prefs, model, icons + drawnIcons(prefs).orEmpty())
                        if (prefetchStep != step) startPrefetch()
                    }
            }
        }
    }

    private fun startRun(savedInstanceState: Bundle?) {
        // Nebula: made again while the home-role question was up: its
        // answer comes to this run (OnboardingHomeHandover.isWaiting).
        if (savedInstanceState?.getBoolean(KEY_ASKING) == true) OnboardingHomeHandover.asked(this, ::finishOnboarding)
        if (isRerun) {
            // Nebula: each choice is saved as it is tapped, so Quick start
            // keeps the setup it opened over in Automatic backups first.
            if (savedInstanceState == null) viewModel.writeAutoBackupOnce(AutoBackupName.Cause.QUICK_START)
            rerunChanged = savedInstanceState?.getBoolean(KEY_CHANGED) == true
        } else {
            // The first run starts on Nebula's own preset, the wallpaper's
            // colours and Roomy. Nebula: once per install, before the layout's
            // one planting: a run opened again (Home pressed part way, then
            // the screen recreated) keeps whatever was picked and arranged
            // since, as a rotation does.
            seedJob = lifecycleScope.launch {
                if (!viewModel.defaultLayoutSeeded()) chooseStart()
                withContext(NonCancellable) { viewModel.seedDefaultLayout() }
            }
        }
    }

    // Nebula: a first run the home screen opened again starts on the step it
    // was left on, as a rotation's saved step does (OnboardingResume).
    private fun openingStep(): Int = OnboardingResume.openingStep(
        intent.getIntExtra(OnboardingResume.EXTRA_STEP, STEP_WELCOME), isRerun, STEP_WELCOME..STEP_DONE
    )

    private fun chooseStart() = choose(OnboardingChoices.start(prefs, wallpaperColors?.first, accents, profile))

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_STEP, step)
        shuffle.save(outState)
        homeAsk.save(outState)
        outState.putBoolean(KEY_ASKING, OnboardingHomeHandover.isWaiting(this))
        outState.putBoolean(KEY_CHANGED, rerunChanged)
    }

    // Nebula: a Quick start left any way but Done (Back, the arrow) keeps
    // what was tapped; one short line says where the setup from before is.
    override fun finish() {
        if (OnboardingResume.tellsOfBackup(isRerun, rerunChanged, leftWithDone)) {
            Toast.makeText(applicationContext, R.string.onboarding_rerun_backup, Toast.LENGTH_LONG).show()
        }
        super.finish()
    }

    // Edge to edge: light system bar icons on the dark page, the pages clear
    // of both bars, and a centred column on a tablet.
    private fun setUpWindow() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        @Suppress("DEPRECATION")
        window.statusBarColor = Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        WindowCompat.getInsetsController(window, binding.root).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val width = view.resources.displayMetrics.widthPixels - bars.left - bars.right
            val gutter = WideScreen.gutterPx(view.context, width)
            val flowGutter = OnboardingColumns.gutter(view.context, gutter)
            binding.onboardingFlow.setPadding(bars.left + flowGutter, bars.top, bars.right + flowGutter, bars.bottom)
            binding.onboardingWelcome.root.setPadding(bars.left + gutter, bars.top, bars.right + gutter, bars.bottom)
            binding.onboardingPreview.topInset = bars.top
            binding.onboardingPreview.bottomInset = bars.bottom
            insets
        }
    }

    // The last state the preview drew, to draw again when its size lands.
    private var lastPreview: Triple<LauncherPrefs, LauncherModel, Map<String, Drawable>>? = null

    private fun setUpPreview() {
        val pane = binding.onboardingPreviewPane
        pane.showsWallpaper = true
        pane.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, dp(PANE_RADIUS_DP).toFloat())
            }
        }
        pane.clipToOutline = true
        val preview = binding.onboardingPreview
        preview.pivotX = 0f
        preview.pivotY = 0f
        // The phone's outline, which shows while the whole screen is in view
        // (applyCamera hides it up close, where only its edges would show).
        preview.background = GradientDrawable().apply {
            cornerRadius = dp(FRAME_RADIUS_DP).toFloat()
            setStroke(dp(FRAME_STROKE_DP), FRAME_COLOR)
        }
        // The preview stands for the whole window, whatever the pane's size.
        // Nebula: upright on a phone turned sideways (OnboardingColumns.homeSize).
        binding.root.addOnLayoutChangeListener { root, _, _, _, _, _, _, _, _ ->
            val size = OnboardingColumns.homeSize(this, root.width, root.height)
            if (!preview.standFor(size)) return@addOnLayoutChangeListener
            lastPreview?.let { (prefs, model, icons) -> preview.bind(prefs, model, icons) }
            preview.requestLayout()
            root.post { applyCamera(animate = false) }
        }
        pane.addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
            if (right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop) {
                pane.post { applyCamera(animate = false) }
            }
        }
    }

    // The whole screen in view, or up close to the bottom rows and the dock
    // for the steps about the icons themselves.
    private fun applyCamera(animate: Boolean) {
        val pane = binding.onboardingPreviewPane
        val preview = binding.onboardingPreview
        val paneEmpty = pane.width == 0 || pane.height == 0
        if (paneEmpty || preview.homeWidth == 0 || preview.homeHeight == 0) return
        val homeW = preview.homeWidth.toFloat()
        val homeH = preview.homeHeight.toFloat()
        val scale: Float
        val x: Float
        val y: Float
        if (step in CLOSE_STEPS) {
            scale = pane.width / homeW
            x = 0f
            // Nebula: for the names, down to the page's last row, over the
            // dock, which has none.
            val foot = if (step == STEP_NAMES && preview.pageBottom > 0) preview.pageBottom.toFloat() else homeH
            y = pane.height - foot * scale
        } else {
            scale = min(pane.width / homeW, pane.height / homeH) * FIT_MARGIN
            x = (pane.width - homeW * scale) / 2f
            y = (pane.height - homeH * scale) / 2f
        }
        val frame = preview.background
        val frameAlpha = if (step in CLOSE_STEPS) 0 else OPAQUE_ALPHA
        if (animate) {
            preview.animate().scaleX(scale).scaleY(scale).translationX(x).translationY(y)
                .setDuration(CAMERA_MS).setInterpolator(DecelerateInterpolator(2f)).start()
            if (frame != null && frame.alpha != frameAlpha) {
                android.animation.ValueAnimator.ofInt(frame.alpha, frameAlpha).apply {
                    duration = CAMERA_MS
                    addUpdateListener { frame.alpha = it.animatedValue as Int }
                    start()
                }
            }
        } else {
            preview.animate().cancel()
            preview.scaleX = scale
            preview.scaleY = scale
            preview.translationX = x
            preview.translationY = y
            frame?.alpha = frameAlpha
        }
    }

    // Each item's icon on the preview's page and in the dock, copies of the
    // launcher's own so the home screen's views keep theirs.
    private fun iconsFor(model: LauncherModel): Map<String, Drawable> {
        val catalog = viewModel.appCatalog()
        val components = HashMap<String, String>()
        val icons = model.items
            .filter { it.container == ContainerType.DOCK || it.container == ContainerType.WORKSPACE && it.page == 0 }
            .filter { it.itemType == ItemType.APP || it.itemType == ItemType.SHORTCUT }
            .mapNotNull { item ->
                val pkg = item.packageName ?: return@mapNotNull null
                val cls = item.className.takeIf { item.itemType == ItemType.APP }
                val app = catalog.mainActivityFor(pkg, item.userSerial, cls)
                    ?: catalog.mainActivityFor(pkg, item.userSerial)
                    ?: return@mapNotNull null
                // An icon edited in Settings is the launcher's to draw.
                val edited = catalog.overrideFor(app.userSerial, app.packageName, app.className) != null
                if (app.userSerial == catalog.ownSerial && !edited) {
                    components[item.id] = "${app.packageName}/${app.className}"
                }
                val icon = catalog.iconFor(app) ?: return@mapNotNull null
                item.id to (icon.constantState?.newDrawable(resources)?.mutate() ?: icon)
            }
            .toMap()
        previewComponents = components
        return icons
    }

    // The preview's items' launcher components (its own profile's), by
    // item id, as the last pass found them: what PreviewIcons draws (an
    // icon edited in Settings stays out).
    @Volatile private var previewComponents: Map<String, String> = emptyMap()

    private val previewIcons by lazy {
        PreviewIcons(this) { component ->
            ComponentName.unflattenFromString(component)?.let { name ->
                runCatching { packageManager.getActivityIcon(name) }.getOrNull()
            }
        }
    }
    private var prefetchJob: Job? = null
    private var prefetchStep = -1

    // The preview's icons as PreviewIcons drew them for these settings, by
    // item id; null while any is still to draw.
    private fun drawnIcons(prefs: LauncherPrefs): Map<String, Drawable>? {
        val components = previewComponents
        val byComponent = previewIcons.cached(components.values, prefs) ?: return null
        return components.mapNotNull { (id, component) -> byComponent[component]?.let { id to it } }.toMap()
    }

    // Draws every option of the step ahead of its tap, one after another.
    private fun startPrefetch() {
        prefetchJob?.cancel()
        prefetchStep = step
        val components = previewComponents.values.toList()
        if (components.isEmpty()) return
        val base = prefs
        val night = night()
        val options = when (step) {
            STEP_SHAPE -> OnboardingChoices.SHAPES.map { OnboardingChoices.shapeWrites(it) }
            STEP_PRESET -> ColorPreset.entries.map { PresetPick.writes(base, it) }
            STEP_FINISH -> PresetStep.finishes(base, blurs).map { it.writes(base, night) }
            else -> return
        }.map { com.supernova.launcher.data.LauncherPreferences.applied(base, it) }
        prefetchJob = lifecycleScope.launch(Dispatchers.Default) {
            for (option in options) previewIcons.render(components, option) { isActive }
        }
    }

    // A tap whose icons aren't drawn yet: those first, then the rest.
    private fun drawNow(expected: LauncherPrefs) {
        prefetchJob?.cancel()
        val components = previewComponents.values.toList()
        if (components.isEmpty() || !previewIcons.handles(expected)) return
        prefetchJob = lifecycleScope.launch {
            withContext(Dispatchers.Default) { previewIcons.render(components, expected) { isActive } }
            if (prefs == expected) rebindPreview()
            startPrefetch()
        }
    }

    // The preview again with what is known now: the settings shown, and
    // the drawn icons over the launcher's.
    private fun rebindPreview() {
        val (_, model, icons) = lastPreview ?: return
        binding.onboardingPreview.bind(prefs, model, icons + drawnIcons(prefs).orEmpty())
    }

    private fun goTo(target: Int) {
        if (target !in STEP_WELCOME..STEP_DONE || target == step) return
        step = target
        // Nebula: kept until the first run finishes, for the home screen to
        // open it here again should it be left (OnboardingResume).
        if (!isRerun) viewModel.keepOnboardingStep(target)
        showStep(animate = true)
    }

    private fun showStep(animate: Boolean) {
        val welcome = binding.onboardingWelcome.root
        OnboardingSpeech.step(binding, step, CHOICE_STEPS)
        if (step == STEP_WELCOME) {
            welcome.animate().cancel()
            welcome.visibility = View.VISIBLE
            welcome.alpha = 1f
        } else if (welcome.isVisible) {
            if (animate) {
                welcome.animate().alpha(0f).setDuration(FADE_MS)
                    .withEndAction { welcome.visibility = View.GONE }.start()
            } else {
                welcome.visibility = View.GONE
            }
        }
        if (step == STEP_WELCOME) return

        binding.onboardingSkip.visibility = if (step == STEP_DONE) View.INVISIBLE else View.VISIBLE
        binding.onboardingNext.setText(
            when {
                step != STEP_DONE -> R.string.next
                // Nebula: Done too where Nebula is the home app already.
                !asksForHome() -> R.string.onboarding_done_rerun
                else -> R.string.onboarding_set_home
            }
        )
        for (index in 0 until binding.onboardingProgress.childCount) {
            binding.onboardingProgress.getChildAt(index).background = GradientDrawable().apply {
                cornerRadius = dp(SEGMENT_HEIGHT_DP).toFloat()
                setColor(if (index < step) Color.WHITE else getColor(R.color.onboardingTrack))
            }
        }
        buildStep()
        // Each step opens at its title: the panel is one scroll view for
        // every step, so a scroll on the last one would cut this one's top.
        binding.onboardingPanelScroll.scrollTo(0, 0)
        startPrefetch()
        refreshChoices(prefs)
        applyCamera(animate)
        if (animate) {
            binding.onboardingPanel.alpha = 0f
            binding.onboardingPanel.animate().alpha(1f).setDuration(FADE_MS).start()
        }
    }

    private fun buildStep() {
        tiles = OnboardingTiles(this)
        liveText = null
        val options = binding.onboardingOptions
        options.removeAllViews()
        val content: View = when (step) {
            STEP_PRESET -> buildPresets()
            STEP_COLOR -> buildColors()
            STEP_SHAPE -> buildShapes()
            STEP_FINISH -> buildFinishes()
            STEP_DENSITY -> buildDensities()
            STEP_NAMES -> buildNames()
            else -> buildDone()
        }
        options.addView(content, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL
        ))
    }

    private fun setTexts(title: Int, subtitle: CharSequence) {
        binding.onboardingTitle.setText(title)
        binding.onboardingSubtitle.text = subtitle
    }

    private fun refreshChoices(prefs: LauncherPrefs) {
        for (choice in tiles.choices) {
            val chosen = choice.isChosen(prefs)
            // TalkBack says "selected" for this by itself: the name leaves it out.
            choice.view.isSelected = chosen
            choice.view.contentDescription = choice.label
            choice.onChosen(chosen)
        }
        liveText?.let { (view, text) -> view.text = text(prefs) }
    }

    // Writes a choice. A new grid on the first run plants the home screen
    // again for it, so its apps keep their places. byHand: the person's own
    // pick, not Shuffle's (ShufflePick.picked).
    private fun choose(chosen: List<PrefWrite<*>>, byHand: Boolean = true) {
        val current = prefs
        val writes = home.writes(chosen, storedPrefs, viewModel.state.value.model)
        val gridMoves = writes.any {
            it.spec == Pref.gridCols && it.value != current.gridCols ||
                it.spec == Pref.gridRows && it.value != current.gridRows ||
                it.spec == Pref.dockCount && it.value != current.dockCount
        }
        viewModel.setAll(writes, replant = gridMoves && !isRerun)
        if (isRerun) rerunChanged = true
        // Shown now: the chosen tile, and the preview with the icons it has
        // (re-rendered ones follow as they come). Should the write not come
        // back as worked out, the stored settings take over after a moment.
        pendingPrefs = com.supernova.launcher.data.LauncherPreferences.applied(storedPrefs, writes)
        val expected = prefs
        if (byHand) shuffle.picked(current, expected, sizedHome)
        binding.root.removeCallbacks(clearPending)
        binding.root.postDelayed(clearPending, PENDING_MS)
        refreshChoices(expected)
        val drawn = drawnIcons(expected)
        lastPreview?.let { (_, model, icons) ->
            binding.onboardingPreview.bind(expected, model, icons + drawn.orEmpty())
        }
        if (drawn == null) drawNow(expected)
    }

    // Preset -------------------------------------------------------------

    // Nebula: the first choice, where Supernova has its starting looks
    // (OnboardingChoices.Look, kept for its merges and its tests): a look
    // set the material a preset then set again, and Settings has no look to
    // go back to. Shuffle, the looks' last tile, is the presets' last.
    private fun buildPresets(): View {
        setTexts(R.string.onboarding_preset_title, getString(R.string.onboarding_preset_summary))
        val tile = PresetStep.Shuffle(getString(R.string.onboarding_shuffle), { shuffle.on }) {
            shuffle.shuffled(prefs, sizedHome)
            val now = night()
            val look = PresetStep.shuffleWrites(prefs, blurs, Random.Default) { worn, finishes ->
                OnboardingChoices.shuffleWrites(worn, profile, now, accents, Random.Default, finishes)
            }
            choose(look, byHand = false)
        }
        return PresetStep.build(this, tiles, prefs, tile) {
            // Nebula: a preset after a Shuffle is that preset, not the
            // preset under Shuffle's shape, grid and lettering.
            val back = shuffle.left(prefs, sizedHome, night())
            choose(back + PresetPick.writes(com.supernova.launcher.data.LauncherPreferences.applied(prefs, back), it))
        }
    }

    // Colour -------------------------------------------------------------

    private val wallpaperColors: Pair<Int, Int>? by lazy {
        runCatching {
            WallpaperManager.getInstance(this).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)?.let { colors ->
                colors.primaryColor.toArgb() to (colors.secondaryColor ?: colors.primaryColor).toArgb()
            }
        }.getOrNull() ?: SystemColour.accents(this)
    }

    private fun buildColors(): View {
        setTexts(R.string.onboarding_color_title, getString(R.string.onboarding_color_summary))
        val swatches = mutableListOf<View>()
        // Nebula: the system's own colours first, where it has some.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            swatches += tiles.swatch(
                getString(R.string.palette_system), SystemColour.swatch(this), { SystemColour.isChosen(it) }
            ) { choose(SystemColour.writes(prefs)) }
        }
        val wallpaper = wallpaperColors
        swatches += tiles.swatch(
            getString(R.string.palette_wallpaper),
            GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(wallpaper?.first ?: Color.GRAY, wallpaper?.second ?: Color.DKGRAY)
            ).apply { shape = GradientDrawable.OVAL },
            { WallpaperPick.chosen(it, accents) && !SystemColour.isChosen(it) }
        ) { choose(OnboardingChoices.wallpaperWrites(prefs, wallpaper?.first, accents)) }
        AccentColor.curated.forEach { accent ->
            val color = accents.getValue(accent)
            swatches += tiles.swatch(
                getString(EnumLabels.of(accent)),
                GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(color)
                },
                { OnboardingChoices.colourOf(it, accents) == accent }
            ) { choose(OnboardingChoices.accentWrites(prefs, accent, color)) }
        }
        val column = tiles.vertical()
        column.addView(tiles.grid(COLOR_COLUMNS, swatches, gapDp = OnboardingTiles.GAP_DP), tiles.matchWrap())
        val name = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = NAME_SP
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER_HORIZONTAL
        }
        liveText = name to { prefs -> colourName(prefs) }
        column.addView(name, tiles.matchWrap().apply { topMargin = dp(OnboardingTiles.GAP_DP * 2) })
        return column
    }

    private fun colourName(prefs: LauncherPrefs): CharSequence = when {
        SystemColour.isChosen(prefs) -> getString(R.string.palette_system)
        WallpaperPick.chosen(prefs, accents) -> getString(R.string.palette_wallpaper)
        else -> OnboardingChoices.colourOf(prefs, accents)?.let { getString(EnumLabels.of(it)) }.orEmpty()
    }

    // Shape --------------------------------------------------------------

    private fun buildShapes(): View {
        setTexts(R.string.onboarding_shape_title, "")
        liveText = binding.onboardingSubtitle to { prefs -> getString(EnumLabels.of(prefs.iconShape)) }
        val accent = AccentTheme.color(this, prefs)
        val views = OnboardingChoices.SHAPES.map { shape ->
            val swatch = ShapeSwatchView(this)
            swatch.shape = shape
            val holder = FrameLayout(this)
            holder.addView(swatch, FrameLayout.LayoutParams(dp(SHAPE_DP), dp(SHAPE_DP), Gravity.CENTER))
            val label = getString(EnumLabels.of(shape))
            val onChosen = { chosen: Boolean ->
                swatch.color = if (chosen) ColorUtils.blendARGB(accent, Color.WHITE, ACCENT_LIFT) else SHAPE_IDLE
            }
            val isChosen = { prefs: LauncherPrefs -> prefs.iconShape == shape }
            tiles.tile(label, holder, SHAPE_TILE_DP, isChosen, showLabel = false, onChosen = onChosen) {
                choose(OnboardingChoices.shapeWrites(shape))
            }
        }
        return tiles.grid(SHAPE_COLUMNS, views)
    }

    // Finish -------------------------------------------------------------

    private fun buildFinishes(): View {
        setTexts(R.string.onboarding_finish_title, getString(R.string.onboarding_finish_summary))
        // Nebula: each finish drawn on a corner of a home screen, with what
        // it does beside it (FinishSampleView).
        val shape = prefs.iconShape
        val accent = AccentTheme.color(this, prefs)
        val wallpaper = wallpaperColors ?: (Color.GRAY to Color.DKGRAY)
        val views = PresetStep.finishes(prefs, blurs).map { finish ->
            val content = FinishSampleView.tileContent(FinishSampleView(this, finish, shape, wallpaper, accent))
            val isChosen = { prefs: LauncherPrefs -> OnboardingChoices.Finish.of(prefs) == finish }
            val label = getString(R.string.name_then_about, getString(finish.labelRes), getString(finish.aboutRes))
            tiles.tile(label, content, FINISH_TILE_DP, isChosen, showLabel = false) {
                choose(finish.writes(prefs, night()))
            }
        }
        return tiles.grid(FINISH_COLUMNS, views)
    }

    // Density ------------------------------------------------------------

    private fun buildDensities(): View {
        setTexts(R.string.onboarding_density_title, getString(R.string.onboarding_density_summary))
        val views = OnboardingChoices.Density.entries.map { density ->
            val cols = density.cols(profile)
            val rows = density.rows(profile)
            val column = tiles.vertical()
            column.gravity = Gravity.CENTER_HORIZONTAL
            val mini = MiniGridView(this)
            mini.cellColor = MINI_GRID
            mini.set(rows, cols)
            column.addView(mini, LinearLayout.LayoutParams(dp(GRID_W_DP), dp(GRID_H_DP)))
            column.addView(TextView(this).apply {
                text = getString(R.string.onboarding_grid_size, cols, rows)
                setTextColor(getColor(R.color.onboardingSummary))
                textSize = SMALL_SP
            }, tiles.wrap().apply { topMargin = dp(OnboardingTiles.GAP_DP) })
            val isChosen = { prefs: LauncherPrefs -> OnboardingChoices.Density.of(prefs, profile) == density }
            val spoken = OnboardingSpeech.grid(this, density.labelRes, cols, rows)
            tiles.tile(getString(density.labelRes), column, DENSITY_TILE_DP, isChosen, spoken = spoken) {
                choose(density.writes(profile))
            }
        }
        return tiles.grid(views.size, views)
    }

    // Names --------------------------------------------------------------

    private fun buildNames(): View {
        setTexts(R.string.onboarding_names_title, getString(R.string.onboarding_names_summary))
        val views = OnboardingChoices.Names.entries.map { names ->
            val sample = WordFitText(this).apply {
                setText(R.string.onboarding_names_sample)
                setTextColor(Color.WHITE)
                setFullSize(SAMPLE_SP)
                gravity = Gravity.CENTER_HORIZONTAL
                typeface = LabelStyler.typefaceFor(names.font ?: LabelFont.DEFAULT)
                if (names.font == null) {
                    alpha = HIDDEN_ALPHA
                    paintFlags = paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                }
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }
            tiles.tile(getString(names.labelRes), sample, NAMES_TILE_DP, { OnboardingChoices.Names.of(it) == names }) {
                choose(names.writes())
            }
        }
        return tiles.grid(views.size, views)
    }

    // Done ---------------------------------------------------------------

    private fun buildDone(): View {
        setTexts(R.string.onboarding_done_title, "")
        liveText = binding.onboardingSubtitle to { prefs -> summary(prefs) }
        val column = tiles.vertical()
        column.addView(TextView(this).apply {
            if (!isRerun) setText(R.string.onboarding_done_quick_start)
            setTextColor(getColor(R.color.onboardingSummary))
            textSize = SMALL_TEXT_SP
        }, tiles.matchWrap())
        if (asksForHome()) {
            column.addView(TextView(this).apply {
                setTextColor(Color.WHITE)
                textSize = SMALL_TEXT_SP
                homeAsk.bind(this)
            }, tiles.matchWrap().apply { topMargin = dp(OnboardingTiles.GAP_DP) })
            column.addView(tryFirst(), tiles.wrap().apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = dp(OnboardingTiles.GAP_DP * 2)
            })
        }
        return column
    }

    // Nebula: into the launcher without the home-role question, quieter than
    // the button under it. The launcher's own prompt doesn't come after it
    // either (markOnboardingComplete).
    private fun tryFirst(): View = TextView(this).apply {
        setText(R.string.onboarding_try_first)
        setTextColor(getColor(R.color.onboardingTextQuiet))
        textSize = QUIET_SP
        gravity = Gravity.CENTER
        minHeight = dp(TOUCH_DP)
        setPadding(dp(OnboardingTiles.GAP_DP), 0, dp(OnboardingTiles.GAP_DP), 0)
        tiles.makeButton(this)
        setOnClickListener { finishOnboarding() }
    }

    // What the steps came to.
    private fun summary(prefs: LauncherPrefs): CharSequence = listOfNotNull(
        PresetStep.pickedName(prefs, shuffle.on, isRerun)?.let(::getString),
        getString(EnumLabels.of(prefs.iconShape)),
        OnboardingChoices.Finish.of(prefs)?.let { getString(it.labelRes) },
        colourName(prefs),
        OnboardingChoices.Density.of(prefs, profile)?.let { getString(it.labelRes) },
        OnboardingChoices.Names.of(prefs)?.let { getString(it.labelRes) }
    ).joinToString(getString(R.string.separator))

    // Home role and finishing ---------------------------------------------

    // Nebula: whether the last step is Set as my home screen. A Quick start's
    // is Done: asked there too, a no kept it on that step for good.
    private fun asksForHome(): Boolean = !isRerun && HomeRole.isNeeded(this)

    // Asked once, on Set as my home screen, and carries on whatever the
    // answer.
    private fun askHomeRoleThen(then: () -> Unit) {
        val request = (if (asksForHome()) homeAsk.request(this) else null) ?: return then()
        OnboardingHomeHandover.asked(this, then)
        runLogged("ask for home role") { requestHomeRole.launch(request) }.onFailure {
            OnboardingHomeHandover.answered(this)?.invoke()
        }
    }

    private fun finishRun() {
        finish()
        OnboardingHomeHandover.finished(this)
    }

    private fun finishOnboarding() {
        leftWithDone = true
        if (isRerun) {
            finishRun()
            return
        }
        lifecycleScope.launch {
            // Seen through even if the screen goes part way (Back, a
            // rotation): the gate flags are written in one edit, and a finish
            // cut short left the wizard to come back over a set-up screen.
            withContext(NonCancellable) {
                seedJob?.join()
                // A no-op once planted; covers a screen recreated before the
                // seed ran.
                viewModel.seedDefaultLayout()
                viewModel.markOnboardingComplete()
            }
            finishRun()
        }
    }

    // Nebula: whether the Blurred finish has anything to blur with here, in
    // battery saver too, which only turns blur off for now.
    private val blurs by lazy { BlurSupport.of(this).canBlur }

    private fun night(): Boolean = ThemeEngine.isNight(this, prefs)

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    companion object {
        const val EXTRA_RERUN = "rerun"

        private const val KEY_STEP = "step"
        private const val KEY_ASKING = "asking_home_role"
        private const val KEY_CHANGED = "rerun_changed"

        private const val STEP_WELCOME = 0
        private const val STEP_PRESET = 1
        private const val STEP_COLOR = 2
        private const val STEP_SHAPE = 3
        private const val STEP_FINISH = 4
        private const val STEP_DENSITY = 5
        private const val STEP_NAMES = 6
        private const val STEP_DONE = 7
        private const val CHOICE_STEPS = 6

        // The steps that look closely at the icons in the dock.
        // Nebula: the names step too, over the page's last rows: with the
        // whole screen in view a lettering was too small to tell.
        private val CLOSE_STEPS = setOf(STEP_PRESET, STEP_COLOR, STEP_SHAPE, STEP_FINISH, STEP_NAMES)

        private const val CAMERA_MS = 450L
        private const val PENDING_MS = 2000L
        private const val FADE_MS = 200L
        private const val FIT_MARGIN = 0.94f

        private const val PANE_RADIUS_DP = 28
        private const val FRAME_RADIUS_DP = 40
        private const val FRAME_STROKE_DP = 3
        private const val FRAME_COLOR = 0x40FFFFFF

        private const val SEGMENT_DP = 22
        private const val SEGMENT_HEIGHT_DP = 4
        private const val SEGMENT_GAP_DP = 4

        private const val SMALL_SP = 12f
        private const val SMALL_TEXT_SP = 14f
        private const val NAME_SP = 14f
        private const val QUIET_SP = 13f
        private const val TOUCH_DP = 48

        private const val COLOR_COLUMNS = 6
        private const val OPAQUE_ALPHA = 255

        private const val SHAPE_COLUMNS = 5
        private const val SHAPE_TILE_DP = 54
        private const val SHAPE_DP = 30
        private const val SHAPE_IDLE = 0x9EFFFFFF.toInt()
        private const val ACCENT_LIFT = 0.25f

        private const val FINISH_COLUMNS = 2
        private const val FINISH_TILE_DP = 90

        private const val DENSITY_TILE_DP = 132
        private const val GRID_W_DP = 54
        private const val GRID_H_DP = 66
        private const val MINI_GRID = 0x99FFFFFF.toInt()

        private const val NAMES_TILE_DP = 104
        private const val SAMPLE_SP = 28f
        private const val HIDDEN_ALPHA = 0.45f
    }
}
