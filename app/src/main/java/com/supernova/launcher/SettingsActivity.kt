package com.supernova.launcher

import androidx.core.content.edit
import com.supernova.launcher.ui.theme.AccentTheme
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.drawable.toDrawable
import androidx.core.graphics.toColorInt
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnNextLayout
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.data.CornerCut
import com.supernova.launcher.data.CustomIcons
import com.supernova.launcher.data.CustomShapeSpec
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.data.IconShape
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.LockMethod
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.TabFolders
import com.supernova.launcher.databinding.ActivitySettingsBinding
import com.supernova.launcher.databinding.DialogCustomShapeBinding
import com.supernova.launcher.databinding.DialogDesktopGridBinding
import com.supernova.launcher.databinding.DialogFolderIconBinding
import com.supernova.launcher.databinding.ItemIconPackChoiceBinding
import com.supernova.launcher.databinding.ItemIconShapeBinding
import com.supernova.launcher.databinding.SheetIconPackBinding
import com.supernova.launcher.databinding.SheetIconShapeBinding
import com.supernova.launcher.gesture.GestureAction
import com.supernova.launcher.gesture.GestureBinding
import com.supernova.launcher.gesture.GestureDefaults
import com.supernova.launcher.gesture.HomeButtonAction
import com.supernova.launcher.notification.SupernovaNotificationListener
import com.supernova.launcher.ui.Animations
import com.supernova.launcher.ui.ChoiceMenu
import com.supernova.launcher.ui.FolderIconDrawable
import com.supernova.launcher.ui.FolderPreviewStyle
import com.supernova.launcher.ui.LabelStyler
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.SpokenRole
import com.supernova.launcher.ui.StepperSpeech
import com.supernova.launcher.ui.Steppers
import com.supernova.launcher.ui.WindowBlur
import com.supernova.launcher.ui.destructive
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.followLauncherAnimations
import com.supernova.launcher.ui.openForExport
import com.supernova.launcher.ui.reason
import com.supernova.launcher.ui.setTabIcon
import com.supernova.launcher.ui.settings.ChangedPage
import com.supernova.launcher.ui.settings.ColorPick
import com.supernova.launcher.ui.settings.ColorSheet
import com.supernova.launcher.ui.settings.EnumLabels
import com.supernova.launcher.ui.settings.GestureTitles
import com.supernova.launcher.ui.settings.LauncherStyleMenu
import com.supernova.launcher.ui.settings.NotedOption
import com.supernova.launcher.ui.settings.PageTrail
import com.supernova.launcher.ui.settings.PaletteRow
import com.supernova.launcher.ui.settings.PreviewController
import com.supernova.launcher.ui.settings.PreviewKind
import com.supernova.launcher.ui.settings.RowSpot
import com.supernova.launcher.ui.settings.SearchGroups
import com.supernova.launcher.ui.settings.SearchMatch
import com.supernova.launcher.ui.settings.SearchOpens
import com.supernova.launcher.ui.settings.SettingItem
import com.supernova.launcher.ui.settings.SettingsAdapter
import com.supernova.launcher.ui.settings.SettingsCatalogue
import com.supernova.launcher.ui.settings.SettingsFrame
import com.supernova.launcher.ui.settings.SettingsSearchIndex
import com.supernova.launcher.ui.settings.SettingsSection
import com.supernova.launcher.ui.settings.SettingsTabSwipe
import com.supernova.launcher.ui.settings.StylePickerSheet
import com.supernova.launcher.ui.settings.SurfaceOpacity
import com.supernova.launcher.ui.settings.UpdateCheck
import com.supernova.launcher.ui.settings.noticeRow
import com.supernova.launcher.ui.textSizeOf
import com.supernova.launcher.ui.theme.PaletteSourceMode
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.ThemeEngine
import com.supernova.launcher.widget.SupernovaWidgetHost
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SettingsActivity : AppCompatActivity() {

    private enum class Tab { SETTINGS, STYLE }

    private lateinit var binding: ActivitySettingsBinding
    private val viewModel: LauncherViewModel by viewModels { LauncherViewModel.Factory(appGraph) }
    // Folder icons for a tab's Select apps.
    private val itemIcons by lazy { com.supernova.launcher.ui.ItemIcons(this, viewModel) }

    // The Drawer groups page, in place of the list while it is open; made
    // on its first showing.
    private var groupsPane: com.supernova.launcher.ui.settings.groups.DrawerGroupsPane? = null

    // The group whose page was open before a recreate, to open again.
    private var restoredGroup: String? = null

    // A drawer folder's icon, from its page under Drawer groups: the gallery
    // and file pickers its Edit sheet asks for. Registered up front; the
    // sheet's callback is parked here until one answers.
    private var photoPickCallback: ((android.net.Uri?) -> Unit)? = null
    private val pickPhotoLauncher =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia(), ::photoPicked)
    private val pickPhotoFileLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument(), ::photoPicked)

    // Nebula: what the pick waiting on another app is for, kept over a
    // recreate (PendingPick), which drops the callbacks parked here.
    private var pendingPick: com.supernova.launcher.ui.settings.PendingPick? = null
    private lateinit var adapter: SettingsAdapter

    // The settings row last tapped, and so what a choice menu opens under.
    // The card list the catalogue was last built from; a change rebuilds the
    // Cards section (its rows are the cards).
    // Nebula: in the feed's order, so a card moved there moves its row here.
    private var renderedWidgets: List<com.supernova.launcher.ui.settings.YourWidgets.Placed> = emptyList()
    private var renderedFeedCards: List<com.supernova.launcher.feed.FeedOrder.Entry>? = null

    // Held as a field rather than threaded through SettingsCatalogue.Actions:
    // every action there is a plain () -> Unit, and the adapter reports the
    // row immediately before running one, so this is always the row whose
    // action is executing.
    private var menuAnchor: View? = null

    // Where in that row the finger went down, in window coordinates. A row
    // runs the full width of the screen with its current value at the far
    // end, so the menu opens from the touch rather than from the row's edge:
    // press the value and the menu appears beside the value.
    private var menuTouchX = 0f

    // Nebula: a row's or a page's reset to defaults (E2).
    private lateinit var resets: com.supernova.launcher.ui.settings.SettingsResets

    // Nebula (F2): the page for one folder or one widget, while one is open;
    // its section joins the catalogue's for as long as it is.
    private var itemPage: com.supernova.launcher.ui.settings.ItemPage? = null
    private lateinit var catalogueActions: SettingsCatalogue.Actions

    // Nebula: the preview scrolling away with the rows (U3).
    private lateinit var whatsNewCard: com.supernova.launcher.ui.settings.WhatsNewCard
    private lateinit var previewFold: com.supernova.launcher.ui.settings.PreviewFold

    // Nebula: what opens a folded preview: a bar in the hand, and a change on
    // a folder's page.
    private lateinit var heldRow: com.supernova.launcher.ui.settings.HeldRow
    private val folderRows = com.supernova.launcher.ui.settings.preview.PreviewFolderRows()
    private lateinit var sections: List<SettingsSection>
    private lateinit var styleSection: SettingsSection
    // The cards under the root list's and the Styles tab's rows.
    private lateinit var groupCards: com.supernova.launcher.ui.settings.SettingsGroupDecoration
    private lateinit var stickyLabels: com.supernova.launcher.ui.settings.StickyGroupLabels

    private var currentTab = Tab.SETTINGS
    private lateinit var tabSwipe: SettingsTabSwipe
    private lateinit var frame: SettingsFrame

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) tabSwipe.finishSettle()
        return super.dispatchTouchEvent(ev)
    }

    // Nebula: the pages Back returns through.
    private val trail = com.supernova.launcher.ui.settings.PageTrail()

    // Nebula: the first page, unless opened again within minutes (B12).
    private val returning = com.supernova.launcher.ui.settings.SettingsReturn(this, UI_STATE_PREFS)

    // Nebula: the page of pictures over this one, there again after a turn.
    private val pictures by lazy { com.supernova.launcher.ui.settings.PictureReturn(this, viewModel) }

    // The page showing, as the trail keeps it.
    private val here: Int
        get() = when (currentTab) {
            Tab.STYLE -> R.string.style_tab
            Tab.SETTINGS -> currentSection?.title ?: com.supernova.launcher.ui.settings.PageTrail.ROOT
        }

    // null = the section list; non-null = inside that section.
    private var currentSection: SettingsSection? = null
    private lateinit var previews: PreviewController
    // The one view living in previewPane; created on first use.
    private var paneView: com.supernova.launcher.ui.settings.preview.SettingsPreviewView? = null
    // The drawer's Background blur on the preview: the window blurs the
    // wallpaper under it, which only the pane's hole lets through.
    private val windowBlur by lazy { WindowBlur(window) }
    private val previewBlur by lazy { windowBlur.source() }
    private var previewNeedsBlur = false
    private var windowEntered = false

    // A picker sheet over the blurred preview leaves the blur be (DialogDims).
    private val dialogDims by lazy { com.supernova.launcher.ui.DialogDims(window) { windowBlur.isBlurring } }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) dialogDims.onFocusLost()
    }

    // Nebula: the wallpaper's picture for blur, taken here only when asked
    // (Permissions, a blur slider's note, the Style sheet): this window
    // shows the wallpaper, so hidden it leaves only that on screen.
    private val backdropCapture = com.supernova.launcher.ui.backdrop.BackdropCapture(this, { true }, auto = false)
        .also { it.onTaken = { render() } }
    // The accent colour this activity was themed with (ThemeEngine.
    // applySettingsAccent); a different one recreates it, but not while a
    // style or colour sheet is open, which the recreate would close mid-pick.
    private var appliedAccent: Int = 0
    // Likewise the Settings style's Text (#281), null when unset.
    private var appliedText: Int? = null
    private var colorSheetOpen = false
    // Nebula: likewise while a reset and its Undo bar are under way
    // (SettingsResets), which the recreate would cut short; counted, as a
    // second reset can start while the first one's bar shows.
    private var resetsHeld = 0
    private val resetting get() = resetsHeld > 0

    // Header search over the whole catalogue; the index resolves lazily on
    // first activation so plain settings visits never build it.
    private var searchActive = false
    private val searchIndex by lazy { SettingsSearchIndex.build(this, viewModel) }

    private val requestHomeRoleLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        render()
    }

    private val backup: com.supernova.launcher.ui.BackupTransfer =
        com.supernova.launcher.ui.BackupTransfer(this, { viewModel }, onImported = { autoBackups.close() })
    private val autoBackups: com.supernova.launcher.ui.settings.AutoBackupsSheet by lazy {
        com.supernova.launcher.ui.settings
            .AutoBackupsSheet(this, viewModel, { searchIndex }, backup::pickAutomaticBackup)
    }
    private val backupFolder =
        com.supernova.launcher.ui.BackupFolderPicker(this, { viewModel }, onChanged = { render() })
    private val wallpapers = com.supernova.launcher.ui.WallpaperSources(this) { viewModel }
    private val themes = com.supernova.launcher.ui.ThemeTransfer(
        this, { viewModel }, backup, { looks }, onSaved = { adapter.updatePrefs(viewModel.state.value.prefs) }
    )

    // Nebula: a preset, theme or Reset all colors, with Undo after.
    private val looks by lazy {
        com.supernova.launcher.ui.settings.LookUndo(
            this, viewModel, resets.hold, { binding.root }, anchor = { frame.undoAnchor }
        )
    }
    private val ownFont =
        com.supernova.launcher.ui.settings.OwnFontPicker(this, { viewModel }, onChanged = { render() })

    // The Permissions page: a grant or refusal shows on the row at once. A
    // refusal that comes back at once came without a dialog: the system
    // won't ask again, and only App info can grant it now. One the user
    // gave in the dialog is left at that.
    private var labsRequestedAt = 0L
    private val labsPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            val noDialog = android.os.SystemClock.elapsedRealtime() - labsRequestedAt < NO_DIALOG_MS
            if (noDialog && results.isNotEmpty() && results.values.none { it }) openOwnAppInfo()
            render()
        }

    private fun manageLabsPermission(permission: com.supernova.launcher.ui.settings.LabsPermission) {
        val granted = permission.granted(this)
        when (permission) {
            com.supernova.launcher.ui.settings.LabsPermission.NOTIFICATIONS ->
                com.supernova.launcher.ui.PermissionPrompts.openNotificationAccessWithHelp(this)
            // Nebula: on or off, the system's list of the apps that have it.
            com.supernova.launcher.ui.settings.LabsPermission.USAGE_ACCESS -> runLogged("open usage access settings") {
                startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }
            // On: straight to the system screen to turn it off. Off: the
            // disclosure first.
            com.supernova.launcher.ui.settings.LabsPermission.ACCESSIBILITY -> if (granted) {
                com.supernova.launcher.ui.PermissionPrompts.openAccessibilitySettings(this)
            } else {
                com.supernova.launcher.ui.PermissionPrompts.explainAccessibility(this)
            }
            com.supernova.launcher.ui.settings.LabsPermission.DEVICE_ADMIN -> if (granted) {
                // The app can give up its own admin; asking first, since
                // the lock method that needs it stops working.
                MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.device_admin_off_title)
                    .setMessage(R.string.device_admin_off_message)
                    .setPositiveButton(R.string.turn_off) { _, _ ->
                        getSystemService(android.app.admin.DevicePolicyManager::class.java)
                            ?.removeActiveAdmin(SupernovaDeviceAdmin.component(this))
                        // The admin goes a moment after the call returns.
                        binding.root.postDelayed({ render() }, 500)
                    }
                    .setNegativeButton(R.string.cancel, null)
                    .show()
            } else {
                runLogged("ask for device admin") {
                    startActivity(
                        Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                            .putExtra(android.app.admin.DevicePolicyManager.EXTRA_DEVICE_ADMIN, SupernovaDeviceAdmin.component(this))
                            .putExtra(android.app.admin.DevicePolicyManager.EXTRA_ADD_EXPLANATION, getString(R.string.lock_admin_explanation))
                    )
                }
            }
            // A runtime permission can only be taken back in App info.
            else -> if (granted) {
                openOwnAppInfo()
            } else {
                // Nebula: a phone can take longer than NO_DIALOG_MS to refuse
                // without a dialog, and the tap did nothing: once refused for
                // good, App info opens without asking (askRuntime).
                com.supernova.launcher.ui.PermissionPrompts.askRuntime(this, permission.runtime.first()) {
                    labsRequestedAt = android.os.SystemClock.elapsedRealtime()
                    labsPermissionLauncher.launch(permission.runtime)
                }
            }
        }
    }

    private fun openOwnAppInfo() {
        runLogged("open app details") {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(android.net.Uri.fromParts("package", packageName, null))
            )
        }
    }

    // Labs' Export icons: the zip goes wherever the picker says.
    private val exportIconsLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri == null) return@registerForActivityResult
        lifecycleScope.launch {
            runLogged("export icons") {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    contentResolver.openForExport(uri).use {
                        com.supernova.launcher.data.IconExporter.export(this@SettingsActivity, it)
                    }
                }
            }.onSuccess { count ->
                Toast.makeText(
                    this@SettingsActivity,
                    resources.getQuantityString(R.plurals.labs_icons_exported, count, count),
                    Toast.LENGTH_SHORT
                ).show()
            }.onFailure {
                Toast.makeText(
                    this@SettingsActivity,
                    getString(R.string.labs_export_icons_failed, it.reason(this@SettingsActivity)),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // Contacts search is useless without the permission: a denied request
    // flips the pref back off so the toggle reflects reality.
    // What saves the pick waiting on an app's shortcut screen (the action
    // picker's Shortcuts tab): a gesture's, or the Home button's.
    private var pendingShortcutPick: ((GestureBinding) -> Unit)? = null

    private val createGestureShortcut =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val save = pendingShortcutPick ?: restoredShortcutSave() ?: return@registerForActivityResult
            pendingShortcutPick = null
            pendingPick = null
            if (result.resultCode != RESULT_OK) return@registerForActivityResult
            val created = result.data?.let { com.supernova.launcher.ui.CreatedShortcuts.read(this, it) }
            val binding = when (created) {
                is com.supernova.launcher.ui.CreatedShortcut.Pinned ->
                    GestureBinding(GestureAction.LAUNCH_SHORTCUT, payload = created.target, label = created.label)
                is com.supernova.launcher.ui.CreatedShortcut.Legacy ->
                    GestureBinding(GestureAction.LAUNCH_INTENT, payload = created.intentUri, label = created.label)
                null -> {
                    Toast.makeText(this, R.string.shortcut_unusable, Toast.LENGTH_SHORT).show()
                    return@registerForActivityResult
                }
            }
            save(binding)
        }

    // The test badge's notification, on Android 13+ where posting one is a
    // runtime permission.
    private val requestPostNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                postTestBadge()
            } else {
                Toast.makeText(this, R.string.badge_test_blocked, Toast.LENGTH_LONG).show()
            }
        }

    private val requestContactsPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                viewModel.set(Pref.searchContacts, false)
                Toast.makeText(this, R.string.contacts_permission_needed, Toast.LENGTH_LONG).show()
            }
        }

    // The feed's calendar/contacts card toggles follow the same contract:
    // denial flips the pref back off so the toggle reflects reality.
    private val requestFeedCalendarPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                viewModel.set(Pref.feedShowCalendar, false)
                Toast.makeText(this, R.string.calendar_permission_needed, Toast.LENGTH_LONG).show()
            }
        }

    private val requestFeedContactsPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                viewModel.set(Pref.feedShowContacts, false)
                Toast.makeText(this, R.string.contacts_permission_feed_needed, Toast.LENGTH_LONG).show()
            }
        }

    // Back with the keyboard up only takes the keyboard down; the next Back
    // leaves the page. The callback can sit above the keyboard's own: it is
    // re-registered whenever search turns it on, after the keyboard opened.
    private val backCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            if (hideKeyboardIfShown()) return
            navigateBack()
        }
    }

    private fun hideKeyboardIfShown(): Boolean {
        val shown = ViewCompat.getRootWindowInsets(binding.root)?.isVisible(WindowInsetsCompat.Type.ime()) == true
        if (shown) hideSearchKeyboard()
        return shown
    }

    // Takes the keyboard down from whichever search field has it; the query
    // and its results stay.
    private fun hideSearchKeyboard() {
        val imm = getSystemService(InputMethodManager::class.java)
        listOf(binding.rootSearchInput, binding.settingsSearchInput).forEach { field ->
            if (field.hasFocus()) field.clearFocus()
        }
        imm?.hideSoftInputFromWindow(binding.root.windowToken, 0)
    }

    private fun navigateBack() {
        val from = shownPage
        leaveFor()
        // Nebula: as the page was left; where unknown, on the row that led away.
        if (searchActive) places.back(resultsPlace()) else if (shownPage != from) places.back(shownPage.toString())
    }

    // Nebula: where each page was scrolled to, for Back.
    private val places by lazy {
        com.supernova.launcher.ui.settings.PagePlaces(binding.settingsRecycler, binding.settingsAppBar)
    }
    // Whether the list shows search results, not the page they cover.
    private var listsResults = false

    private fun leaveFor() {
        when {
            searchActive -> {
                val changed = ChangedPage.asPage(true, binding.rootSearchInput.text, currentSection != null)
                setSearchActive(false)
                // Nebula: from Changed settings to what led to it (showChanged).
                if (changed && currentTab == Tab.SETTINGS) trail.back()?.let(::returnTo)
            }
            // From a group's own page back to the groups.
            onGroupsPage() && groupsPane?.handleBack() == true -> Unit
            else -> trail.back()?.let(::returnTo) ?: finish()
        }
    }

    // Back onto the row that opened the page, not the top. Nebula: and onto
    // the search results, or the Changed list, that led away from it.
    private fun returnTo(step: PageTrail.Step) {
        val left = here
        if (step.page == PageTrail.ROOT) {
            // Whatever is behind it, such as a search's results.
            themeFromRow = false
            showPage(step.page, RowSpot(0), flash = false)
            scrollRootTo(left)
        } else {
            showPage(step.page, RowSpot(left), flash = false)
        }
        step.search?.let(::resumeSearch)
    }

    // Half the width landscape has beyond the capped content column, or 0
    // in portrait / when the window is already narrower than the cap.
    private fun contentGutter(bars: androidx.core.graphics.Insets): Int {
        val available = resources.displayMetrics.widthPixels - bars.left - bars.right
        return com.supernova.launcher.ui.WideScreen.gutterPx(this, available)
    }

    // Nebula: the settings this page was made with, read before anything is
    // drawn. The view model starts on defaults until the stored ones arrive.
    private lateinit var openedPrefs: LauncherPrefs

    private val pagePrefs: LauncherPrefs
        get() = viewModel.state.value.let { if (it.loaded) it.prefs else openedPrefs }

    override fun attachBaseContext(newBase: android.content.Context) {
        openedPrefs = kotlinx.coroutines.runBlocking { newBase.appGraph.preferences.flow.first() }
        super.attachBaseContext(newBase)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Nebula: it has a light look of its own; the phone's dark mode is
        // not to darken that.
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            window.decorView.isForceDarkAllowed = false
        }
        com.supernova.launcher.ui.DialogDims.drawDims(theme)
        appliedAccent = AccentTheme.applySettingsAccent(this, openedPrefs)
        appliedText = com.supernova.launcher.ui.theme.CustomAccent.settingsText(this, openedPrefs)
        appliedColors = colorsKey(openedPrefs)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // Nebula (C1): a long page title wraps rather than being cut.
        com.supernova.launcher.ui.settings.TitleFit.watch(binding.settingsTitle)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // Reaches into the cutout in landscape; the inset listener below
        // unions displayCutout() so content still clears the notch.
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams
                .LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        // The Home screen page shows its preview icons on the real wallpaper:
        // its PreviewPane clears to whatever is under the
        // window, so the window has to be see-through and show the wallpaper
        // under itself. That holds for the whole visit rather than switching
        // on with the page, so the wallpaper is already up when the page
        // opens instead of being asked back as it draws. Everywhere else the
        // screen's own background covers it.
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        window.setFormat(android.graphics.PixelFormat.TRANSLUCENT)
        // Keep the page colour behind the navigation buttons.
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        // Nebula: the tab bar at the foot takes the navigation bar.
        frame = SettingsFrame(window, binding, ::contentGutter)
        whatsNewCard = com.supernova.launcher.ui.settings
            .WhatsNewCard(this, viewModel, lifecycleScope, ::showWhatsNew, ::whatsNewChanged)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets -> insets.also(frame::fit) }
        // A finger drag on the list takes the keyboard down. Nebula: not on a
        // search's results while it is set to stay (ResultsKeyboard); they
        // end above it (SettingsFrame.fit).
        binding.settingsRecycler.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(rv: RecyclerView, newState: Int) {
                if (newState != RecyclerView.SCROLL_STATE_DRAGGING) return
                val stays = searchActive && com.supernova.launcher.ui.settings.ResultsKeyboard.stays(rv.context)
                if (!stays) hideKeyboardIfShown()
            }
        })
        previews = PreviewController(viewModel)
        previews.onShown = ::showPreviewBlur
        previewFold = com.supernova.launcher.ui.settings.PreviewFold(
            binding.previewPane, binding.previewFold, held = { previews.isTracking }
        ) { Animations.duration(viewModel.state.value.prefs, it) }
        binding.settingsRecycler.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) = previewFold.onScrolled(
                dy, room = rv.computeVerticalScrollRange() - rv.computeVerticalScrollExtent()
            )

            override fun onScrollStateChanged(rv: RecyclerView, newState: Int) = previewFold.onMoved(
                resting = newState == RecyclerView.SCROLL_STATE_IDLE, atTop = !rv.canScrollVertically(-1)
            )
        })
        adapter = SettingsAdapter(previews)
        adapter.onRowTapped = { menuAnchor = it }
        adapter.onShowRow = ::showRow
        adapter.onShowNeeded = ::showNeeded
        resets = com.supernova.launcher.ui.settings.SettingsResets(
            this, viewModel,
            menu = { view, labels, onPick ->
                menuAnchor = view
                // A button outside the list (More) opens the menu at itself.
                if (view.parent !== binding.settingsRecycler) {
                    val location = IntArray(2)
                    view.getLocationInWindow(location)
                    menuTouchX = location[0] + view.width / 2f
                }
                showChoice(null, labels, -1, onPick = onPick)
            },
            host = { binding.root },
            hold = { held ->
                resetsHeld = (resetsHeld + if (held) 1 else -1).coerceAtLeast(0)
                if (!resetting) {
                    ThemeEngine.applyMode(this, viewModel.state.value.prefs)
                    recreateForAccent(viewModel.state.value.prefs)
                }
            },
            anchor = { frame.undoAnchor }
        )
        adapter.checksNests =
            (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0

        val actions = SettingsCatalogue.Actions(
            undoBar = { text, undo -> resets.offerUndoOf(text, undo) },
            pickColor = { pick, onPick ->
                val prefs = viewModel.state.value.prefs
                val palette = com.supernova.launcher.ui.theme.PaletteFactory.resolve(
                    this, prefs.paletteSource, prefs.paletteSeed
                )
                // Nebula: under the preview of the page its row is on. The Theme
                // tab is a page without being the current section, and its
                // colours (a kind's border) got a bare sample instead.
                val page = if (currentTab == Tab.STYLE) styleSection else currentSection
                // One folder's or widget's page shows that one, as its own
                // preview does.
                val item = itemPage?.takeIf { page?.title == it.section.title }?.let {
                    com.supernova.launcher.ui.settings.PagePreview.Item(it::shown, it.widget, it::folder)
                }
                val preview = visiblePreview(page)?.let {
                    com.supernova.launcher.ui.settings.PagePreview(it.kind, viewModel, item)
                }
                ColorSheet(this, palette, pick, prefs, preview).show(onPick)
            },
            pickSolidColor = ::showSolidColor,
            pickChoice = {
                if (it.preview != null) {
                    com.supernova.launcher.ui.settings.MotionChoiceSheet.show(this, viewModel, it)
                } else if (it.compass) {
                    com.supernova.launcher.ui.settings.CompassSheet.show(this, viewModel, it)
                } else if (it.picture != null) {
                    pictures.show(it)
                } else {
                    val extras = MenuExtras(swatches = it.swatches)
                    showChoice(getString(it.title), it.labels, it.selected, extras, it.onPick)
                }
            },
            pickIconPack = ::showIconPackPicker,
            pickIconShape = ::showIconShapePicker,
            resetCustomIcons = ::confirmResetCustomIcons,
            resetHiddenLabels = ::confirmResetHiddenLabels,
            exportIcons = { exportIconsLauncher.launch(com.supernova.launcher.ui.ExportNames.ICONS) },
            managePermission = ::manageLabsPermission,
            clearIconCache = {
                viewModel.clearIconCache()
                Toast.makeText(this, R.string.redraw_icons_done, Toast.LENGTH_SHORT).show()
            },
            pickDesktopGrid = ::showDesktopGridDialog,
            pickWallpaper = wallpapers::show,
            editSearchChips = ::showSearchChipsEditor,
            pickDrawerGrid = ::showDrawerGridDialog,
            editFolderIcon = ::showFolderIconEditor,
            editBadgedApps = { afterAppsLoad(::showBadgedAppsPicker) },
            postTestBadge = ::postTestBadge,
            editThemeSchedule = ::showThemeScheduleEditor,
            showLicense = {
                MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.about_license)
                    .setMessage(getString(R.string.about_license_text) + "\n\n" + getString(R.string.about_license_lists))
                    .setPositiveButton(R.string.ok, null)
                    .show()
            },
            showWhatsNew = ::showWhatsNew,
            showChanged = ::showChanged,
            showPlacedIcons = {
                afterAppsLoad {
                    com.supernova.launcher.ui.settings
                        .PlacedIconsSheet(this, viewModel, binding.root) { frame.undoAnchor }.show()
                }
            },
            // Nebula: the switch shows what is stored, on only once the
            // sheet's Apply has turned it on.
            showSmartGroups = {
                afterAppsLoad {
                    val stored = { adapter.updatePrefs(viewModel.state.value.prefs) }
                    stored()
                    com.supernova.launcher.ui.settings.groups.SmartGroupsSheet.show(this, viewModel, stored)
                }
            },
            openPaletteDialog = ::showPaletteSourcePicker,
            editSearchUrl = ::promptSearchUrl,
            openStylePicker = { surfaceId ->
                colorSheetOpen = true
                StylePickerSheet.show(this, viewModel, surfaceId, {
                    colorSheetOpen = false
                    recreateForAccent(viewModel.state.value.prefs)
                })
            },
            openGeneralPicker = { group ->
                colorSheetOpen = true
                StylePickerSheet.show(
                    this, viewModel, group.sample, { colorSheetOpen = false }, StylePickerSheet.General(group)
                )
            },
            showAutoBackups = ::showAutoBackups,
            pickBackupFolder = backupFolder::open,
            editGesture = { gesture ->
                showActionPicker(
                    getString(GestureTitles.of(gesture)), GestureDefaults.pickerActions,
                    com.supernova.launcher.ui.settings.PendingPick.OnGesture(gesture)
                ) {
                    viewModel.setGestureBinding(gesture, it)
                }
            },
            editHomeButton = {
                val title = getString(R.string.home_press_action)
                showActionPicker(
                    title, HomeButtonAction.choices, com.supernova.launcher.ui.settings.PendingPick.HomeButton,
                    viewModel::setHomeButton
                )
            },
            pickAction = { title, choices, save -> showActionPicker(getString(title), choices, save = save) },
            pickLockMethod = ::showLockMethodPicker,
            pickRootLock = ::pickRootLock,
            editHiddenApps = { afterAppsLoad(::showHiddenAppsPicker) },
            changeFontFile = { remove, then -> if (remove) ownFont.remove() else ownFont.pick(then) },
            editDrawerDock = { com.supernova.launcher.ui.settings.groups.DockEntriesSheet.show(this, viewModel) },
            editLockedApps = { com.supernova.launcher.ui.LockedAppsPicker.openLocked(this, viewModel) },
            exportBackup = backup::pickExportFile,
            importBackup = backup::pickImportFile,
            shareBackup = ::shareBackup,
            resetToDefaults = ::confirmResetToDefaults,
            resetColors = ::confirmResetColors,
            openPresets = ::showPresets,
            openThemes = ::showThemes,
            restartScreen = ::confirmRestartScreen,
            editFavorites = { com.supernova.launcher.modes.FavoritesSheet(this, viewModel).show() },
            quickStart = {
                // Re-run mode: the wizard skips its gate writes and just
                // finishes back here.
                startActivity(
                    Intent(this, com.supernova.launcher.onboarding.OnboardingActivity::class.java)
                        .putExtra(com.supernova.launcher.onboarding.OnboardingActivity.EXTRA_RERUN, true)
                )
            },
            restartLauncher = ::confirmRestart,
            pickLanguage = ::chooseLanguage,
            openDefaultLauncher = ::openDefaultLauncher,
            resetPermissionAsks = {
                com.supernova.launcher.ui.PermissionPrompts.forgetAsked(this)
                Toast.makeText(this, R.string.permission_asks_reset_done, Toast.LENGTH_SHORT).show()
            },
            showCrashLog = ::showCrashLog,
            onBadgesEnabled = {
                com.supernova.launcher.ui.PermissionPrompts
                    .explainNotificationAccess(this, R.string.notification_access_badges)
            },
            onPopupNotificationsEnabled = {
                com.supernova.launcher.ui.PermissionPrompts
                    .explainNotificationAccess(this, R.string.notification_access_popup)
            },
            explainAccessibility = { com.supernova.launcher.ui.PermissionPrompts.explainAccessibility(this) },
            requestDeviceAdmin = ::launchDeviceAdminRequest,
            onSearchContactsEnabled = {
                if (checkSelfPermission(android.Manifest.permission.READ_CONTACTS) !=
                    android.content.pm.PackageManager.PERMISSION_GRANTED
                ) {
                    // Nebula: App info once Android no longer asks (askRuntime).
                    val permission = android.Manifest.permission.READ_CONTACTS
                    com.supernova.launcher.ui.PermissionPrompts.askRuntime(this, permission) {
                        requestContactsPermission.launch(permission)
                    }
                }
            },
            editPopupRows = ::showPopupRowsDialog,
            onFeedCalendarEnabled = ::requestFeedCalendarIfNeeded,
            onFeedContactsEnabled = ::requestFeedContactsIfNeeded,
            editCard = { card ->
                com.supernova.launcher.ui.CustomCardEditorSheet
                    .show(this, viewModel, card)
            },
            openNotificationAccess = {
                com.supernova.launcher.ui.PermissionPrompts.openNotificationAccessWithHelp(this)
            },
            // Add card: the add sheet. A widget is bound by the launcher, so
            // that choice goes back to the feed and picks one there.
            addCard = {
                com.supernova.launcher.ui.FeedAddSheet.show(
                    this, viewModel,
                    onWidget = {
                        // Nebula: signed, as the home screen takes this only from Nebula (OwnIntents).
                        val add = Intent(this, LauncherActivity::class.java)
                            .putExtra(LauncherActivity.EXTRA_ADD_FEED_WIDGET, true)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(com.supernova.launcher.ui.OwnIntents.sign(this, add))
                    },
                    onShortcuts = {
                        com.supernova.launcher.ui.CustomCardEditorSheet
                            .show(this, viewModel, null)
                    },
                    requestCalendar = ::requestFeedCalendarIfNeeded,
                    requestContacts = ::requestFeedContactsIfNeeded
                )
            },
            openSection = { title -> navigateTo(title, 0) },
            openRow = { page, row -> navigateTo(page, row) },
            openItem = { key -> openItemPage(key)?.let { navigateTo(it, 0, flash = false) } },
            showSurface = { page, row ->
                // Lands on the surface's Colors row without flashing it.
                navigateTo(page, row, flash = false)
            },
            captureWallpaper = { captureWallpaper() }
        )
        styleMenu = LauncherStyleMenu(this, viewModel, actions)
        catalogueActions = actions
        itemPage = itemPageFor(savedInstanceState?.getString(STATE_FOLDER))
        pendingPick = com.supernova.launcher.ui.settings.PendingPick.parse(
            savedInstanceState?.getString(STATE_PENDING_PICK)
        )
        sections = catalogue()
        styleSection = SettingsCatalogue.styleSection(context = this, viewModel = viewModel, actions = actions)
        renderedFeedCards = com.supernova.launcher.feed.FeedOrder.listed(viewModel.feedOrder(), viewModel.feedCards())
        renderedWidgets = com.supernova.launcher.ui.settings.YourWidgets.placed(viewModel.state.value.model.items)
        // A recreate (a theme or accent change) stays on the same page.
        savedInstanceState?.let { state ->
            currentTab = if (state.getString(STATE_TAB) == Tab.STYLE.name) Tab.STYLE else Tab.SETTINGS
            val sectionTitle = state.getInt(STATE_SECTION, 0)
            currentSection = sections.firstOrNull { it.title == sectionTitle && sectionTitle != 0 }
            restoredGroup = state.getString(STATE_GROUP)
            // Let the list restore its scroll position on the first render.
            shownPage = currentTab to currentSection?.title
            // That scroll is a row position, so the accordions open then are
            // opened again before the first render lays the rows out.
            state.getIntArray(STATE_OPEN_ACCORDIONS)?.let { adapter.openFolds = it }
            places.restore(state.getBundle(STATE_PLACES))
            trail.restore(state.getStringArray(STATE_TRAIL))
            themeFromRow = state.getBoolean(STATE_THEME_FROM_ROW)
            // A rotation is still the same visit, so a preview kept open stays so.
            previewFold.reset(kept = state.getBoolean(STATE_PREVIEW_KEPT))
        }
        // A fresh open brings back the sections left open last time (#254).
        if (savedInstanceState == null) {
            adapter.openFolds = com.supernova.launcher.ui.settings.OpenFolds.load(this, UI_STATE_PREFS)
            // Pins were kept per page before they held for one visit.
            getSharedPreferences(UI_STATE_PREFS, MODE_PRIVATE).let { store ->
                if (store.contains(RETIRED_PINNED_PREVIEWS)) store.edit { remove(RETIRED_PINNED_PREVIEWS) }
            }
        }

        binding.settingsRecycler.layoutManager = com.supernova.launcher.ui.settings.RoomBelow(this)
        binding.settingsRecycler.adapter = adapter
        // The stock animator a list starts with gives way to animateRows' own.
        binding.settingsRecycler.itemAnimator = null
        groupCards = com.supernova.launcher.ui.settings.SettingsGroupDecoration(this, adapter)
        binding.settingsRecycler.addItemDecoration(groupCards)
        stickyLabels = com.supernova.launcher.ui.settings.StickyGroupLabels(this, adapter)
        binding.settingsRecycler.addItemDecoration(stickyLabels)
        heldRow = com.supernova.launcher.ui.settings.HeldRow(
            binding.settingsRecycler, previewFold, adapter::spotAt, adapter::positionOf,
            { stickyLabels.strip..shownHeight }, { previews.isTracking }
        )
        previews.onHeld = heldRow::take
        tabSwipe = SettingsTabSwipe(binding, previews, groupCards, adapter) {
            if (currentTab == Tab.SETTINGS) {
                SettingsTabSwipe.Page(styleRows(), styleSection.title)
            } else {
                SettingsTabSwipe.Page(rootItems())
            }
        }
        // Watched rather than consumed: the row's own click listener still
        // runs, this only remembers where the press landed so the menu it
        // opens can appear there.
        binding.settingsRecycler.addOnItemTouchListener(
            object : androidx.recyclerview.widget.RecyclerView.SimpleOnItemTouchListener() {
                override fun onInterceptTouchEvent(
                    rv: androidx.recyclerview.widget.RecyclerView,
                    e: android.view.MotionEvent
                ): Boolean {
                    if (e.actionMasked == android.view.MotionEvent.ACTION_DOWN) {
                        // Into window coordinates, which is what the menu
                        // places itself in; the list is not always at x = 0.
                        val location = IntArray(2)
                        rv.getLocationInWindow(location)
                        menuTouchX = e.x + location[0]
                    }
                    return false
                }
            }
        )
        binding.backButton.setOnClickListener {
            // Nebula: and from a page the trail leads back from (Theme from its row).
            if (searchActive || currentSection != null || !trail.isEmpty) navigateBack() else finish()
        }
        onBackPressedDispatcher.addCallback(this, backCallback)
        binding.settingsSearchButton.setOnClickListener { setSearchActive(!searchActive) }
        binding.settingsMoreButton.setOnClickListener { button ->
            val item = itemPage?.takeIf { currentSection?.title == it.section.title }
            if (item != null) item.offerReset(button) else currentSection?.let { resets.offerPage(it, button) }
        }
        binding.settingsSearchInput.doAfterTextChanged {
            if (searchActive) render()
        }
        // The pill searches in place: a query turns the list into results and
        // emptying it brings the list back, with the keyboard left up for the
        // next try. Leaving search for good (back, a result) goes through
        // setSearchActive(false).
        binding.rootSearchInput.doAfterTextChanged { text ->
            val hasQuery = !text.isNullOrBlank()
            if (hasQuery || searchActive) {
                searchActive = hasQuery
                render()
            }
        }
        binding.rootSearchInput.setOnEditorActionListener { view, actionId, _ ->
            if (actionId != android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) return@setOnEditorActionListener false
            getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(view.windowToken, 0)
            true
        }
        // The pill around the field (its magnifier, its ends) focuses it too.
        binding.rootSearchPill.setOnClickListener {
            binding.rootSearchInput.requestFocus()
            getSystemService(InputMethodManager::class.java)?.showSoftInput(binding.rootSearchInput, 0)
        }
        // Nebula: a tab tapped or swiped to, the one showing included, is a
        // way in (tapTab); one that only follows the page (applyHeader) isn't.
        binding.settingsTabs.onPick = { tapTab(Tab.entries[it]) }

        applySettingsSurface(pagePrefs)
        render()
        // Nebula: a page kept from long ago (Android ended the app) is not
        // kept, nor the search over it.
        if (savedInstanceState != null) {
            if (returning.restoredPage()) {
                restoreSearch(savedInstanceState)
                val item = itemPage?.section?.takeIf { it.title == currentSection?.title }
                pictures.restore(savedInstanceState, (item ?: currentSection)?.items.orEmpty())
            } else {
                showFirstPage()
            }
        }

        // A recreate keeps the intent it was opened with, deep link and all,
        // but it has moved on from there: it restores its own page instead.
        if (savedInstanceState == null) handleDeepLink(intent)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    // The Cards section's rows ARE the cards: a save, delete
                    // or pin from the editor rebuilds the catalogue so the
                    // list under the sheet is current when it closes.
                    val cards = com.supernova.launcher.feed.FeedOrder
                        .listed(state.model.feedOrder, state.model.feedCards)
                    // Nebula: as are the Widgets page's first rows (YourWidgets).
                    val widgets = com.supernova.launcher.ui.settings.YourWidgets.placed(state.model.items)
                    if (cards != renderedFeedCards || widgets != renderedWidgets) {
                        renderedFeedCards = cards
                        renderedWidgets = widgets
                        val shownTitle = currentSection?.title
                        sections = catalogue()
                        if (shownTitle != null) {
                            currentSection = sections.firstOrNull { it.title == shownTitle }
                        }
                        // An open section shows its new rows. The root keeps
                        // its rows (#460): they look their section up by
                        // title when tapped, so a cold start's late cards
                        // never leave the Cards row on the stale, empty one.
                        if (!searchActive) render()
                    }
                    if (changedListIsOld()) render()
                    animateRows(state.prefs)
                    adapter.updatePrefs(state.prefs)
                    groupsPane?.refresh()
                    bindPreviewPane(currentSection)
                    applySettingsSurface(pagePrefs)
                    // Nebula: the defaults shown until the stored settings
                    // arrive say nothing about the theme.
                    if (!state.loaded) return@collect
                    // Night mode recreates activities on its own; an accent
                    // change has to ask, and only when it really changed.
                    // Nebula: neither while a reset is under way.
                    if (!resetting) ThemeEngine.applyMode(this@SettingsActivity, state.prefs)
                    recreateForAccent(state.prefs)
                }
            }
        }
    }

    private fun recreateForAccent(prefs: LauncherPrefs) {
        if (colorSheetOpen || resetting) return
        val accent = AccentTheme.settingsColor(this, prefs)
        val text = com.supernova.launcher.ui.theme.CustomAccent.settingsText(this, prefs)
        val colors = colorsKey(prefs)
        if (accent != appliedAccent || text != appliedText || colors != appliedColors) {
            // Nebula: one recreate per look. A page made again for these
            // three and still not wearing them cannot wear them here, and
            // asking again only makes it again, without end.
            val wanted = Triple(accent, text, colors)
            if (wanted == recreatedFor) return
            recreatedFor = wanted
            appliedAccent = accent
            appliedText = text
            appliedColors = colors
            recreate()
        } else {
            recreatedFor = null
        }
    }

    // Nebula: the Settings colors the page was made with (SettingsColors);
    // they are laid on in onCreate, so a change recreates it. The colours
    // themselves, as Theme's change with the launcher's look.
    private var appliedColors = ""

    private fun colorsKey(prefs: LauncherPrefs) =
        com.supernova.launcher.ui.theme.SettingsColors.scheme(this, prefs).toString()

    // The SETTINGS surface falls back to the settings page colour when
    // unstyled. The pages' cards stand out from it (SettingsColors.cardOn).
    private fun applySettingsSurface(prefs: LauncherPrefs) {
        val resolved = Styles.resolve(this, prefs).of(SurfaceId.SETTINGS)
        val surface = resolved.surface
        binding.root.setBackgroundColor(surface)
        val light = androidx.core.graphics.ColorUtils.calculateLuminance(surface or OPAQUE) > HALF
        WindowCompat.getInsetsController(window, binding.root).apply {
            isAppearanceLightStatusBars = light
            isAppearanceLightNavigationBars = light
        }
        groupCards.cardColor = com.supernova.launcher.ui.theme.SettingsColors.cardOn(
            surface, com.supernova.launcher.ui.theme.SettingsColors.scheme(this, prefs)
        )
        groupCards.tintFallbackColor = getColor(R.color.settingsTextSecondary)
        groupCards.accentColor = appliedAccent
        // The text's colour, faint: it shows on any card and block.
        groupCards.dividerColor =
            androidx.core.graphics.ColorUtils.setAlphaComponent(
                getColor(R.color.settingsText), com.supernova.launcher.ui.theme.SettingsColors.CARD_DIVIDER_ALPHA
            )
        // Labels stuck to the top sit on the page colour, opaque so the
        // cards scroll under them unseen.
        stickyLabels.pageColor = androidx.core.graphics.ColorUtils.compositeColors(
            surface,
            getColor(R.color.settingsPage) or OPAQUE
        )
        binding.settingsRecycler.invalidateItemDecorations()
        groupsPane?.cardColor = groupCards.cardColor
        frame.wear(surface, resolved.text, groupCards.cardColor)
    }

    override fun onResume() {
        super.onResume()
        viewModel.onShown(true)
        returning.shown()
        // The default-home row depends on role state that can change while
        // the activity is backgrounded.
        render()
        itemPage?.resumed()
    }

    // A retained task's dim layer can sit above Settings during the
    // return from Home. Blur only after the window is back in place.
    override fun onEnterAnimationComplete() {
        super.onEnterAnimationComplete()
        windowEntered = true
        updatePreviewBlur()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_TAB, currentTab.name)
        currentSection?.let { outState.putInt(STATE_SECTION, it.title) }
        groupsPane?.editing?.let { outState.putString(STATE_GROUP, it) }
        itemPage?.let { outState.putString(STATE_FOLDER, it.key()) }
        outState.putIntArray(STATE_OPEN_ACCORDIONS, adapter.openFolds)
        outState.putBundle(STATE_PLACES, places.save())
        outState.putStringArray(STATE_TRAIL, trail.save())
        outState.putBoolean(STATE_THEME_FROM_ROW, themeFromRow)
        if (searchActive) outState.putString(STATE_SEARCH, shownSearch().key())
        outState.putBoolean(STATE_PREVIEW_KEPT, previewFold.kept)
        pendingPick?.let { outState.putString(STATE_PENDING_PICK, it.key()) }
        pictures.save(outState)
    }

    override fun onStop() {
        windowEntered = false
        updatePreviewBlur()
        super.onStop()
        viewModel.onShown(false)
        returning.left()
        // What is open stays so the next time Settings opens.
        com.supernova.launcher.ui.settings.OpenFolds.save(this, UI_STATE_PREFS, adapter.openFolds)
    }

    // Nebula: askRuntime opens App info once Android no longer asks.
    private fun requestFeedCalendarIfNeeded() {
        val permission = android.Manifest.permission.READ_CALENDAR
        if (checkSelfPermission(permission) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            com.supernova.launcher.ui.PermissionPrompts.askRuntime(this, permission) {
                requestFeedCalendarPermission.launch(permission)
            }
        }
    }

    private fun requestFeedContactsIfNeeded() {
        val permission = android.Manifest.permission.READ_CONTACTS
        if (checkSelfPermission(permission) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            com.supernova.launcher.ui.PermissionPrompts.askRuntime(this, permission) {
                requestFeedContactsPermission.launch(permission)
            }
        }
    }

    // Pages opened from a row on another page rather than from the root,
    // and the page above each: where back goes from one opened from outside.
    private val subPageParents = mapOf(
        R.string.desktop_search_bar to R.string.settings_section_home,
        R.string.drawer_search_bar to R.string.settings_section_drawer,
        R.string.drawer_tabs_folders to R.string.settings_section_drawer,
        com.supernova.launcher.ui.settings.FolderStylePage.TITLE to R.string.settings_section_folders,
        R.string.action_index_search to R.string.settings_section_drawer,
        R.string.drawer_dock to R.string.settings_section_drawer,
        com.supernova.launcher.ui.settings.TabBarPage.TITLE to R.string.settings_section_drawer,
        // Nebula: the home screen's widgets, and one widget's own page.
        R.string.widgets_page to R.string.settings_section_home,
        com.supernova.launcher.ui.settings.WidgetStylePage.TITLE to R.string.widgets_page,
        com.supernova.launcher.ui.settings.EditModePage.TITLE to R.string.settings_section_home
    )

    // The Drawer groups page is the pane's, not the list's. A search from
    // its toolbar shows results in the list, and Back returns to the pane.
    private fun onGroupsPage(): Boolean =
        currentSection?.title == R.string.drawer_tabs_folders && !searchActive && currentTab == Tab.SETTINGS

    private fun showGroupsPane(visible: Boolean) {
        binding.settingsPages.isVisible = !visible
        if (!visible) {
            // Left for another page, it opens on the groups next time.
            val stays = currentSection?.title == R.string.drawer_tabs_folders
            groupsPane?.let { it.show(false, it.editing.takeIf { stays }) }
            return
        }
        val pane = groupsPane ?: com.supernova.launcher.ui.settings.groups.DrawerGroupsPane(
            this, binding.groupsPane, viewModel, itemIcons,
            onTitleChanged = ::applyGroupsTitle,
            editFolderIcon = { group ->
                com.supernova.launcher.ui.FolderEditSheet
                    .showDrawerFolder(this, lifecycleScope, viewModel, group, ::pickPhoto)
            },
            editTabIcon = { tab ->
                val target = com.supernova.launcher.ui.settings.PendingPick.TabIcon(tab)
                com.supernova.launcher.ui.TabIconPicker.show(
                    this, lifecycleScope, viewModel, tab
                ) { files, then -> pickPhoto(files, then, target) }
            },
            // Up to the page above, on the row, pulsed as a search landing is.
            openTabBarSetting = {
                navigateTo(com.supernova.launcher.ui.settings.TabBarPage.TITLE, R.string.drawer_tab_bar_shown)
            },
            openNeeded = ::showNeeded
        ).also {
            groupsPane = it
            it.cardColor = groupCards.cardColor
        }
        pane.show(true, restoredGroup ?: pane.editing)
        restoredGroup = null
    }

    // The catalogue's pages, and one folder's or widget's while it is open.
    private fun catalogue(): List<SettingsSection> =
        SettingsCatalogue.sections(context = this, viewModel = viewModel, actions = catalogueActions) +
            listOfNotNull(itemPage?.section)

    // A widget's page keeps its look outside the prefs: a change there
    // shows the rows and the preview again by itself.
    private fun itemPageFor(key: String?): com.supernova.launcher.ui.settings.ItemPage? =
        com.supernova.launcher.ui.settings.ItemPage.of(
            key,
            com.supernova.launcher.ui.settings.ItemPage.Host(this, viewModel, catalogueActions, resets) {
                adapter.updatePrefs(viewModel.state.value.prefs)
                bindPreviewPane(currentSection)
            }
        )

    // One folder's or widget's page made ready to show, by its title; null for none.
    private fun openItemPage(key: String?): Int? {
        val item = itemPageFor(key) ?: return null
        itemPage = item
        sections = catalogue()
        return item.section.title
    }

    private fun showTitle(@androidx.annotation.StringRes section: Int) {
        binding.settingsTitle.setText(section)
        itemPage?.takeIf { section == it.section.title }?.let { binding.settingsTitle.text = it.title() }
        sayPage(binding.settingsTitle.text)
    }

    // Nebula: a page opens in the list already on screen, which a screen
    // reader takes for nothing new. Named as a pane, the list has its new
    // page said as it comes (PaneTitles).
    private fun sayPage(title: CharSequence) = com.supernova.launcher.ui.PaneTitles.name(binding.settingsRecycler, title)

    // A group's own page goes by the group's name.
    private fun applyGroupsTitle() {
        if (!onGroupsPage()) return
        binding.settingsTitle.text = groupsPane?.title ?: getString(R.string.drawer_tabs_folders)
        sayPage(binding.settingsTitle.text)
    }

    private fun pickPhoto(
        fromFiles: Boolean,
        onPicked: (android.net.Uri?) -> Unit,
        target: com.supernova.launcher.ui.settings.PendingPick? = null
    ) {
        photoPickCallback = onPicked
        pendingPick = target
        runLogged("open photo picker") {
            if (fromFiles) {
                pickPhotoFileLauncher.launch(arrayOf("image/*"))
            } else {
                pickPhotoLauncher.launch(
                    androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
        }.onFailure { Toast.makeText(this, R.string.launch_failed, Toast.LENGTH_SHORT).show() }
    }

    // A photo picked: to the sheet that asked, or, when a recreate came
    // between and took the sheet, to the tab it was for.
    private fun photoPicked(uri: android.net.Uri?) {
        val callback = photoPickCallback
        val tab = pendingPick as? com.supernova.launcher.ui.settings.PendingPick.TabIcon
        photoPickCallback = null
        pendingPick = null
        when {
            callback != null -> callback(uri)
            tab != null && uri != null -> saveTabPhoto(tab.groupId, uri)
        }
    }

    // As TabIconPicker saves a photo: encoded off the main thread, at once.
    private fun saveTabPhoto(tab: String, uri: android.net.Uri) {
        lifecycleScope.launch {
            val encoded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.supernova.launcher.data.GalleryIconCodec.encode(applicationContext, uri)
            }
            if (encoded == null) {
                Toast.makeText(this@SettingsActivity, R.string.photo_load_failed, Toast.LENGTH_SHORT).show()
            } else {
                viewModel.setTabIcon(tab, photo = encoded)
            }
        }
    }

    // The save a shortcut pick was for, when a recreate dropped the one it
    // was made with.
    private fun restoredShortcutSave(): ((GestureBinding) -> Unit)? =
        when (val pick = pendingPick) {
            is com.supernova.launcher.ui.settings.PendingPick.OnGesture ->
                { binding -> viewModel.setGestureBinding(pick.gesture, binding) }
            com.supernova.launcher.ui.settings.PendingPick.HomeButton -> { binding -> viewModel.setHomeButton(binding) }
            else -> null
        }

    // Takes the wallpaper's picture, with over (the dialog a link is in, the
    // Style sheet) hidden as well. Without the accessibility service there
    // is no picture to take: why it is wanted first, then its screen.
    fun captureWallpaper(over: List<android.view.Window> = emptyList()) {
        if (com.supernova.launcher.SupernovaAccessibilityService.isEnabled(this)) {
            backdropCapture.now(over)
        } else {
            com.supernova.launcher.ui.PermissionPrompts.explainAccessibility(this)
        }
    }

    private fun render() {
        val section = currentSection
        backCallback.isEnabled = section != null || searchActive || !trail.isEmpty

        applyHeader(section)
        showGroupsPane(onGroupsPage())
        // Nebula: rows submitted anew come in at once; only a fold or a
        // change of the same page's rows slides (FoldAnimator).
        showPageWhole()

        // Search mode replaces whatever list was showing with flat results;
        // the rows are plain Rows, so the ordinary adapter renders them. Each
        // new query starts its results from the top; Nebula: the same one
        // rendered again (a resume, a switch flipped in them) keeps their place.
        if (searchActive) {
            if (!listsResults) places.leave(shownPage.toString())
            listsResults = true
            // Results span every section, so a section's pinned preview goes.
            bindPreviewPane(section)
            val results = searchResultItems()
            adapter.submit(results, viewModel.state.value.prefs)
            // Nebula: only a new query goes back to the top.
            val query = typedQuery
            if (query != resultsQuery) {
                binding.settingsRecycler.scrollToPosition(0)
                sayResults(query)
            }
            resultsQuery = query
            return
        }
        showPageRows(section)
        // Out of search: the page as it was under the results.
        if (listsResults) places.back(shownPage.toString())
        listsResults = false
        resultsQuery = null
    }

    // Nebula: the query the results show now, null out of search.
    private var resultsQuery: String? = null

    // Nebula: the pages of the results opened past their first rows (their
    // title; MENTIONS for the rows found by description), for the query
    // they were opened under, and how many settings that query found.
    private val openGroups = HashSet<Int>()
    private var groupsQuery: String? = null
    private var resultCount = 0

    // The pill is the search field under the large header; a section screen
    // searches from its toolbar.
    private val searchField get() = if (currentSection == null) binding.rootSearchInput else binding.settingsSearchInput
    private val typedQuery get() = searchField.text?.toString().orEmpty()

    // Nebula: the search showing, for Back from one of its results and for a
    // recreate to bring back.
    private fun shownSearch() = PageTrail.Search(typedQuery, openGroups.toSet())

    // Where its results are kept scrolled to (PagePlaces): a search can lead
    // to a page and be followed by another there, each at its own step.
    private fun resultsPlace() = "results ${trail.size}"

    // Nebula: a search again as it was left, over the page showing.
    private fun resumeSearch(search: PageTrail.Search) {
        openGroups.clear()
        openGroups += search.opened
        groupsQuery = search.query
        searchField.setText(search.query)
        searchField.setSelection(searchField.length())
        setSearchActive(true, keyboard = false)
    }

    private fun restoreSearch(state: Bundle) {
        val search = state.getString(STATE_SEARCH)?.let(PageTrail.Search::parse) ?: return
        // No new query, which would take the list to its top: it brings back
        // its own scroll.
        resultsQuery = search.query
        resumeSearch(search)
    }

    private fun showPageRows(section: SettingsSection?) {
        if (currentTab == Tab.STYLE) {
            // A section's pinned preview stays behind with it.
            bindPreviewPane(null)
            adapter.submit(styleRows(), viewModel.state.value.prefs, page = styleSection.title, tiled = true)
            return
        }

        if (section != null) showTitle(section.title)
        applyGroupsTitle()

        val items = if (section == null) {
            rootItems()
        } else {
            // The pinned pane owns the preview (F2); the list keeps the rest.
            // That holds while the preview is hidden too: the Dock page opened
            // with the dock off would otherwise show it twice once the dock
            // is turned on, in the pane and as a row (#445).
            bindPreviewPane(section)
            section.items.filterNot { it is SettingItem.Preview }
        }
        if (section == null) bindPreviewPane(null)
        groupCards.underToolbar = section != null && section.items.none { it is SettingItem.Preview }
        adapter.submit(items, viewModel.state.value.prefs, page = section?.title ?: 0, tiled = section == null)
    }

    // Nebula: blur that can't show the wallpaper says so on Theme too, where
    // the looks that blur are picked.
    private fun styleRows(): List<SettingItem> = listOf(whatsNewCard, styleWarning) + styleSection.items

    // Nebula: Launcher style and the picked style's card, on the root list.
    private lateinit var styleMenu: LauncherStyleMenu

    // The root list's rows, kept while the same sections show. The adapter
    // keys its stable ids by row object, so fresh rows on every render
    // (each resume, a screen off/on, the cards loading) faded the whole
    // list out and back in (#460). The rows read their subtitles at bind
    // time and their sections at tap time, so kept rows stay current.
    private var rootList: Pair<List<Int>, List<SettingItem>>? = null

    private fun rootItems(): List<SettingItem> {
        val shown = sections.filter {
            it.items.isNotEmpty() && it.title !in subPageParents && it.title !in LauncherStyleMenu.PAGES
        }
        val key = shown.map { it.title }
        rootList?.let { (titles, rows) -> if (titles == key) return rows }
        return buildRootItems(shown).also { rootList = key to it }
    }

    // The Theme tab's own copy of the warning, kept: the adapter tells rows
    // apart by the object (rootList).
    private val styleWarning: SettingItem by lazy { blurWarning() }

    // Nebula: blur that can't show the wallpaper says so here, once, rather
    // than in each colour picker; a tap takes the picture, or says how to
    // turn the service on first.
    private fun blurWarning(): SettingItem {
        val why = { prefs: com.supernova.launcher.data.LauncherPrefs ->
            com.supernova.launcher.ui.settings.BackdropSettings.warning(this, prefs)
        }
        return SettingItem.Row(
            R.string.backdrop_warning_title,
            subtitle = { prefs -> why(prefs)?.let(::getString) },
            onClick = { captureWallpaper() },
            look = SettingItem.RowLook(icon = R.drawable.ic_settings_warn, warn = true),
            visibleIf = { prefs -> why(prefs) != null }
        )
    }

    // The root list, grouped: Default launcher on a card of its own,
    // then the sections in three labelled cards. A section no group names
    // (a new one) joins the last card, so it is never lost from the list.
    private fun buildRootItems(shown: List<SettingsSection>): List<SettingItem> {
        val groups = listOf(
            R.string.settings_group_surfaces to listOf(
                R.string.settings_section_home, R.string.settings_section_dock, R.string.settings_section_drawer,
                R.string.settings_section_search, R.string.settings_section_folders, R.string.settings_section_feed,
                R.string.group_popup
            ),
            R.string.settings_group_customize to listOf(
                R.string.settings_section_icons, R.string.gestures, R.string.hidden_private_apps,
                R.string.group_animations
            ),
            R.string.settings_group_app to listOf(
                R.string.launcher_settings, R.string.settings_section_backup, R.string.permissions, R.string.labs,
                R.string.about
            )
        )
        val grouped = groups.flatMap { it.second }.toSet()
        val unplaced = shown.filter { it.title !in grouped }
        return buildList {
            add(whatsNewCard)
            add(com.supernova.launcher.ui.settings.LockButtons(viewModel))
            add(blurWarning())
            // Nebula: only while another launcher is the default; it is
            // always in Language and app.
            add(
                SettingItem.SectionLink(
                    R.string.default_launcher,
                    icon = R.drawable.ic_settings_default,
                    subtitle = { defaultLauncherLabel() },
                    onClick = ::openDefaultLauncher,
                    visibleIf = { isHomeRoleNeeded() }
                )
            )
            // Nebula: the home screen's style, then the card of the one picked.
            add(styleMenu.picker())
            addAll(styleMenu.card())
            groups.forEachIndexed { index, (label, titles) ->
                val members = titles.mapNotNull { title -> shown.firstOrNull { it.title == title } } +
                    if (index == groups.lastIndex) unplaced else emptyList()
                if (members.isEmpty()) return@forEachIndexed
                add(SettingItem.Header(label))
                // Nebula: the Theme tab is reachable from the list too: it was
                // looked for here, among the other sections, and taken for gone.
                if (label == R.string.settings_group_customize) {
                    add(
                        SettingItem.SectionLink(
                            R.string.style_tab,
                            icon = R.drawable.ic_tab_style,
                            subtitle = { getString(R.string.section_style_subtitle) },
                            onClick = {
                                trail.leave(here, R.string.style_tab)
                                themeFromRow = true
                                selectTab(Tab.STYLE)
                            }
                        )
                    )
                }
                members.forEach { add(styleMenu.fitted(sectionLink(it))) }
            }
            add(UpdateCheck.link(this@SettingsActivity))
        }
    }

    // Nebula: every setting off its default, listed as search results. Its
    // row is on the Backup page; this one is the settings search's.
    private fun changedLink() = SettingItem.SectionLink(
        R.string.changed_settings,
        icon = R.drawable.ic_settings_changed,
        subtitle = { getString(R.string.changed_settings_summary) },
        onClick = ::showChanged
    )

    // The list is a search with nothing typed over the main list, whatever
    // led to it, a page or a search's results: Back returns there (leaveFor).
    private fun showChanged() {
        val root = com.supernova.launcher.ui.settings.PageTrail.ROOT
        if (here != root || searchActive) navigateTo(root, RowSpot(0), flash = false)
        binding.rootSearchInput.text?.clear()
        binding.settingsSearchInput.text?.clear()
        setSearchActive(true)
    }

    private fun openDefaultLauncher() {
        if (isHomeRoleNeeded()) requestHomeRole() else openHomeSettings()
    }

    // Super Launcher's language, apart from the phone's (#462, AppLanguage):
    // the phone's, or one of those the app ships, each named in itself.
    // Nebula: Android 13 and later keep it in the phone's settings for the
    // app, which the row opens there. A phone without that screen (HyperOS)
    // gets Nebula's own list, whose pick Android keeps all the same (#725).
    private fun chooseLanguage() {
        if (AppLanguage.offered) {
            pickLanguage()
            return
        }
        runLogged("open the app's language settings") {
            startActivity(
                Intent(android.provider.Settings.ACTION_APP_LOCALE_SETTINGS)
                    .setData(android.net.Uri.fromParts("package", packageName, null))
            )
        }.onFailure { pickLanguage() }
    }

    private fun pickLanguage() {
        val languages = AppLanguage.LANGUAGES
        val current = AppLanguage.current()
        // Nebula: a language with much of the text still in English says so,
        // and so does one translated in part with AI.
        val labels = listOf(getString(R.string.app_language_system)) + languages.map {
            when (it.tag) {
                in AppLanguage.PARTIAL -> getString(R.string.app_language_partial, it.name)
                in AppLanguage.AI_ASSISTED -> getString(R.string.app_language_ai, it.name)
                else -> it.name
            }
        }
        // A language set from outside (adb) that Super Launcher doesn't ship
        // ticks nothing.
        val selected = if (current == null) 0 else AppLanguage.indexOf(current).let { if (it < 0) -1 else it + 1 }
        showChoice(R.string.app_language, labels, selected) { which ->
            AppLanguage.set(this, languages.getOrNull(which - 1)?.tag)
        }
    }

    private fun sectionLink(s: SettingsSection): SettingItem.SectionLink =
        SettingItem.SectionLink(
            s.title,
            icon = sectionIcon(s.title),
            subtitle = { sectionSubtitle(s.title) },
            onClick = {
                // The catalogue is rebuilt when the cards change; the kept
                // row opens the section as it is now.
                trail.leave(here, s.title)
                currentSection = sections.firstOrNull { it.title == s.title } ?: s
                render()
            }
        )

    // A different page starts at the top. Searching stays on the same page.
    private var shownPage: Pair<Tab, Int?>? = null

    private fun applyHeader(section: SettingsSection?) {
        // Nebula: the Changed list, and Theme opened from its row, are shown
        // as pages, title and back arrow and all (ChangedPage, Q9, B13).
        val changed = ChangedPage.asPage(searchActive, binding.rootSearchInput.text, section != null)
        val asPage = ChangedPage.pageTitle(changed, themeFromRow && currentTab == Tab.STYLE && section == null)
        val root = section == null && asPage == null
        tabSwipe.enabled = root && !searchActive
        frame.showTabs(root)
        // A restored page or a search result can change tabs without a tap.
        binding.settingsTabs.current = currentTab.ordinal
        binding.rootTitle.isVisible = root
        binding.rootTitle.setText(ChangedPage.title(currentTab == Tab.STYLE, changed))
        if (root) sayPage(binding.rootTitle.text)
        ChangedPage.toolbar(binding, asPage, searchActive, menu = ChangedPage.canReset(section, itemPage))
        binding.rootSearch.isVisible = root
        binding.settingsToolbar.isVisible = !root
        // A page opened from the main list takes the keyboard down, whether
        // or not the pill still holds focus (a tap on a row can take it
        // first). A section's own search brings it back up after this.
        if (!root && (!searchActive || asPage != null)) {
            binding.rootSearchInput.clearFocus()
            hideKeyboardIfShown()
        }
        val page = currentTab to section?.title
        if (page != shownPage) {
            if (!listsResults) shownPage?.let { places.leave(it.toString()) }
            shownPage = page
            // Nebula: a preview is kept open for this visit to the page only.
            previewFold.reset(kept = false)
            heldRow.drop()
            // Nebula: its title showing. A tab swiped to slid in under the
            // pill, so a title scrolled away moves back rather than push it
            // down at once.
            binding.settingsAppBar.setExpanded(true, tabSwipe.landing)
            binding.settingsRecycler.scrollToPosition(0)
            showPageWhole()
        }
    }

    // A new page lands in one frame with its header and preview. The rows
    // keep stable ids, so the item animator would fade the old page's rows
    // out and only then fade the new ones in, a beat behind the rest (#292).
    // It sits out that one layout, then follows the launcher's switch again
    // (#312); accordions and switches still animate.
    private fun showPageWhole() {
        val list = binding.settingsRecycler
        if (list.itemAnimator == null) return
        list.itemAnimator = null
        landingWhole = true
        list.doOnNextLayout {
            landingWhole = false
            animateRows(viewModel.state.value.prefs)
        }
    }

    // Nebula: rows submitted anew are still to be laid out.
    private var landingWhole = false

    // Nebula: the list's own animator, which opens a group in one motion.
    private fun animateRows(prefs: LauncherPrefs) {
        if (landingWhole) return
        val list = binding.settingsRecycler
        list.followLauncherAnimations(prefs) { com.supernova.launcher.ui.settings.FoldAnimator(list) }
    }

    // Leading icons for the root list.
    @androidx.annotation.DrawableRes
    private fun sectionIcon(@androidx.annotation.StringRes sectionTitle: Int): Int =
        com.supernova.launcher.ui.settings.MainPages.ALL[sectionTitle]?.icon ?: 0

    // Blur where the preview shows the drawer's surface on the wallpaper:
    // the drawer itself, and the search window that wears it.
    private fun showPreviewBlur(kind: PreviewKind, prefs: LauncherPrefs) {
        val surface = com.supernova.launcher.ui.settings.PreviewFrame.drawerSurface(kind)
        previewBlur.setStrength(
            com.supernova.launcher.ui.backdrop.BackdropStrength.of(prefs, surface),
            opaque = SurfaceOpacity.isOpaque(prefs, surface)
        )
        // Nebula: not under the floating search window (PreviewBehind).
        previewNeedsBlur = com.supernova.launcher.ui.settings.PreviewBehind.blurs(kind, prefs)
        updatePreviewBlur()
    }

    private fun updatePreviewBlur() {
        previewBlur.setProgress(if (windowEntered && previewNeedsBlur) 1f else 0f)
    }

    private fun visiblePreview(section: SettingsSection?): SettingItem.Preview? {
        val prefs = pagePrefs
        return section?.items?.firstOrNull { it is SettingItem.Preview && it.visibleIf(prefs) } as? SettingItem.Preview
    }

    // Parks the section's first visible Preview in the pinned pane. Returns
    // whether the pane took it; false hides the pane (root, search, Style).
    private fun bindPreviewPane(section: SettingsSection?): Boolean {
        // Nebula: the stored ones from the first bind on. A preview shows what
        // changed last, and took them for a change after the defaults.
        val prefs = pagePrefs
        val preview = visiblePreview(section)
        if (preview == null || searchActive || currentTab != Tab.SETTINGS) {
            folderRows.follow(null, prefs, null)
            binding.previewFrame.visibility = View.GONE
            binding.previewPane.showsWallpaper = false
            previewNeedsBlur = false
            updatePreviewBlur()
            return false
        }
        binding.previewFrame.visibility = View.VISIBLE
        // Clipped to its rounded card, the wallpaper's hole included.
        binding.previewPane.clipToOutline = true
        // Theme's samples stand in a box with a wallpaper of its own.
        binding.previewPane.showsWallpaper = preview.kind != PreviewKind.THEME && preview.kind != PreviewKind.SETTINGS
        // Nebula: says so when it stands on the sample wallpaper.
        com.supernova.launcher.ui.settings.preview.SampleLabel.bind(binding.previewFrame, preview.kind) {
            captureWallpaper()
        }
        // Same guard as the in-list holder: never rebuild mid slider drag.
        if (!previews.isTracking) {
            val view = paneView ?: com.supernova.launcher.ui.settings.preview.SettingsPreviewView(this).also {
                paneView = it
                it.pane = binding.previewPane
                // As item_setting_preview.xml has it: a corner badge
                // reaches above its icon's row (#250).
                it.clipChildren = false
                it.clipToPadding = false
                binding.previewPane.addView(
                    it,
                    android.widget.FrameLayout.LayoutParams(
                        android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                        android.widget.FrameLayout.LayoutParams.WRAP_CONTENT
                    )
                )
            }
            // One folder's or widget's page draws that one.
            val item = itemPage?.takeIf { section?.title == it.section.title }
            previews.shown = item?.let { it::shown } ?: { it }
            view.widget = item?.widget
            view.folder = item?.folder()
            view.listPage.page = section?.title ?: 0
            view.drawerPage.page = section?.title ?: 0
            previews.latestPrefs = prefs
            previews.attach(view, preview.kind)
            fitPaneTo(view, preview.kind)
            val folders = if (preview.kind == PreviewKind.FOLDER) "${section?.title}/${item?.key()}" else null
            val changed = listOf(folderRows.follow(folders, prefs, view.folder?.look), view.changedMenuRow)
            changed.firstOrNull { it != 0 }?.let { heldRow.take(RowSpot(it)) }
        }
        return true
    }

    // A preview that paints its own surface fills the card, its minimum
    // height included, except the dock's, which the card hugs; the others
    // sit inside its padding. Nebula: none is taller than its room, and the
    // minimum follows it down (a phone on its side).
    private fun fitPaneTo(view: com.supernova.launcher.ui.settings.preview.SettingsPreviewView, kind: PreviewKind) {
        val rooms = com.supernova.launcher.ui.settings.preview.PreviewRoom
        val room = rooms.rest(resources.displayMetrics)
        previewFold.fit(room, rooms.large(kind, resources.displayMetrics))
        val pad = if (view.fillsPane) 0 else resources.getDimensionPixelSize(R.dimen.space_sm)
        binding.previewPane.setPadding(binding.previewPane.paddingLeft, pad, binding.previewPane.paddingRight, pad)
        val paneMin = resources.getDimensionPixelSize(R.dimen.settings_preview_min_height).coerceAtMost(room)
        binding.previewPane.minimumHeight = if (view.fillsPane && !view.keepsPaneHeight) 0 else paneMin
        view.minimumHeight = if (view.keepsPaneHeight) paneMin else 0
    }

    // Root-row blurbs. Long on purpose so they render under the
    // title instead of as value pills.
    private fun sectionSubtitle(@androidx.annotation.StringRes sectionTitle: Int): CharSequence? =
        com.supernova.launcher.ui.settings.MainPages.ALL[sectionTitle]?.blurb?.let(::getString)

    // Nebula: what a new query found, for a screen reader: the list under
    // the field changes with every letter and nothing said so. The notice
    // that nothing matched is a row of its own, and is said as it reads.
    private fun sayResults(query: String) {
        if (query.isBlank()) return
        binding.settingsRecycler.announceForAccessibility(
            if (resultCount == 0) {
                getString(R.string.settings_search_no_matches, query.trim())
            } else {
                resources.getQuantityString(R.plurals.a11y_search_results, resultCount, resultCount)
            }
        )
    }

    private fun searchResultItems(): List<SettingItem> {
        val query = typedQuery
        // Nebula: nothing typed lists the settings changed from default.
        if (query.isBlank()) return changedItems()
        if (query != groupsQuery) openGroups.clear()
        groupsQuery = query
        // Nebula: nor are Changed settings (U18), a row of Backup's, and Check
        // for updates, on the main list, catalogue rows it finds by itself.
        val changedName = getString(R.string.changed_settings)
        val updateName = UpdateCheck.searchName(this)
        // Nebula: one typo is put right when the query finds nothing as typed.
        val beside = listOf(changedName, updateName)
        val found = searchIndex.find(query, viewModel.state.value.prefs, beside)
        val by = found.corrected ?: query
        val onMainList = listOfNotNull(
            changedLink().takeIf { SearchMatch.finds(by, changedName) },
            UpdateCheck.link(this).takeIf { SearchMatch.finds(by, updateName) }
        )
        // A query that finds nothing says so, rather than leave a blank list.
        val nothing = noticeRow(getString(R.string.settings_search_no_matches, query.trim()))
        resultCount = found.hits.size + onMainList.size
        val showing = found.corrected?.let { noticeRow(getString(R.string.settings_search_showing, it)) }
        val words = SearchMatch.words(by)
        return if (resultCount == 0) {
            listOf(nothing)
        } else {
            listOfNotNull(showing) + onMainList + groupedRows(found.hits, words)
        }
    }

    // Nebula: the hits under their pages' names (SearchGroups): a page's
    // first rows and a row that opens the rest, and the rows found only by
    // their description behind one row at the end. words: the query's, for
    // the titles to embolden what they were found by.
    private fun groupedRows(hits: List<SettingsSearchIndex.Hit>, words: List<List<String>>): List<SettingItem> {
        val layout = SearchGroups.of(hits)
        fun more(@androidx.annotation.PluralsRes text: Int, count: Int, group: Int) = SettingItem.Row(
            0,
            onClick = {
                openGroups += group
                render()
            },
            titleText = resources.getQuantityString(text, count, count),
            look = SettingItem.RowLook(end = 0)
        )
        return buildList {
            layout.leads.forEach { add(hitRow(it, words)) }
            for (page in layout.pages) {
                add(SettingItem.Header(page.titleRes))
                val shown = page.shown(open = page.titleRes in openGroups)
                shown.forEach { add(hitRow(it, words, underPage = true)) }
                val rest = page.hits.size - shown.size
                if (rest > 0) add(more(R.plurals.settings_search_more, rest, page.titleRes))
            }
            if (layout.mentions.isEmpty()) return@buildList
            add(SettingItem.Header(R.string.settings_search_mentions))
            // Nothing else found: they are the results, so they show.
            if (MENTIONS in openGroups || layout.mentions.size == hits.size) {
                layout.mentions.forEach { add(hitRow(it, words)) }
            } else {
                add(more(R.plurals.settings_search_show_mentions, layout.mentions.size, MENTIONS))
            }
        }
    }

    // The title with the letters it was found by in bold.
    private fun marked(label: String, words: List<List<String>>): CharSequence {
        val marks = SearchMatch.marks(label, words)
        if (marks.isEmpty()) return label
        return android.text.SpannableString(label).apply {
            marks.forEach {
                setSpan(
                    android.text.style.StyleSpan(android.graphics.Typeface.BOLD), it.first, it.last + 1,
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }
    }

    // Nebula: the Changed settings list (the main list's row, or a search with
    // nothing typed): each row off its default, as a search hit, under its
    // page's name. All of a page's rows show, as the list is to be gone through.
    private fun changedItems(): List<SettingItem> {
        val hits = changedHits()
        listedChanged = hits.map { it.entry.row }
        val about = if (hits.isEmpty()) R.string.changed_settings_none else R.string.changed_settings_about
        return buildList {
            add(noticeRow(getString(about)))
            for (page in SearchGroups.of(hits).pages) {
                add(SettingItem.Header(page.titleRes))
                page.hits.forEach { add(hitRow(it, underPage = true)) }
            }
        }
    }

    private fun changedHits() = searchIndex.changed(viewModel.state.value.prefs, resets.defaults)

    // Nebula: the rows the Changed list was made with, and whether it shows
    // without one changed since: an Undo brings back the row a reset took. A
    // switch put back in the list stays, so it can be flipped again.
    private var listedChanged: List<SettingItem> = emptyList()

    private fun changedListIsOld(): Boolean =
        ChangedPage.shows(searchActive, typedQuery) && changedHits().any { it.entry.row !in listedChanged }

    // One hit as a row of the results. The entry's own name: a control found
    // inside a row (the Label card's size) is listed as itself and leads to
    // that row. A row a setting hides isn't on its page to land on: the hit
    // names that setting and leads to it instead (#133). Nebula (E5): a
    // switch found works in the results, and a value shows after its page.
    // Nebula: underPage for a hit listed under its page's name, which its
    // line then leaves out.
    private fun hitRow(
        hit: SettingsSearchIndex.Hit,
        words: List<List<String>> = emptyList(),
        underPage: Boolean = false
    ): SettingItem {
        val entry = hit.entry
        val title = marked(entry.itemLabel, words)
        val open: () -> Unit = {
            val hidden = entry.hiddenBy(viewModel.state.value.prefs)
            // Nebula: a link opens where it leads, its results behind it.
            val link = liveRow(entry) as? SettingItem.SectionLink
            if (hidden == null && link != null) {
                link.onClick()
            } else if (hidden == null) {
                navigateTo(entry.sectionTitleRes, entry.spot)
                // Nebula: a picker's row opens it too (SearchOpens).
                SearchOpens.pickerOf(liveRow(entry))?.invoke()
            } else {
                navigateTo(hidden.pageFrom(entry.sectionTitleRes), hiderOf(entry, hidden))
            }
        }
        // The page's own row does the work, with the hooks the index's copy
        // of it leaves out.
        val live = liveRow(entry)
        if (live is SettingItem.Toggle && switchesInResults(live, entry)) {
            return SettingItem.Toggle(
                entry.itemTitleRes,
                get = live.get,
                set = live.set,
                titleText = title,
                subtitleText = { hitSubtitle(hit, entry.hiddenBy(it), underPage) },
                onOpen = open
            )
        }
        return SettingItem.Row(
            entry.itemTitleRes,
            subtitle = { p ->
                val where = hitSubtitle(hit, entry.hiddenBy(p), underPage)
                val value = live?.takeIf { it.reset != null && entry.hiddenBy(p) == null }
                    ?.let { com.supernova.launcher.ui.settings.RowReset.label(this, it, p) }
                listOfNotNull(where, value).filter { it.isNotBlank() }.joinToString(" · ").ifEmpty { null }
            },
            onClick = open,
            titleText = title
        )
    }

    // A plain switch that nothing hides, greys or holds back now.
    private fun switchesInResults(row: SettingItem.Toggle, entry: SettingsSearchIndex.Entry): Boolean {
        val prefs = viewModel.state.value.prefs
        val plain = row.titleText == null && row.onOpen == null
        val free = row.waitingOn(prefs) == null && row.blockedBy(prefs) == null
        return plain && free && entry.hiddenBy(prefs) == null
    }

    // The row a hit names, on its page as the page shows it.
    private fun liveRow(entry: SettingsSearchIndex.Entry): SettingItem? =
        entry.spot.on(pageItems(entry.sectionTitleRes))

    private fun pageItems(@androidx.annotation.StringRes title: Int): List<SettingItem> =
        (if (title == styleSection.title) styleSection else sections.firstOrNull { it.title == title })
            ?.items.orEmpty()

    // Nebula: the row to turn on for a hidden hit: its own card's, where the
    // page has one of that title on each (Border's color on Theme).
    private fun hiderOf(entry: SettingsSearchIndex.Entry, hidden: SettingItem.HiddenBy): RowSpot {
        if (hidden.pageFrom(entry.sectionTitleRes) != entry.sectionTitleRes) return RowSpot(hidden.setting)
        val prefs = viewModel.state.value.prefs
        return RowSpot.over(liveRow(entry), hidden.setting, pageItems(entry.sectionTitleRes)) { it.shownIn(prefs) }
    }

    // A hit's page, and for a hidden row what brings it back:
    // "Dock · Needs Show dock on". A hit found through its description
    // shows that line, so it's clear why it came up (#218).
    // Nebula: without the page for a hit under its page's name (underPage),
    // and null where that leaves nothing to say. A row whose title its page
    // repeats names its card: "Theme · Windows" (RowSpot.cards).
    private fun hitSubtitle(
        hit: SettingsSearchIndex.Hit,
        hidden: SettingItem.HiddenBy?,
        underPage: Boolean = false
    ): CharSequence? {
        val entry = hit.entry
        // Nebula: a row that only says how says it here too (HowToRow).
        val told = entry.description.takeIf { hidden == null && (hit.byDescription || entry.row.tells) }
        // A page's own hit is named by its title alone.
        val page = entry.sectionLabel.takeUnless { underPage || entry.isPage }
        val over = listOf(entry.card, entry.holder).filter { it.isNotEmpty() }
        return (listOf(page) + over + told + hitNeeds(entry, hidden)).filterNotNull().distinct()
            .joinToString(" · ").ifEmpty { null }
    }

    // Nebula: what a row hidden or greyed on its page needs, null for one that works.
    private fun hitNeeds(entry: SettingsSearchIndex.Entry, hidden: SettingItem.HiddenBy?): String? {
        val needs = com.supernova.launcher.ui.settings.HitNeeds
        if (hidden != null) return needs.hidden(this, hidden)
        return liveRow(entry)?.let {
            needs.greyed(this, it, pageItems(entry.sectionTitleRes), viewModel.state.value.prefs)
        }
    }

    // Nebula: keyboard is false for a search brought back, whose results are
    // there to be read.
    private fun setSearchActive(active: Boolean, keyboard: Boolean = true) {
        if (searchActive == active) return
        searchActive = active
        // Nebula: the toolbar's button ends the search it began, and shows and says so.
        binding.settingsSearchButton.setImageResource(if (active) R.drawable.ic_menu_remove else R.drawable.ic_search)
        binding.settingsSearchButton.contentDescription =
            getString(if (active) R.string.a11y_close_search else R.string.settings_search_hint)
        val imm = getSystemService(InputMethodManager::class.java)
        if (currentSection == null) {
            // The pill: typing is what starts a search there, so only the
            // way out needs doing. The flag is already down, so clearing the
            // text does not come back through the pill's text watcher.
            if (!active) {
                binding.rootSearchInput.text?.clear()
                binding.rootSearchInput.clearFocus()
                imm?.hideSoftInputFromWindow(binding.rootSearchInput.windowToken, 0)
            }
        } else {
            binding.settingsTitleBox.visibility = if (active) View.GONE else View.VISIBLE
            binding.settingsMoreButton.visibility = if (active) View.GONE else View.VISIBLE
            binding.settingsSearchInput.visibility = if (active) View.VISIBLE else View.GONE
            if (active && keyboard) {
                binding.settingsSearchInput.requestFocus()
                imm?.showSoftInput(binding.settingsSearchInput, 0)
            } else if (!active) {
                binding.settingsSearchInput.text?.clear()
                imm?.hideSoftInputFromWindow(binding.settingsSearchInput.windowToken, 0)
            }
        }
        render()
    }

    // Lands on the section (or the Styles tab) holding the matched row, then
    // scrolls it into view; the adapter flashes it on its next bind.
    // singleTask in its own task: reopening Settings resumes the existing
    // instance, so a deep link arrives here and not through onCreate.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (returning.startsOver()) showFirstPage()
        handleDeepLink(intent)
    }

    // Nebula: the main list at its top, as a fresh open shows it (B12).
    private fun showFirstPage() {
        setSearchActive(false)
        trail.clear()
        showPage(PageTrail.ROOT, RowSpot(0), flash = false)
        binding.settingsAppBar.setExpanded(true, false)
        binding.settingsRecycler.scrollToPosition(0)
    }

    // Deep link from the global search overlay: land on the section and flash
    // the matched row.
    private fun handleDeepLink(intent: Intent) {
        // A drawer tab's or folder's menu: the Drawer groups page, on that
        // group's own page when it gives one's id (AllTab.ID is All's, "" the
        // list).
        val group = intent.getStringExtra(EXTRA_DRAWER_GROUP)
        val item = openItemPage(intent.getStringExtra(EXTRA_FOLDER) ?: intent.getStringExtra(EXTRA_WIDGET))
        val page = when {
            item != null -> item
            intent.getBooleanExtra(EXTRA_OPEN_SEARCH_BAR, false) -> R.string.desktop_search_bar
            group != null -> R.string.drawer_tabs_folders
            else -> intent.getIntExtra(EXTRA_SECTION_TITLE_RES, 0)
        }
        if (page == 0) return
        navigateTo(page, intent.getIntExtra(EXTRA_HIGHLIGHT_TITLE_RES, 0), flash = group == null)
        // Nebula: the pages above it are behind it, not what showed before.
        trail.enter(page, subPageParents::get)
        if (group != null) groupsPane?.show(true, group.ifEmpty { null })
    }

    // A row of the root list into view, a little below the top, unless it is
    // already among the first rows the open header shows.
    private fun scrollRootTo(@androidx.annotation.StringRes title: Int) {
        val position = adapter.positionOf(RowSpot(title))
        if (position < ROOT_ROWS_IN_VIEW) return
        binding.settingsAppBar.setExpanded(false, false)
        (binding.settingsRecycler.layoutManager as? LinearLayoutManager)
            ?.scrollToPositionWithOffset(position, dp(72))
    }

    // The tabs are ways in, not steps: Back from Settings closes it, and
    // from Theme goes to Settings, whatever was open before.
    private fun tapTab(tab: Tab) {
        themeFromRow = false
        if (tab == Tab.STYLE) trail.enter(R.string.style_tab, subPageParents::get) else trail.clear()
        selectTab(tab)
    }

    // Nebula: Theme came from its row on the main list (B13), until Back
    // reaches the main list again or a tab is tapped; its own pages keep it.
    private var themeFromRow = false

    private fun selectTab(tab: Tab) {
        if (tab == Tab.SETTINGS && trail.isEmpty) themeFromRow = false
        if (tab == currentTab) return
        // A section's search lives in its toolbar, which the other tab
        // doesn't show, so it ends here. A query in the pill stays: both
        // tabs wear the pill. Nebula: the Changed list is no query, and
        // ends too (ChangedPage).
        val changed = ChangedPage.shows(searchActive, binding.rootSearchInput.text)
        if (currentSection != null || changed) setSearchActive(false)
        currentTab = tab
        currentSection = null
        render()
    }

    // A row of the open page into view, flashed as a search landing is: where
    // a greyed row that waits on it sends a tap (#323). A row already in full
    // view only flashes: the list stays where it is (#406).
    private fun showRow(spot: RowSpot) {
        val position = adapter.reveal(spot)
        if (position < 0) return
        if (!fullyInView(position)) {
            (binding.settingsRecycler.layoutManager as? LinearLayoutManager)
                ?.scrollToPositionWithOffset(position, dp(72))
        }
        // A payload rebinds the row in place, so the flash isn't crossfaded.
        adapter.notifyItemChanged(position, SHOW_ROW)
        // Nebula: the flash is only seen: a screen reader goes on from the row.
        binding.settingsRecycler.post {
            binding.settingsRecycler.findViewHolderForAdapterPosition(position)?.itemView?.let(SpokenRole::readFrom)
        }
    }

    // Nebula: the setting a greyed row needs, on whichever page it is: Back
    // returns to the greyed row.
    private fun showNeeded(needed: com.supernova.launcher.ui.settings.NeededRow) {
        val spot = RowSpot(needed.row)
        when {
            needed.phone != null -> runLogged("open the phone's settings") { startActivity(Intent(needed.phone)) }
            needed.page == here && !searchActive -> showRow(spot)
            else -> navigateTo(needed.page, spot, flash = needed.row != 0)
        }
    }

    // Whether all of a row shows, clear of the group label stuck over the
    // top. A row just unfolded isn't laid out yet, so it doesn't.
    private fun fullyInView(position: Int): Boolean {
        val list = binding.settingsRecycler
        if (list.hasPendingAdapterUpdates()) return false
        val row = list.findViewHolderForAdapterPosition(position)?.itemView
        return row != null && row.top >= stickyLabels.coveredTo && row.bottom <= shownHeight
    }

    // Nebula: how much of the list is in sight: it runs on under the screen's
    // end while the preview over it is out.
    private val shownHeight: Int get() = binding.settingsCoordinator.height - binding.settingsAppBar.bottom

    private fun navigateTo(sectionTitleRes: Int, itemTitleRes: Int, flash: Boolean = true) {
        navigateTo(sectionTitleRes, RowSpot(itemTitleRes), flash)
    }

    private fun navigateTo(sectionTitleRes: Int, spot: RowSpot, flash: Boolean = true) {
        // Nebula: from a search's results, Back returns to them.
        val search = if (searchActive) shownSearch() else null
        if (search != null) places.leave(resultsPlace())
        setSearchActive(false)
        trail.leave(here, sectionTitleRes, search)
        showPage(sectionTitleRes, spot, flash)
    }

    private fun showPage(sectionTitleRes: Int, spot: RowSpot, flash: Boolean) {
        if (flash) adapter.setHighlight(spot)
        if (sectionTitleRes == styleSection.title) {
            currentSection = null
            if (currentTab != Tab.STYLE) selectTab(Tab.STYLE) else render()
        } else {
            if (currentTab != Tab.SETTINGS) selectTab(Tab.SETTINGS)
            currentSection = sections.firstOrNull { it.title == sectionTitleRes }
            render()
        }
        val position = adapter.positionOf(spot)
        if (position >= 0) {
            (binding.settingsRecycler.layoutManager as? LinearLayoutManager)
                ?.scrollToPositionWithOffset(position, dp(72))
        } else if (flash) {
            // The row is currently hidden by its visibleIf; landing on the
            // section without a flash is the honest outcome.
            adapter.clearHighlight()
        }
    }


    private fun showPaletteSourcePicker() {
        // Nebula: with Nebula's own colours, and the others on every surface.
        val modes = PaletteRow.offered(viewModel.state.value.prefs)
        val muted = com.supernova.launcher.ui.PickerLook.of(this, viewModel.state.value.prefs).muted
        val labels = modes.map { PaletteRow.menuLabel(this, it, muted) }
        val current = modes.indexOf(PaletteRow.current(viewModel.state.value.prefs))

        showChoice(R.string.launcher_palette, labels, current) { which ->
            val mode = modes[which]
            viewModel.setAll(PaletteRow.picked(viewModel.state.value.prefs, mode))
            if (mode == PaletteSourceMode.CUSTOM) promptPaletteSeed()
        }
    }

    // The Custom palette's own colour, in the colour picker.
    private fun promptPaletteSeed() {
        val prefs = viewModel.state.value.prefs
        val current = com.supernova.launcher.ui.theme.HexColor.parse(prefs.paletteSeed)
            ?: AccentTheme.color(this, prefs)
        showSolidColor(
            com.supernova.launcher.ui.settings.SolidColorPick(
                R.string.palette_seed_title, current,
                onColor = { color ->
                    val hex = com.supernova.launcher.ui.theme.HexColor.format(color, withAlpha = false)
                    viewModel.set(Pref.paletteSeed, hex)
                }
            ).apply {
                // Nebula (E3): back to the colour the sheet opened on.
                revert = { viewModel.set(Pref.paletteSeed, prefs.paletteSeed) }
            }
        )
    }

    // A solid colour (the accent, the palette's colour). A new accent
    // recreates Settings, so not while the sheet is open: once it closes.
    private fun showSolidColor(pick: com.supernova.launcher.ui.settings.SolidColorPick) {
        val prefs = viewModel.state.value.prefs
        val palette = com.supernova.launcher.ui.theme.PaletteFactory.resolve(
            this, prefs.paletteSource, prefs.paletteSeed
        )
        colorSheetOpen = true
        com.supernova.launcher.ui.settings.SolidColorSheet(this, palette, pick, prefs).show {
            colorSheetOpen = false
            recreateForAccent(viewModel.state.value.prefs)
        }
    }

    // The Custom engine's search URL, %s where the query goes. An address
    // that isn't http(s) is refused and the field stays open with the error.
    private fun promptSearchUrl(select: Boolean) {
        val prefs = viewModel.state.value.prefs
        val input = EditText(this).apply {
            hint = getString(R.string.search_web_custom_url)
            setText(prefs.searchWebCustomUrl.ifEmpty { "https://" })
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI
            setSingleLine()
        }
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.search_web_custom_title)
            .setMessage(R.string.search_web_custom_message)
            .setView(com.supernova.launcher.ui.DialogField.wrap(input))
            .setPositiveButton(R.string.save, null)
            .setNegativeButton(R.string.cancel, null)
            .show()
        dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener {
            val url = input.text?.toString().orEmpty().trim()
            if (!com.supernova.launcher.search.WebEngine.isUsableUrl(url)) {
                input.error = getString(R.string.search_web_custom_invalid)
                return@setOnClickListener
            }
            viewModel.set(Pref.searchWebCustomUrl, url)
            if (select) viewModel.set(Pref.searchWebProvider, com.supernova.launcher.search.WebProvider.CUSTOM)
            dialog.dismiss()
        }
    }

    // Current default home's label, shown as the row's value pill.
    private fun defaultLauncherLabel(): CharSequence? = HomeRole.defaultHomeLabel(this)

    // Once we hold the default, the system picker is the only place to change
    // it; ACTION_HOME_SETTINGS is the closest deep link every OEM ships.
    private fun openHomeSettings() {
        runLogged("open default home settings") { startActivity(HomeRole.homeSettingsIntent()) }
    }

    private fun isHomeRoleNeeded(): Boolean = HomeRole.isNeeded(this)

    private fun requestHomeRole() {
        HomeRole.requestIntent(this)?.let { requestHomeRoleLauncher.launch(it) }
    }

    // The action picker: the launcher's actions, any app (hidden ones
    // too) or one of its shortcuts, or an app's shortcut screen.
    private fun showActionPicker(
        title: String,
        actions: List<GestureAction>,
        // Nebula: what the pick is for, should it wait on an app's shortcut
        // screen over a recreate (PendingPick).
        target: com.supernova.launcher.ui.settings.PendingPick? = null,
        save: (GestureBinding) -> Unit
    ) {
        com.supernova.launcher.ui.ActionPickerSheet.show(this, viewModel, title, actions) { pick ->
            val binding = when (pick) {
                com.supernova.launcher.ui.ActionPick.None -> GestureBinding(GestureAction.NONE)
                is com.supernova.launcher.ui.ActionPick.Action -> GestureBinding(pick.action)
                is com.supernova.launcher.ui.ActionPick.Page ->
                    GestureBinding(GestureAction.JUMP_TO_PAGE, payload = pick.index.toString(), label = pick.label)
                is com.supernova.launcher.ui.ActionPick.App -> GestureBinding(
                    GestureAction.LAUNCH_APP,
                    payload = "${pick.app.packageName}/${pick.app.className}@${pick.app.userSerial}",
                    label = pick.app.label
                )
                is com.supernova.launcher.ui.ActionPick.Shortcut -> GestureBinding(
                    GestureAction.LAUNCH_SHORTCUT,
                    payload = "${pick.app.packageName}|${pick.shortcutId}@${pick.app.userSerial}",
                    label = pick.label
                )
                is com.supernova.launcher.ui.ActionPick.Activity ->
                    GestureBinding(GestureAction.LAUNCH_INTENT, payload = pick.intentUri, label = pick.label)
                // Only a folder's own swipe rows offer this: there is no
                // folder for a gesture to open an item of.
                is com.supernova.launcher.ui.ActionPick.FolderItem -> return@show
                is com.supernova.launcher.ui.ActionPick.Legacy -> {
                    pendingShortcutPick = save
                    pendingPick = target
                    runLogged("open shortcut creator") {
                        createGestureShortcut.launch(Intent(Intent.ACTION_CREATE_SHORTCUT).setComponent(pick.component))
                    }.onFailure {
                        pendingShortcutPick = null
                        pendingPick = null
                        Toast.makeText(this, R.string.launch_failed, Toast.LENGTH_SHORT).show()
                    }
                    return@show
                }
            }
            save(binding)
        }
    }

    // Icon shape: a sheet of every shape drawn as itself, so the choice is
    // made by looking at the shapes rather than by reading their names.
    private fun showIconShapePicker() {
        val prefs = viewModel.state.value.prefs
        val current = prefs.iconShape
        val custom = CustomShapeSpec.decode(prefs.iconShapeCustom)
        val colors = com.supernova.launcher.ui.SettingsContext.of(this, prefs)
        val inflater = android.view.LayoutInflater.from(colors)
        val sheetBinding = SheetIconShapeBinding.inflate(inflater)
        val sheet = com.supernova.launcher.ui.Sheets.open(colors)
        val accent = com.google.android.material.color.MaterialColors.getColor(
            sheetBinding.root, androidx.appcompat.R.attr.colorAccent
        )
        val dark = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        val corner = dp(SHAPE_TILE_CORNER_DP).toFloat()
        IconShape.entries.forEach { shape ->
            val tile = ItemIconShapeBinding.inflate(inflater, sheetBinding.shapeGrid, false)
            val selected = shape == current
            tile.shapeLabel.setText(EnumLabels.of(shape))
            tile.shapeLabel.setTextColor(colors.getColor(if (selected) R.color.textPrimary else R.color.textSecondary))
            if (selected) tile.shapeLabel.typeface = android.graphics.Typeface.DEFAULT_BOLD
            tile.shapeSwatch.set(shape, custom, if (selected) accent else colors.getColor(R.color.textPrimary))
            tile.shapeTile.background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = corner
                if (selected) {
                    setColor(androidx.core.graphics.ColorUtils.setAlphaComponent(
                        accent, if (dark) SHAPE_TINT_DARK else SHAPE_TINT_LIGHT
                    ))
                    setStroke(dp(2), accent)
                } else {
                    setColor(colors.getColor(R.color.settingsPickerTile))
                }
            }
            tile.root.contentDescription = getString(EnumLabels.of(shape))
            tile.root.isSelected = selected
            tile.root.setOnClickListener {
                sheet.dismiss()
                // CUSTOM routes through the per-corner editor; only its OK
                // commits, so cancelling never half-applies the shape.
                if (shape == IconShape.CUSTOM) showCustomShapeEditor() else viewModel.setIconShape(shape)
            }
            sheetBinding.shapeGrid.addView(
                tile.root,
                android.widget.GridLayout.LayoutParams(
                    android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED),
                    android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED, 1f)
                ).apply { width = 0 }
            )
        }
        sheet.setContentView(sheetBinding.root)
        sheet.show()
    }

    // Per-corner editor for the CUSTOM icon shape: a 0-100% stepper plus a
    // Round/Squircle/Cut toggle per corner, previewed live. OK commits both
    // the spec and iconShape=CUSTOM together.
    private fun showCustomShapeEditor() {
        val dialogBinding = DialogCustomShapeBinding.inflate(layoutInflater)
        val spec = CustomShapeSpec.decode(viewModel.state.value.prefs.iconShapeCustom)
        // Working state, indexed in spec order [TL, TR, BR, BL].
        val radii = intArrayOf(spec.radiusAt(0), spec.radiusAt(1), spec.radiusAt(2), spec.radiusAt(3))
        val cuts = arrayOf(spec.cutAt(0), spec.cutAt(1), spec.cutAt(2), spec.cutAt(3))

        fun current() = CustomShapeSpec(radii.toList(), cuts.map { it.name })

        val values = listOf(
            dialogBinding.tlValue, dialogBinding.trValue, dialogBinding.brValue, dialogBinding.blValue
        )
        val cutToggles = listOf(
            dialogBinding.tlCut, dialogBinding.trCut, dialogBinding.brCut, dialogBinding.blCut
        )
        // Nebula: each corner's steppers are read out with its name, in spec order.
        val cornerNames = listOf(
            R.string.corner_top_left, R.string.corner_top_right,
            R.string.corner_bottom_right, R.string.corner_bottom_left
        )

        fun refresh() {
            values.forEachIndexed { index, view ->
                StepperSpeech.show(view, getString(R.string.opacity_percent, radii[index]))
            }
            cutToggles.forEachIndexed { index, view ->
                view.text = getString(EnumLabels.of(cuts[index]))
                // Which corner it is, said with its cut: "Top left, Round".
                view.contentDescription = getString(R.string.a11y_named, getString(cornerNames[index]), view.text)
            }
            dialogBinding.shapePreview.spec = current()
        }

        fun wireCorner(index: Int, minus: android.view.View, plus: android.view.View) {
            // Held, a stepper keeps going until the corner is round or square.
            fun nudge(delta: Int): Boolean {
                val target = (radii[index] + delta).coerceIn(0, 100)
                if (target == radii[index]) return false
                radii[index] = target
                refresh()
                return true
            }
            Steppers.hold(minus, { nudge(-RADIUS_STEP) })
            Steppers.hold(plus, { nudge(RADIUS_STEP) })
            StepperSpeech.name(minus, plus, cornerNames[index])
            StepperSpeech.live(values[index])
            SpokenRole.button(cutToggles[index])
            cutToggles[index].setOnClickListener {
                cuts[index] = CornerCut.entries[(cuts[index].ordinal + 1) % CornerCut.entries.size]
                refresh()
            }
        }
        wireCorner(0, dialogBinding.tlMinus, dialogBinding.tlPlus)
        wireCorner(1, dialogBinding.trMinus, dialogBinding.trPlus)
        wireCorner(2, dialogBinding.brMinus, dialogBinding.brPlus)
        wireCorner(3, dialogBinding.blMinus, dialogBinding.blPlus)
        // Nebula: the steppers take a touch a little around them too, short
        // of the corner's cut button beside them.
        com.supernova.launcher.ui.TouchRoom.attach(dialogBinding.root, others = { cutToggles }) {
            with(dialogBinding) { listOf(tlMinus, tlPlus, trMinus, trPlus, brMinus, brPlus, blMinus, blPlus) }
        }
        refresh()

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.custom_shape_title)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.save) { _, _ ->
                viewModel.set(Pref.iconShapeCustom, current().encode())
                viewModel.setIconShape(IconShape.CUSTOM)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    // Two chained time pickers: dark-from, then dark-until (D1).
    // Nebula: both times on one sheet (D1).
    private fun showThemeScheduleEditor() {
        com.supernova.launcher.ui.settings.ThemeScheduleSheet.show(this, viewModel)
    }

    // Rows and columns edit against local state with a live mini-grid; only
    // OK commits, so Cancel never half-applies a grid.
    private fun showDesktopGridDialog() {
        val dialogBinding = DialogDesktopGridBinding.inflate(layoutInflater)
        val prefs = viewModel.state.value.prefs
        var rows = prefs.gridRows
        var cols = prefs.gridCols
        dialogBinding.gridPreview.cellColor = (0x30 shl 24) or (getColor(R.color.textPrimary) and 0xFFFFFF)

        fun refresh() {
            StepperSpeech.show(dialogBinding.rowsValue, rows.toString())
            StepperSpeech.show(dialogBinding.colsValue, cols.toString())
            dialogBinding.gridPreview.set(rows, cols)
        }
        // A grid set while Big grid was on keeps its size as the cap, so "+"
        // never shrinks it.
        val most = com.supernova.launcher.data.GridLimits.desktop(prefs)
        val mostRows = maxOf(most, prefs.gridRows)
        val mostCols = maxOf(most, prefs.gridCols)
        fun nudge(current: Int, delta: Int, least: Int, most: Int, set: (Int) -> Unit): Boolean {
            val target = (current + delta).coerceIn(least, most)
            if (target == current) return false
            set(target)
            refresh()
            return true
        }
        Steppers.hold(dialogBinding.rowsUp, { nudge(rows, 1, 2, mostRows) { rows = it } })
        Steppers.hold(dialogBinding.rowsDown, { nudge(rows, -1, 2, mostRows) { rows = it } })
        Steppers.hold(dialogBinding.colsUp, { nudge(cols, 1, 2, mostCols) { cols = it } })
        Steppers.hold(dialogBinding.colsDown, { nudge(cols, -1, 2, mostCols) { cols = it } })
        // Nebula: the steppers named for a screen reader, and their values spoken.
        StepperSpeech.grid(dialogBinding)
        // Nebula: and a touch a little around them reaches them too.
        com.supernova.launcher.ui.TouchRoom.grid(dialogBinding)
        dialogBinding.subgridCheck.isChecked = prefs.subgrid
        dialogBinding.subgridToggle.setOnClickListener { dialogBinding.subgridCheck.toggle() }
        refresh()

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.desktop_grid)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.save) { _, _ ->
                viewModel.set(Pref.gridRows, rows)
                viewModel.set(Pref.gridCols, cols)
                viewModel.set(Pref.subgrid, dialogBinding.subgridCheck.isChecked)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    // The drawer twin of the desktop grid dialog, on the same layout: rows
    // and columns step down to 0 = Auto (both apply to the two grid styles);
    // the subgrid switch has no drawer meaning and hides. Portrait and
    // landscape each keep a grid, as the reference's dialog does (#472): a
    // switch on top picks which one the steppers edit, starting on the
    // orientation the screen is in. Only OK commits, both grids at once.
    private fun showDrawerGridDialog() {
        val dialogBinding = DialogDesktopGridBinding.inflate(layoutInflater)
        val prefs = viewModel.state.value.prefs
        // [rows, columns] per orientation.
        val portrait = intArrayOf(prefs.drawerRows, prefs.drawerColumns)
        val landscape = intArrayOf(prefs.drawerRowsLand, prefs.drawerColumnsLand)
        val sidewaysNow = resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        var editing = if (sidewaysNow) landscape else portrait
        dialogBinding.gridPreview.cellColor = (0x30 shl 24) or (getColor(R.color.textPrimary) and 0xFFFFFF)
        dialogBinding.subgridRow.visibility = View.GONE
        val auto = getString(R.string.drawer_columns_auto)
        // The phone-shaped box's long and short sides, as the layout has it.
        val boxSides = dialogBinding.gridPreviewBox.layoutParams.let { it.height to it.width }
        dialogBinding.gridNote.visibility = View.VISIBLE

        fun refresh() {
            val sideways = editing === landscape
            StepperSpeech.show(dialogBinding.rowsValue, editing[0].takeIf { it > 0 }?.toString() ?: auto)
            StepperSpeech.show(dialogBinding.colsValue, editing[1].takeIf { it > 0 }?.toString() ?: auto)
            previewDrawerGrid(dialogBinding, editing[0], editing[1], sideways, boxSides)
            dialogBinding.gridNote.text = drawerGridNote(sideways)
        }
        val mostRows = maxOf(
            com.supernova.launcher.data.GridLimits.drawerRows(prefs), prefs.drawerRows, prefs.drawerRowsLand
        )
        val mostCols = maxOf(
            com.supernova.launcher.data.GridLimits.drawerColumns(prefs), prefs.drawerColumns, prefs.drawerColumnsLand
        )
        fun nudge(index: Int, delta: Int, most: Int): Boolean {
            val current = editing[index]
            val target = (current + delta).coerceIn(0, most)
            if (target == current) return false
            editing[index] = target
            refresh()
            return true
        }
        Steppers.hold(dialogBinding.rowsUp, { nudge(0, 1, mostRows) })
        Steppers.hold(dialogBinding.rowsDown, { nudge(0, -1, mostRows) })
        Steppers.hold(dialogBinding.colsUp, { nudge(1, 1, mostCols) })
        Steppers.hold(dialogBinding.colsDown, { nudge(1, -1, mostCols) })
        // Nebula: the steppers named for a screen reader, and their values spoken.
        StepperSpeech.grid(dialogBinding)
        // Nebula: and a touch a little around them reaches them too.
        com.supernova.launcher.ui.TouchRoom.grid(dialogBinding)
        dialogBinding.gridOrientation.visibility = View.VISIBLE
        dialogBinding.gridOrientation.check(
            if (editing === landscape) R.id.gridLandscape else R.id.gridPortrait
        )
        dialogBinding.gridOrientation.addOnButtonCheckedListener { _, id, checked ->
            if (!checked) return@addOnButtonCheckedListener
            editing = if (id == R.id.gridLandscape) landscape else portrait
            refresh()
        }
        refresh()

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.drawer_grid)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.save) { _, _ ->
                viewModel.set(Pref.drawerRows, portrait[0])
                viewModel.set(Pref.drawerColumns, portrait[1])
                viewModel.set(Pref.drawerRowsLand, landscape[0])
                viewModel.set(Pref.drawerColumnsLand, landscape[1])
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    // The drawer grid dialog's preview: the box turns with the screen it
    // stands for, and shows the effective grid; Auto renders a
    // representative one. boxSides: the box's long and short side.
    private fun previewDrawerGrid(
        binding: DialogDesktopGridBinding,
        rows: Int,
        cols: Int,
        sideways: Boolean,
        boxSides: Pair<Int, Int>
    ) {
        val (long, short) = boxSides
        binding.gridPreviewBox.updateLayoutParams {
            width = if (sideways) long else short
            height = if (sideways) short else long
        }
        binding.gridPreview.set(
            rows.takeIf { it > 0 } ?: if (sideways) AUTO_PREVIEW_SHORT else AUTO_PREVIEW_ROWS,
            cols.takeIf { it > 0 } ?: if (sideways) AUTO_PREVIEW_LONG else AUTO_PREVIEW_COLS
        )
    }

    // The landscape grid adds what its Auto means.
    private fun drawerGridNote(landscape: Boolean): String {
        val rows = getString(R.string.drawer_grid_rows_note)
        return if (landscape) rows + "\n\n" + getString(R.string.drawer_grid_land_note) else rows
    }

    // Folder icon appearance: shape + outline/window-color toggles, all
    // edited against a live FolderIconDrawable preview.
    // Only OK commits the prefs.
    private fun showFolderIconEditor() {
        val dialogBinding = DialogFolderIconBinding.inflate(layoutInflater)
        val prefs = viewModel.state.value.prefs
        var shapeName = prefs.folderIconShape
        // Nebula: with Material You on, the colour picked over it.
        var plateColor = com.supernova.launcher.ui.theme.MaterialOverrides.folderIcon(prefs)
        fun colored(color: String) =
            com.supernova.launcher.ui.theme.MaterialOverrides.withFolderIcon(prefs, color)
        dialogBinding.outlineCheck.isChecked = prefs.folderIconOutline
        dialogBinding.matchColorCheck.isChecked = prefs.folderMatchWindowColor

        // Nebula: the apps of the page's own preview, no placeholder tiles.
        val sampleIcons = com.supernova.launcher.ui.FolderPictures(this, viewModel).sampleMembers()
        val resolved = Styles.resolve(this, prefs).of(SurfaceId.FOLDER)

        fun refresh() {
            dialogBinding.shapeValue.text = if (shapeName.isEmpty()) {
                getString(R.string.folder_shape_match_icons)
            } else {
                getString(EnumLabels.of(IconShape.fromName(shapeName)))
            }
            // The plate's own colour only counts while it doesn't match.
            val colorShown = if (dialogBinding.matchColorCheck.isChecked) View.GONE else View.VISIBLE
            dialogBinding.colorRow.visibility = colorShown
            dialogBinding.colorDivider.visibility = colorShown
            dialogBinding.colorValue.text = plateColorLabel(plateColor)
            // As Save would leave them.
            val picked = colored(plateColor).copy(folderMatchWindowColor = dialogBinding.matchColorCheck.isChecked)
            dialogBinding.folderIconPreview.setImageDrawable(
                com.supernova.launcher.ui.FolderIconDrawable(
                    sampleIcons,
                    dp(FOLDER_PREVIEW_DP),
                    style = prefs.folderPreviewStyle,
                    plateColor = com.supernova.launcher.ui.FolderIconDrawable.plateColor(
                        com.supernova.launcher.ui.theme.MaterialSurfaces.folderIconMatches(picked),
                        plateColor, resolved.surface
                    ),
                    shape = com.supernova.launcher.ui.FolderIconDrawable.plateShape(shapeName, prefs),
                    customSpec = CustomShapeSpec.decode(prefs.iconShapeCustom),
                    outlineColor = if (dialogBinding.outlineCheck.isChecked) resolved.accent else 0,
                    outlineWidthPx = 2f * resources.displayMetrics.density,
                    prioritizeFirst = prefs.folderPrioritizeFirst,
                    glass = com.supernova.launcher.ui.FolderIconDrawable.glassFor(picked),
                    shadow = prefs.iconShadow
                ).apply { setAppSize(prefs) }
            )
        }

        dialogBinding.shapeRow.setOnClickListener { row ->
            // Opened over the row's value, at its end, in the dialog's window.
            val value = dialogBinding.shapeValue
            val valueX = IntArray(2).also(value::getLocationInWindow)[0] + value.width / 2f
            val shapes = IconShape.entries.filter { it != IconShape.SYSTEM }
            val names = listOf("") + shapes.map { it.name }
            val labels = listOf<CharSequence>(getString(R.string.folder_shape_match_icons)) +
                shapes.map { getString(EnumLabels.of(it)) }
            val current = names.indexOf(shapeName).coerceAtLeast(0)
            val extras = MenuExtras(inDialog = row to valueX)
            showChoice(getString(R.string.folder_icon_shape), labels, current, extras) { which ->
                shapeName = names[which]
                refresh()
            }
        }
        dialogBinding.colorRow.setOnClickListener {
            val palette = com.supernova.launcher.ui.theme.PaletteFactory.resolve(
                this, prefs.paletteSource, prefs.paletteSeed
            )
            val pick = ColorPick(R.string.folder_plate_color, plateColor, FolderIconDrawable.DEFAULT_PLATE_COLOR)
            val preview = com.supernova.launcher.ui.settings.PagePreview(PreviewKind.FOLDER, viewModel) { color ->
                colored(color).copy(folderMatchWindowColor = false, folderIconShape = shapeName)
            }
            ColorSheet(this, palette, pick, prefs, preview).show { plateColor = it; refresh() }
        }
        listOf(
            dialogBinding.outlineRow to dialogBinding.outlineCheck,
            dialogBinding.matchColorRow to dialogBinding.matchColorCheck
        ).forEach { (row, box) ->
            row.setOnClickListener { box.toggle() }
            box.setOnCheckedChangeListener { _, _ -> refresh() }
        }
        refresh()

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.folder_icon_appearance)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.save) { _, _ ->
                viewModel.set(Pref.folderIconShape, shapeName)
                viewModel.set(Pref.folderIconOutline, dialogBinding.outlineCheck.isChecked)
                viewModel.set(Pref.folderMatchWindowColor, dialogBinding.matchColorCheck.isChecked)
                saveFolderIconColor(plateColor)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    // Nebula: kept as the folder icon's own colour, or over Material You.
    private fun saveFolderIconColor(color: String) {
        val picked = com.supernova.launcher.ui.theme.MaterialOverrides
            .withFolderIcon(viewModel.state.value.prefs, color)
        viewModel.set(Pref.folderPlateColor, picked.folderPlateColor)
        viewModel.set(Pref.styleConfig, picked.styleConfig)
    }

    // A curated color by name, any other by hex, and the opacity when it
    // isn't solid: "Red", "Red, 50%", "#3F51B5".
    private fun plateColorLabel(stored: String): String =
        SettingsCatalogue.colorLabel(this, stored, com.supernova.launcher.ui.FolderIconDrawable.DEFAULT_PLATE_COLOR)

    private fun showLockMethodPicker() {
        // Nebula: Root is under Advanced on the page (RootLockRow), and in
        // force it ticks neither of these.
        val methods = listOf(LockMethod.ACCESSIBILITY, LockMethod.DEVICE_ADMIN)
        // Each with how the phone unlocks after it, their one real difference.
        val muted = com.supernova.launcher.ui.PickerLook.of(this, viewModel.state.value.prefs).muted
        val labels = listOf(
            R.string.lock_method_accessibility to R.string.lock_how_accessibility_note,
            R.string.lock_method_device_admin to R.string.lock_how_device_admin_note
        ).map { (name, note) -> NotedOption.of(getString(name), getString(note), muted) }
        val current = methods.indexOf(viewModel.state.value.prefs.lockMethod)
        showChoice(R.string.lock_how, labels, current) { which ->
            if (methods[which] != LockMethod.DEVICE_ADMIN || SupernovaDeviceAdmin.isActive(this)) {
                viewModel.set(Pref.lockMethod, methods[which])
                return@showChoice
            }
            // Device admin's catch is said before the system screen, and the
            // method is kept only once the admin is really on.
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.device_admin_confirm_title)
                .setMessage(R.string.lock_how_device_admin_ask)
                .setPositiveButton(R.string.continue_label) { _, _ -> launchDeviceAdminRequest() }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }

    // Root is asked for once here, as device admin is: the method is kept
    // only when su grants, and the result is said either way (#599).
    private fun pickRootLock() {
        // The answer replaces the "asking" note rather than queueing behind it.
        val asking = Toast.makeText(this, R.string.root_asking, Toast.LENGTH_SHORT)
        val asked = RootLock.test { result ->
            asking.cancel()
            if (isDestroyed) return@test
            if (result == RootLock.Result.OK) {
                viewModel.set(Pref.lockMethod, LockMethod.ROOT)
            } else {
                // Nebula: without root its switch goes back off (RootLockRow).
                render()
            }
            Toast.makeText(this, RootLock.message(result) ?: R.string.root_granted, Toast.LENGTH_SHORT).show()
        }
        if (asked) asking.show()
    }

    private val deviceAdminLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (SupernovaDeviceAdmin.isActive(this)) viewModel.set(Pref.lockMethod, LockMethod.DEVICE_ADMIN)
            render()
        }

    private fun launchDeviceAdminRequest() {
        val intent = Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
            .putExtra(android.app.admin.DevicePolicyManager.EXTRA_DEVICE_ADMIN, SupernovaDeviceAdmin.component(this))
            .putExtra(
                android.app.admin.DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                getString(R.string.lock_admin_explanation)
            )
        runLogged("ask for device admin") { deviceAdminLauncher.launch(intent) }
    }

    private fun showAutoBackups() {
        val backups = viewModel.autoBackups()
        if (backups.isEmpty()) {
            Toast.makeText(this, R.string.no_auto_backups, Toast.LENGTH_SHORT).show()
            return
        }
        // Nebula: a card for each, with what it holds.
        autoBackups.show(backups)
    }

    // Share a fresh export through a chooser. The payload is staged in
    // cacheDir/share, the only path the manifest FileProvider exposes.
    private fun shareBackup() {
        lifecycleScope.launch {
            runLogged("share backup") {
                val payload = viewModel.exportBackup()
                val dir = java.io.File(cacheDir, "share").apply { mkdirs() }
                val file = java.io.File(dir, com.supernova.launcher.ui.ExportNames.backup(this@SettingsActivity))
                file.writeText(payload)
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    this@SettingsActivity, "$packageName.fileprovider", file
                )
                val send = Intent(Intent.ACTION_SEND)
                    .setType("application/json")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                startActivity(Intent.createChooser(send, getString(R.string.share_backup)))
            }.onFailure {
                Toast.makeText(
                    this@SettingsActivity,
                    getString(R.string.backup_export_failed, it.reason(this@SettingsActivity)),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // About > Crash log. Nothing to share: say so. Otherwise share it as a
    // file headed with the version and device a report needs, or clear it
    // once it has been sent so the next report holds only new crashes.
    private fun showCrashLog() {
        val count = SupernovaApp.crashCount(this)
        // No crash, but the log may still hold failures the app carried on
        // from (Diagnostics), which are worth sending too.
        val recovered = count == 0 && SupernovaApp.crashLog(this).length() > 0
        if (count == 0 && !recovered) {
            Toast.makeText(this, R.string.crash_log_none, Toast.LENGTH_SHORT).show()
            return
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.crash_log)
            .setMessage(
                if (recovered) {
                    getString(R.string.crash_log_recovered_message)
                } else {
                    resources.getQuantityString(R.plurals.crash_log_message, count, count)
                }
            )
            .setPositiveButton(R.string.crash_log_share_button) { _, _ -> shareCrashLog() }
            .setNeutralButton(R.string.crash_log_clear) { _, _ ->
                SupernovaApp.crashLog(this).delete()
                render()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
            .destructive(android.content.DialogInterface.BUTTON_NEUTRAL)
    }

    // Staged in cacheDir/share like the backup, the only path the manifest
    // FileProvider exposes.
    private fun shareCrashLog() {
        runLogged("share crash log") {
            val header = "${getString(R.string.app_name)} ${SupernovaApp.versionLabel(this)}\n" +
                "Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT}), " +
                "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}\n"
            val dir = java.io.File(cacheDir, "share").apply { mkdirs() }
            val file = java.io.File(dir, com.supernova.launcher.ui.ExportNames.CRASH_LOG)
            file.writeText(header + SupernovaApp.crashLog(this).readText())
            val uri = androidx.core.content.FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val send = Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.crash_log_subject))
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            startActivity(Intent.createChooser(send, getString(R.string.crash_log_share)))
        }.onFailure {
            val text = getString(R.string.crash_log_share_failed, it.reason(this@SettingsActivity))
            Toast.makeText(this, text, Toast.LENGTH_LONG)
                .show()
        }
    }

    private fun confirmResetCustomIcons() {
        val count = viewModel.customIcons()
        if (count.total == 0) {
            Toast.makeText(this, R.string.reset_custom_icons_none_toast, Toast.LENGTH_SHORT).show()
            return
        }
        // A tick per kind that has custom icons, with its count; only the
        // drawer's apps start ticked, so icons given to apps on the home
        // screen and folder, tab, shortcut and contact icons stay unless
        // picked (#168, #211).
        val kinds = CustomIcons.Kind.entries.filter { count.of(it) > 0 }
        val ticked = kinds.filterTo(mutableSetOf()) { it == CustomIcons.Kind.APPS }
        val density = resources.displayMetrics.density
        fun dpPx(value: Int) = (value * density).toInt()
        val column = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(dpPx(TICK_LIST_SIDE_DP), dpPx(TICK_LIST_GAP_DP), dpPx(TICK_LIST_SIDE_DP), dpPx(TICK_LIST_GAP_DP))
        }
        var resetButton: android.widget.Button? = null
        // The dialog buttons' colour has no disabled state, so dim by hand.
        fun updateReset() = resetButton?.run {
            isEnabled = ticked.isNotEmpty()
            alpha = if (isEnabled) 1f else DISABLED_ALPHA
        }
        kinds.forEach { kind ->
            column.addView(android.widget.CheckBox(this).apply {
                text = resetKindLabel(kind, count.of(kind))
                minHeight = dpPx(TICK_ROW_MIN_DP)
                // The box drawable has no inset of its own.
                setPaddingRelative(dpPx(12), paddingTop, paddingEnd, paddingBottom)
                isChecked = kind in ticked
                setOnCheckedChangeListener { _, checked ->
                    if (checked) ticked.add(kind) else ticked.remove(kind)
                    updateReset()
                }
            })
        }
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.reset_custom_icons)
            .setMessage(R.string.reset_custom_icons_message)
            .setView(column)
            .setPositiveButton(R.string.reset) { _, _ -> viewModel.resetCustomIcons(ticked.toSet()) }
            .setNegativeButton(R.string.cancel, null)
            .show()
            .destructive()
        resetButton = dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE)
        updateReset()
        // Room under the buttons, which sit close to the dialog's edge.
        dialog.findViewById<View>(androidx.appcompat.R.id.buttonPanel)?.let {
            it.setPadding(it.paddingLeft, it.paddingTop, it.paddingRight, it.paddingBottom + dpPx(BUTTON_BAR_EXTRA_DP))
        }
    }

    // "Apps • 2", the dot and count faded.
    private fun resetKindLabel(kind: CustomIcons.Kind, count: Int): CharSequence {
        val name = getString(
            when (kind) {
                CustomIcons.Kind.APPS -> R.string.reset_custom_icons_apps
                CustomIcons.Kind.PLACED_APPS -> R.string.reset_custom_icons_placed_apps
                CustomIcons.Kind.FOLDERS -> R.string.reset_custom_icons_folders
                CustomIcons.Kind.SHORTCUTS -> R.string.reset_custom_icons_shortcuts
            }
        )
        return android.text.SpannableStringBuilder(name).apply {
            val start = length
            append(" • $count")
            setSpan(
                android.text.style.ForegroundColorSpan(getColor(R.color.textSecondary)),
                start, length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
    }

    private fun confirmResetHiddenLabels() {
        if (viewModel.hiddenLabels().total == 0) {
            Toast.makeText(this, R.string.reset_hidden_labels_empty, Toast.LENGTH_SHORT).show()
            return
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.reset_hidden_labels)
            .setMessage(R.string.reset_hidden_labels_confirm)
            .setPositiveButton(R.string.reset) { _, _ -> viewModel.resetHiddenLabels() }
            .setNegativeButton(R.string.cancel, null)
            .show()
            .destructive()
    }

    private fun showThemes() = themes.show()

    private fun showPresets() {
        val prefs = viewModel.state.value.prefs
        com.supernova.launcher.ui.settings.PresetSheet(this, prefs) { preset ->
            // Nebula: with Undo after (LookUndo).
            looks.putOn(
                getString(R.string.preset_applied, getString(preset.label)),
                getString(R.string.preset_failed),
                com.supernova.launcher.ui.theme.PresetPick.writes(viewModel.state.value.prefs, preset)
            ) { viewModel.applyPreset(preset) }
        }.show()
    }

    // Nebula: a screen's own home screen replaced by a copy of the main one.
    private fun confirmRestartScreen(kind: com.supernova.launcher.modes.ScreenKind) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.screen_restart_q)
            .setMessage(R.string.screen_restart_message)
            .setPositiveButton(R.string.screen_restart_do) { _, _ -> viewModel.restartScreen(kind) }
            .setNegativeButton(R.string.cancel, null)
            .show()
            .destructive()
    }

    // Nebula: Undo right after (LookUndo holds Settings from starting again
    // for the new accent meanwhile); the snapshot is the way back later.
    private fun confirmResetColors() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.reset_colors)
            .setMessage(R.string.reset_colors_message)
            .setPositiveButton(R.string.reset) { _, _ ->
                looks.putOn(
                    getString(R.string.reset_colors_done),
                    getString(R.string.reset_colors_failed),
                    com.supernova.launcher.ui.theme.ColorReset.writes(viewModel.state.value.prefs)
                ) { viewModel.resetColors() }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
            .destructive()
    }

    private fun confirmResetToDefaults() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.reset_to_default)
            .setMessage(R.string.nebula_reset_to_default_message)
            .setPositiveButton(R.string.reset) { _, _ ->
                // Nebula: it empties the private apps list too.
                com.supernova.launcher.ui.PrivateApps.beforeClearing(
                    this, viewModel.state.value.prefs, ::resetToDefaults
                )
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
            .destructive()
    }

    private fun resetToDefaults() {
        lifecycleScope.launch {
            // Capture the doomed widget ids before the model goes away.
            val widgetIds = runLogged("read widget ids before reset") {
                viewModel.persistedWidgetIds()
            }.getOrNull().orEmpty()
            runLogged("reset to defaults") { viewModel.resetToDefaults() }
                .onSuccess {
                    // Free the host ids now instead of waiting for the
                    // next launcher create's orphan sweep; the host is
                    // addressed purely by id, so a local instance works.
                    runLogged("delete widget ids") {
                        val host = android.appwidget.AppWidgetHost(
                            applicationContext, SupernovaWidgetHost.HOST_ID
                        )
                        widgetIds.forEach(host::deleteAppWidgetId)
                    }
                    Toast.makeText(this@SettingsActivity, R.string.reset_done, Toast.LENGTH_SHORT).show()
                }
                .onFailure {
                    Toast.makeText(
                        this@SettingsActivity,
                        getString(R.string.reset_failed, it.reason(this@SettingsActivity)),
                        Toast.LENGTH_LONG
                    ).show()
                }
        }
    }

    // ProcessPhoenix-style restart: schedule the launcher's MAIN/HOME intent
    // a beat from now, then hard-exit the process. recreate() only rebuilds
    // one activity; a real restart needs a fresh process.
    // It closes Settings and the home screen at once: asked first.
    private fun confirmRestart() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.restart_launcher_q)
            .setMessage(R.string.restart_launcher_message)
            .setPositiveButton(R.string.restart) { _, _ -> restartLauncher() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun restartLauncher() {
        runLogged("restart launcher") {
            val intent = Intent(this, LauncherActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            val pending = android.app.PendingIntent.getActivity(
                applicationContext,
                0,
                intent,
                android.app.PendingIntent.FLAG_CANCEL_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
            getSystemService(android.app.AlarmManager::class.java)?.set(
                android.app.AlarmManager.RTC,
                System.currentTimeMillis() + 100,
                pending
            )
            finishAffinity()
            Runtime.getRuntime().exit(0)
        }
    }

    // Multi-select mirroring the hidden-apps picker. An empty stored set means
    // The Test notification badge. The badge only shows with notification
    // access, so that is asked for first, as switching badges on does.
    private fun postTestBadge() {
        if (!SupernovaNotificationListener.isEnabled(this)) {
            com.supernova.launcher.ui.PermissionPrompts
                .explainNotificationAccess(this, R.string.notification_access_badges)
            return
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requestPostNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        val posted = com.supernova.launcher.notification.BadgeTestNotification.post(this)
        // What the listener makes of every app's notifications, once the
        // test has landed: the crash log is all a "only the test badges"
        // report (#344) has to go on.
        if (posted) {
            val app = applicationContext
            window.decorView.postDelayed({
                SupernovaNotificationListener.reportNow(app) { Diagnostics.note("badge test", it) }
            }, BADGE_REPORT_DELAY_MS)
        }
        if (!posted) Toast.makeText(this, R.string.badge_test_blocked, Toast.LENGTH_LONG).show()
    }

    // "badge everything", so the dialog opens fully checked and re-checking
    // every app normalizes back to empty (keeping new installs badged).
    // Nebula: private apps aren't listed (AppLock), and keep what they had.
    private fun showBadgedAppsPicker() {
        val apps = viewModel.appsForPicking()
        if (apps.isEmpty()) return
        val every = viewModel.state.value.apps.map(viewModel::hiddenKey).toSet()
        val stored = viewModel.state.value.prefs.badgeApps
        val selected = (if (stored.isEmpty()) every else stored).toMutableSet()
        showAppChecklist(
            title = getString(R.string.badged_apps),
            apps = apps,
            checked = { viewModel.hiddenKey(it) in selected },
            onSave = { changes ->
                changes.forEach { (app, isChecked) ->
                    if (isChecked) selected.add(viewModel.hiddenKey(app)) else selected.remove(viewModel.hiddenKey(app))
                }
                viewModel.set(Pref.badgeApps, com.supernova.launcher.ui.BadgedApps.stored(selected, every))
            }
        )
    }

    private fun pickSheet(title: CharSequence, labels: List<CharSequence>) = com.supernova.launcher.ui.PickSheet(
        com.supernova.launcher.ui.PickerLook.of(this, viewModel.state.value.prefs), title, labels
    )

    // Multi-select over the whole chip set; the stored order follows the enum,
    // which is the order the row draws them in.
    private fun showSearchChipsEditor() {
        val all = com.supernova.launcher.search.SearchChip.entries
        val selected = com.supernova.launcher.search.SearchChip
            .decode(viewModel.state.value.prefs.searchChips)
        val checked = BooleanArray(all.size) { all[it] in selected }

        val names = all.map { getString(EnumLabels.of(it)) }
        pickSheet(getString(R.string.search_with_sites), names).many(checked) { ticks ->
            viewModel.set(
                Pref.searchChips,
                com.supernova.launcher.search.SearchChip.encode(all.filterIndexed { index, _ -> ticks[index] })
            )
        }
    }

    // The app pickers: search, ticked apps first, and nothing applied until
    // Save, which hands over only the ticks that changed.
    private fun showAppChecklist(
        title: CharSequence,
        apps: List<LaunchableApp>,
        checked: (LaunchableApp) -> Boolean,
        onSave: (Map<LaunchableApp, Boolean>) -> Unit
    ) {
        val states = apps.map(checked).toBooleanArray()
        val checklist = com.supernova.launcher.ui.AppChecklist(
            com.supernova.launcher.ui.PickerLook.of(this, viewModel.state.value.prefs),
            apps, states.copyOf(), viewModel.appCatalog()::iconFor, LaunchableApp::label
        )
        checklist.show(title) { ticks ->
            val changes = apps.indices.filter { ticks[it] != states[it] }.associate { apps[it] to ticks[it] }
            if (changes.isNotEmpty()) onSave(changes)
        }
    }

    // Nebula: an app picker tapped before the app list has come opens as
    // it comes, rather than doing nothing; a second tap meanwhile waits
    // with the first.
    private var appsWait: kotlinx.coroutines.Job? = null

    private fun afterAppsLoad(open: () -> Unit) {
        if (viewModel.state.value.apps.isNotEmpty()) {
            open()
        } else if (appsWait?.isActive != true) {
            appsWait = lifecycleScope.launch {
                viewModel.state.first { it.apps.isNotEmpty() }
                open()
            }
        }
    }

    // Nebula: a tick applies at once, with Undo, as Choose private apps.
    private fun showHiddenAppsPicker() = com.supernova.launcher.ui.HiddenAppsPicker.show(this, viewModel)

    // The picker shows what a pack looks like rather than only naming
    // it - a pack's name says nothing about its icons. Each row samples a few
    // drawables from the pack itself; the sampling is off the main thread
    // because it opens another app's resources, and the row draws as soon as
    // its own sample lands rather than waiting for every pack.
    // A settings choice opens as a menu under the row you tapped, not as
    // a dialog in the middle of a dimmed screen. Every choice picker on this
    // screen goes through here so they all behave that way. Without a live
    // anchor - a picker reached from inside a dialog, or one whose row has
    // scrolled off - it falls back to the dialog this used to be, because a
    // popup would open behind that dialog's window.
    // How a choice menu opens beyond its options: from a row inside a dialog,
    // and with a colour dot per option.
    private class MenuExtras(val inDialog: Pair<View, Float>? = null, val swatches: List<Int?>? = null)

    private fun showChoice(
        title: CharSequence?,
        labels: List<CharSequence>,
        selected: Int,
        // inDialog: a row inside a dialog, and where it was pressed in the
        // dialog's window (hung off the settings row under the dialog, the
        // menu opened behind it); swatches: a colour dot per option.
        extras: MenuExtras = MenuExtras(),
        onPick: (Int) -> Unit
    ) {
        val inDialog = extras.inDialog
        val anchor = inDialog?.first ?: menuAnchor?.takeIf { it.isAttachedToWindow && it.isShown }
        if (anchor == null) {
            // The title earns its place only here: a menu hanging off a row
            // is already labelled by the row.
            pickSheet(title ?: "", labels).one(selected, onPick = onPick)
            return
        }
        ChoiceMenu.show(
            anchor = anchor,
            touchX = inDialog?.second ?: menuTouchX,
            // Nebula: the pages' own colours. The popup menu's are picked to be
            // read on the wallpaper: white text on thin white glass, say.
            surface = com.supernova.launcher.ui.PickerLook.of(this, viewModel.state.value.prefs).menu,
            labels = labels,
            selected = selected,
            speed = Animations.factor(viewModel.state.value.prefs),
            alignToAnchorEnd = true,
            swatches = extras.swatches,
            onPick = onPick
        )
    }

    // Most pickers hold their options as an Array<String>, and name themselves
    // with a string resource, because that is what the dialog API this
    // replaced took. Both spellings pass straight through rather than being
    // converted at every call site.
    private fun showChoice(
        @androidx.annotation.StringRes title: Int,
        labels: List<CharSequence>,
        selected: Int,
        onPick: (Int) -> Unit
    ) = showChoice(getString(title), labels, selected, onPick = onPick)

    private fun showChoice(
        @androidx.annotation.StringRes title: Int,
        labels: Array<String>,
        selected: Int,
        onPick: (Int) -> Unit
    ) = showChoice(getString(title), labels.toList(), selected, onPick = onPick)

    private fun showChoice(
        title: CharSequence,
        labels: Array<String>,
        selected: Int,
        onPick: (Int) -> Unit
    ) = showChoice(title, labels.toList(), selected, onPick = onPick)

    // Nebula: a list at its top stays there, or the card would come in over it,
    // out of sight.
    private fun whatsNewChanged() {
        val atTop = !binding.settingsRecycler.canScrollVertically(-1)
        adapter.updatePrefs(viewModel.state.value.prefs)
        if (atTop) binding.settingsRecycler.scrollToPosition(0)
    }

    // Nebula: a page (WhatsNewSheet), and read, so the card goes.
    private fun showWhatsNew() {
        whatsNewCard.seen()
        com.supernova.launcher.ui.settings.WhatsNewSheet(this, viewModel.state.value.prefs).show()
    }

    private fun showIconPackPicker() {
        lifecycleScope.launch {
            val packs = viewModel.availableIconPacks()
            if (packs.isEmpty()) {
                Toast.makeText(this@SettingsActivity, R.string.icon_pack_none_installed, Toast.LENGTH_SHORT).show()
                return@launch
            }
            val packages = listOf("") + packs.map { it.packageName }
            val labels = listOf(getString(R.string.icon_pack_system)) + packs.map { it.label }
            val current = packages.indexOf(viewModel.state.value.prefs.iconPack).coerceAtLeast(0)

            val colors = com.supernova.launcher.ui.SettingsContext.of(
                this@SettingsActivity, viewModel.state.value.prefs
            )
            val sheetBinding = SheetIconPackBinding.inflate(android.view.LayoutInflater.from(colors))
            val sheet = com.supernova.launcher.ui.Sheets.open(colors)
            val list = sheetBinding.packList
            list.layoutManager = LinearLayoutManager(this@SettingsActivity)
            list.addItemDecoration(PackDividers(getColor(R.color.settingsDivider)))
            list.adapter = IconPackChoiceAdapter(packages, labels, current) { chosen ->
                viewModel.set(Pref.iconPack, chosen)
                sheet.dismiss()
            }
            sheet.setContentView(sheetBinding.root)
            sheet.show()
            list.scrollToPosition(current)
        }
    }

    // Hairlines between the pack rows, from the text's 24dp inset to the edge.
    private inner class PackDividers(color: Int) : androidx.recyclerview.widget.RecyclerView.ItemDecoration() {
        private val paint = android.graphics.Paint().apply { this.color = color }
        private val start = dp(PACK_TEXT_START_DP).toFloat()

        override fun onDraw(
            canvas: android.graphics.Canvas,
            parent: androidx.recyclerview.widget.RecyclerView,
            state: androidx.recyclerview.widget.RecyclerView.State
        ) {
            for (i in 0 until parent.childCount) {
                val child = parent.getChildAt(i)
                if (parent.getChildAdapterPosition(child) == 0) continue
                val top = child.top + child.translationY
                canvas.drawRect(start, top, child.right.toFloat(), top + 1f, paint)
            }
        }
    }

    // Rows are (package, label) pairs with "" first for the system default.
    private inner class IconPackChoiceAdapter(
        private val packages: List<String>,
        private val labels: List<String>,
        private val selected: Int,
        private val onPick: (String) -> Unit
    ) : androidx.recyclerview.widget.RecyclerView.Adapter<IconPackChoiceAdapter.Holder>() {

        // package -> the drawables sampled for its preview strip, so scrolling
        // back to a row doesn't re-open the pack's resources.
        private val samples = mutableMapOf<String, List<android.graphics.drawable.Drawable>>()

        inner class Holder(val binding: ItemIconPackChoiceBinding) :
            androidx.recyclerview.widget.RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): Holder =
            Holder(ItemIconPackChoiceBinding.inflate(android.view.LayoutInflater.from(parent.context), parent, false))

        override fun getItemCount(): Int = packages.size

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val packPackage = packages[position]
            holder.binding.packLabel.text = labels[position]
            val chosen = position == selected
            holder.binding.packSelected.visibility = if (chosen) View.VISIBLE else View.INVISIBLE
            holder.binding.root.isSelected = chosen
            // The current pack wears the accent's faint wash.
            holder.binding.root.background = if (chosen) {
                val accent = com.google.android.material.color.MaterialColors.getColor(
                    holder.binding.root, androidx.appcompat.R.attr.colorAccent
                )
                androidx.core.graphics.ColorUtils.setAlphaComponent(accent, PACK_TINT).toDrawable()
            } else {
                null
            }
            holder.binding.root.setOnClickListener { onPick(packPackage) }

            val strip = holder.binding.packPreview
            strip.removeAllViews()
            // The system row has no pack to sample from.
            if (packPackage.isEmpty()) {
                strip.visibility = View.GONE
                return
            }
            samples[packPackage]?.let {
                fillPreview(strip, it)
                return
            }
            strip.visibility = View.GONE
            lifecycleScope.launch {
                val drawables = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                    val names = viewModel.packDrawableNames(packPackage)
                    // Spread the sample across the pack instead of taking the
                    // first few: the list is alphabetical, so the front of it
                    // is whatever the pack named with digits and symbols -
                    // never a fair picture of the set.
                    val step = maxOf(1, names.size / PREVIEW_ICONS)
                    names.asSequence()
                        .filterIndexed { index, _ -> index % step == 0 }
                        .mapNotNull { viewModel.appCatalog().packDrawable(packPackage, it) }
                        .take(PREVIEW_ICONS)
                        .toList()
                }
                samples[packPackage] = drawables
                // The row may have been recycled onto another pack by now.
                if (holder.bindingAdapterPosition == position) fillPreview(strip, drawables)
            }
        }

        private fun fillPreview(
            strip: android.widget.LinearLayout,
            drawables: List<android.graphics.drawable.Drawable>
        ) {
            strip.removeAllViews()
            if (drawables.isEmpty()) {
                strip.visibility = View.GONE
                return
            }
            strip.visibility = View.VISIBLE
            val size = dp(PACK_PREVIEW_ICON_DP)
            val gap = (8 * resources.displayMetrics.density).toInt()
            drawables.forEach { drawable ->
                strip.addView(
                    android.widget.ImageView(this@SettingsActivity).apply {
                        setImageDrawable(drawable)
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    },
                    android.widget.LinearLayout.LayoutParams(size, size).apply { marginEnd = gap }
                )
            }
        }
    }

    // Popup menu row configuration: two checkbox groups (Home / Drawer), one
    // per optional row. OK commits both prefs; decode/encode round-trips the
    // "" = defaults convention via the NONE token.
    private fun showPopupRowsDialog() {
        val prefs = viewModel.state.value.prefs
        val homeSelected = com.supernova.launcher.ui.PopupRows
            .decode(prefs.popupItemsHome, com.supernova.launcher.ui.PopupRows.homeDefaults)
            .toMutableSet()
        val drawerSelected = com.supernova.launcher.ui.PopupRows
            .decode(prefs.popupItemsDrawer, com.supernova.launcher.ui.PopupRows.drawerDefaults)
            .toMutableSet()

        val density = resources.displayMetrics.density
        fun dpPx(value: Int) = (value * density).toInt()
        val column = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(dpPx(20), dpPx(8), dpPx(20), dpPx(8))
        }

        fun header(titleRes: Int) {
            column.addView(android.widget.TextView(this).apply {
                text = getString(titleRes)
                setTextColor(com.supernova.launcher.ui.theme.CustomAccent.of(column))
                textSizeOf(R.dimen.text_secondary)
                setPadding(0, dpPx(12), 0, dpPx(4))
            })
        }

        fun checkboxes(
            choices: List<com.supernova.launcher.ui.PopupExtraRow>,
            selected: MutableSet<com.supernova.launcher.ui.PopupExtraRow>
        ) {
            com.supernova.launcher.ui.PopupRows.offered(choices).forEach { row ->
                column.addView(android.widget.CheckBox(this).apply {
                    text = getString(EnumLabels.of(row))
                    // The box drawable has no inset of its own.
                    setPaddingRelative(dpPx(12), paddingTop, paddingEnd, paddingBottom)
                    isChecked = row in selected
                    setOnCheckedChangeListener { _, checked ->
                        if (checked) selected.add(row) else selected.remove(row)
                    }
                })
            }
        }

        // Nebula: only the rows that can be left out are listed; the rest are not missing.
        column.addView(android.widget.TextView(this).apply {
            setText(R.string.popup_items_note)
            setTextColor(getColor(R.color.textSecondary))
            textSizeOf(R.dimen.text_secondary)
        })
        header(R.string.settings_section_home)
        checkboxes(com.supernova.launcher.ui.PopupRows.homeChoices, homeSelected)
        header(R.string.settings_section_drawer)
        checkboxes(com.supernova.launcher.ui.PopupRows.drawerChoices, drawerSelected)

        val scroll = android.widget.ScrollView(this).apply { addView(column) }

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.popup_menu_rows)
            .setView(scroll)
            .setPositiveButton(R.string.save) { _, _ ->
                viewModel.set(Pref.popupItemsHome, com.supernova.launcher.ui.PopupRows.encode(homeSelected))
                viewModel.set(Pref.popupItemsDrawer, com.supernova.launcher.ui.PopupRows.encode(drawerSelected))
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    companion object {
        // Nebula: openGroups' entry for the results found by description.
        private const val MENTIONS = -1

        // Nebula: the accent, text and Settings colors the last recreate
        // was for (recreateForAccent), kept across it; null once a page
        // wears what its prefs ask for.
        private var recreatedFor: Triple<Int, Int?, String>? = null

        private const val DISABLED_ALPHA = 0.38f
        // The drawer grid preview at Auto: portrait rows and columns, and the
        // landscape box's short and long side.
        private const val AUTO_PREVIEW_ROWS = 6
        private const val AUTO_PREVIEW_COLS = 4
        private const val AUTO_PREVIEW_SHORT = 3
        private const val AUTO_PREVIEW_LONG = 7
        private const val BADGE_REPORT_DELAY_MS = 2000L

        // Lines a tick box up with the dialog message's 24dp text edge.
        private const val TICK_LIST_SIDE_DP = 18
        private const val TICK_LIST_GAP_DP = 8
        private const val TICK_ROW_MIN_DP = 48
        private const val BUTTON_BAR_EXTRA_DP = 12

        private const val STATE_TAB = "settings_tab"

        // Grouped pages' cards on a styled Settings surface: how far toward
        // white they are lifted from it, light or dark.
        private const val OPAQUE = 0xFF000000.toInt()
        private const val HALF = 0.5
        // The icon pack sheet: its rows' text inset, the preview icons, and
        // the current pack's accent wash.
        private const val PACK_TEXT_START_DP = 24
        private const val PACK_PREVIEW_ICON_DP = 28
        private const val PACK_TINT = 0x1A

        // The icon shape sheet's tiles: their corners, and the current one's
        // accent wash, light or dark.
        private const val SHAPE_TILE_CORNER_DP = 18
        private const val SHAPE_TINT_LIGHT = 0x1F
        private const val SHAPE_TINT_DARK = 0x33

        // The folder icon dialog's live preview, on its 128dp card.
        private const val FOLDER_PREVIEW_DP = 80


        private const val STATE_SECTION = "settings_section"
        private const val STATE_GROUP = "settings_group"
        private const val STATE_FOLDER = "settings_folder"
        private const val STATE_PLACES = "settings_places"
        private const val STATE_TRAIL = "settings_trail"
        private const val STATE_SEARCH = "settings_search"
        private const val STATE_THEME_FROM_ROW = "settings_theme_from_row"
        private const val STATE_OPEN_ACCORDIONS = "settings_open_accordions"
        private const val UI_STATE_PREFS = com.supernova.launcher.ui.settings.OffSwitch.UI_STATE_PREFS
        private const val STATE_PREVIEW_KEPT = "settings_preview_kept"
        private const val STATE_PENDING_PICK = "settings_pending_pick"
        private const val RETIRED_PINNED_PREVIEWS = "pinned_previews"

        // How many of a pack's drawables the icon pack picker samples per row.
        // Enough to read the pack's style, few enough that the strip fits a
        // narrow phone without scrolling.
        private const val PREVIEW_ICONS = 5

        // Corner radius stepper increment in the custom shape editor.
        private const val RADIUS_STEP = 1

        // A permission refusal quicker than this never showed a dialog.
        private const val NO_DIALOG_MS = 400L
        // Rows the root list shows under its header on a phone: one of
        // these needs no scroll to come back to.
        private const val ROOT_ROWS_IN_VIEW = 8

        // Deep link from the global search overlay's settings results.
        // The home search bar's "Search bar settings" row opens the bar's
        // own page, not just the Search page that leads to it.
        const val EXTRA_OPEN_SEARCH_BAR = "extra_open_search_bar"
        const val EXTRA_SECTION_TITLE_RES = "extra_section_title_res"
        const val EXTRA_HIGHLIGHT_TITLE_RES = "extra_highlight_title_res"
        private const val SHOW_ROW = "show_row"
        const val EXTRA_DRAWER_GROUP = "extra_drawer_group"

        // Nebula (F2): one folder's Folders page (FolderTarget.key).
        const val EXTRA_FOLDER = "extra_folder"

        // Nebula: one widget's page (WidgetTarget.key), from its Style row.
        const val EXTRA_WIDGET = "extra_widget"

        // Widest the settings content column grows in landscape, as a
        // multiple of the display's short edge - the width it has in
        // portrait, plus enough slack to use some of the extra room.
    }
}
