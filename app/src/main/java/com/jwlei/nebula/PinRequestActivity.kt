package com.jwlei.nebula

import android.appwidget.AppWidgetHost
import com.jwlei.nebula.ui.outlinedDialog
import com.jwlei.nebula.ui.PillToast
import com.jwlei.nebula.ui.theme.AccentTheme
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.LauncherApps.PinItemRequest
import android.content.pm.ShortcutInfo
import android.os.Bundle
import android.os.Process
import android.os.UserManager
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.jwlei.nebula.widget.NebulaWidgetHost
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerShortcut
import com.jwlei.nebula.data.DrawerShortcuts
import com.jwlei.nebula.data.PinPlacement
import com.jwlei.nebula.data.WidgetIdSources
import com.jwlei.nebula.data.withShortcut
import com.jwlei.nebula.ui.OutsideIntent
import com.jwlei.nebula.ui.PendingStarts
import com.jwlei.nebula.ui.PinAnswer
import com.jwlei.nebula.ui.WidgetPickerGroups
import com.jwlei.nebula.widget.HeldWidgetIds
import com.jwlei.nebula.widget.WidgetFeatures
import com.jwlei.nebula.widget.WidgetSizing
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

// Handles "add to home screen" requests from other apps. The system routes
// these here only while Nebula is the default launcher.
// Nebula: many small functions, each one step of adding a shortcut or a widget.
@Suppress("TooManyFunctions")
class PinRequestActivity : AppCompatActivity() {

    private val repository get() = appGraph.repository
    private val preferences get() = appGraph.preferences
    // The launcher's own host: a widget id allocated under any other would
    // never receive its updates in the launcher.
    private val widgetHost by lazy { AppWidgetHost(applicationContext, NebulaWidgetHost.HOST_ID) }

    // A widget waiting on the system's bind dialog or its own setup screen,
    // and the spans it will take. Kept across a recreate: the answer can come
    // back to a new instance of this screen.
    private var pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingSpanX = 2
    private var pendingSpanY = 2

    private val bindLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) setUpWidget() else dropWidget()
    }

    // Nebula: for a setup screen the system's own launch refused (setUpWidget).
    private val setupLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        onWidgetSetUp(result.resultCode)
    }

    // Nebula: none when another app started this with something else under
    // the request's key, which throws as Android reads it (OutsideIntent).
    private fun pinRequest(): PinItemRequest? =
        runCatching { getSystemService(LauncherApps::class.java)?.getPinItemRequest(intent) }.getOrNull()

    override fun onCreate(savedInstanceState: Bundle?) {
        OutsideIntent.unpack(intent)
        super.onCreate(savedInstanceState)
        // The accent overlay is what sets colorAccent, which the dialog's
        // colours resolve through: without it MaterialAlertDialogBuilder
        // found no theme colours and this screen crashed on open.
        val prefs = runBlocking { preferences.flow.first() }
        AccentTheme.apply(this, prefs)

        if (savedInstanceState != null) {
            pendingWidgetId = savedInstanceState.getInt(KEY_PENDING_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            pendingSpanX = savedInstanceState.getInt(KEY_SPAN_X, 2)
            pendingSpanY = savedInstanceState.getInt(KEY_SPAN_Y, 2)
            // The bind dialog's or the setup screen's answer is on its way.
            if (pendingWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                HeldWidgetIds.hold(pendingWidgetId)
                return
            }
        }

        val request = pinRequest()
        when (PinAnswer.to(request?.requestType, request?.isValid == true, prefs.home.desktopLocked)) {
            PinAnswer.ASK_SHORTCUT -> request?.let { confirmShortcut(it) }
            PinAnswer.ASK_WIDGET -> request?.let(::confirmWidget)
            PinAnswer.LOCKED -> giveUp(R.string.desktop_locked_toast)
            PinAnswer.NONE -> finish()
        }
    }

    // Nebula: closed for good with a widget still on its way (another app's
    // request takes this screen's place): its id goes back.
    override fun onDestroy() {
        if (isFinishing) releasePending()
        super.onDestroy()
    }

    // Nebula: on the home screen or in the drawer's list, locked or not
    // (PinAnswer).
    private fun confirmShortcut(request: PinItemRequest) {
        val shortcut = request.shortcutInfo
        if (shortcut == null) {
            finish()
            return
        }
        val label = (shortcut.shortLabel ?: shortcut.longLabel ?: shortcut.`package`).toString()
        outlinedDialog(this)
            .setTitle(getString(R.string.pin_shortcut_where, label))
            .setNegativeButton(R.string.cancel) { _, _ -> finish() }
            .setPositiveButton(R.string.add_to_home_short) { _, _ -> accept(request) { addToHome(shortcut, label) } }
            .setNeutralButton(R.string.settings_section_drawer) { _, _ ->
                accept(request) { addToDrawer(shortcut, label) }
            }
            .setOnCancelListener { finish() }
            .show()
    }

    // Accepting pins the shortcut to this launcher, which can then start it.
    private fun accept(request: PinItemRequest, add: suspend () -> Unit) {
        if (request.accept()) lifecycleScope.launch { add() } else giveUp(R.string.shortcut_unusable)
    }

    private suspend fun addToDrawer(shortcut: ShortcutInfo, label: String) {
        val added = DrawerShortcut(
            serialOf(shortcut), shortcut.`package`, shortcut.id, label, System.currentTimeMillis()
        )
        val private = getSystemService(LauncherApps::class.java)
            ?.let { WidgetPickerGroups.isPrivateSpace(it, shortcut.userHandle) } == true
        val entry = DrawerShortcuts.entry(added)
            .copy(privateSpace = private, work = !private && shortcut.userHandle != Process.myUserHandle())
        withContext(NonCancellable) {
            // Added again, it stays where it was put.
            val known = DrawerExtras.of(preferences.snapshot()).shortcuts.any(added::isSameAs)
            preferences.updateDrawerExtras { it.withShortcut(added) }
            if (!known) preferences.placeNewShortcut(entry)
        }
        say(getString(R.string.added_to_drawer))
        finish()
    }

    // A work app's shortcut opens in the work profile; saved as personal it
    // failed to.
    private fun serialOf(shortcut: ShortcutInfo): Long =
        getSystemService(UserManager::class.java)?.getSerialNumberForUser(shortcut.userHandle) ?: 0L

    private suspend fun addToHome(shortcut: ShortcutInfo, label: String) {
        // The shortcut's own picture (a contact's photo, say), as the
        // create-shortcut path keeps it; without it the icon fell back to
        // the app's.
        val icon = runCatching {
            getSystemService(LauncherApps::class.java)
                ?.getShortcutIconDrawable(shortcut, resources.displayMetrics.densityDpi)
        }.getOrNull()
        val placement = findPlacement(spanX = 1, spanY = 1)
        if (placement == null) {
            giveUp(R.string.no_room_anywhere)
            return
        }
        repository.addShortcutToWorkspace(
            app = com.jwlei.nebula.data.LaunchableApp(
                packageName = shortcut.`package`,
                className = shortcut.activity?.className.orEmpty(),
                label = label,
                userSerial = serialOf(shortcut)
            ),
            shortcutId = shortcut.id,
            label = label,
            page = placement.page,
            cellX = placement.cellX,
            cellY = placement.cellY,
            cols = placement.cols,
            rows = placement.rows,
            iconBase64 = icon?.let { com.jwlei.nebula.data.GalleryIconCodec.encode(it) },
            // The cell is free by the items' real positions. A merge goes by
            // stored cells, stale on a free-form icon, and folded the new
            // icon into a folder.
            mergeFolders = false
        )
        say(getString(R.string.added_to_page, placement.page + 1))
        finish()
    }

    private fun confirmWidget(request: PinItemRequest) {
        val info = request.getAppWidgetProviderInfo(this)
        if (info == null || !allowed(info)) {
            giveUp(R.string.widget_bind_failed)
            return
        }
        val label = info.loadLabel(packageManager).orEmpty().ifBlank { getString(R.string.widget) }

        outlinedDialog(this)
            .setTitle(getString(R.string.pin_widget_title, label))
            .setPositiveButton(R.string.add_to_home) { _, _ -> lifecycleScope.launch { bindWidget(request, info) } }
            .setNegativeButton(R.string.cancel) { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .show()
    }

    // Nebula: what the widget picker could offer too. A work app's widget only
    // where the work profile's admin lets its widgets out, or Android refuses
    // it after the user said yes; the private space's never.
    private fun allowed(info: AppWidgetProviderInfo): Boolean {
        val launcherApps = getSystemService(LauncherApps::class.java)
        val installed = runCatching {
            AppWidgetManager.getInstance(this).getInstalledProvidersForProfile(info.profile)
        }.getOrDefault(emptyList())
        return installed.any { it.provider == info.provider } &&
            (launcherApps == null || !WidgetPickerGroups.isPrivateSpace(launcherApps, info.profile))
    }

    // Bind, set up, then accept and place. Accepting only hands the id back to
    // the app that asked; the widget is only live once bound to its provider.
    // Binding needs the user's say-so once per launcher, through the system's
    // dialog, unless it was given before.
    private suspend fun bindWidget(request: PinItemRequest, info: AppWidgetProviderInfo) {
        // Nebula: with the grid of the screen whose layout shows: placed by
        // the main grid, a pin refitted a screen that has its own.
        val prefs = com.jwlei.nebula.modes.ScreenLayouts.onScreen(
            preferences.flow.first(), repository.modelFlow.first().screen
        )
        val (cellWidth, cellHeight) = estimatedCellSizePx(
            prefs.home.gridCols, prefs.home.gridRows, prefs.home.desktopPaddingH,
            prefs.home.desktopPaddingV + com.jwlei.nebula.ui.GridRoom.pageBottom(prefs)
        )
        val (spanX, spanY) = WidgetSizing.defaultSpans(
            this, info, cellWidth, cellHeight, prefs.home.gridCols, prefs.home.gridRows
        )
        // Nebula: asked before an id is given out, as for a picked widget.
        if (!request.isValid || findPlacement(spanX, spanY) == null) {
            giveUp(if (request.isValid) R.string.no_room_anywhere else R.string.widget_bind_failed)
            return
        }
        // Nebula: never one the layout has already (WidgetIdSources.newId).
        val held = WidgetIdSources.referenced(repository.modelFlow.first(), preferences.flow.first())
        val widgetId = WidgetIdSources.newId(held, widgetHost::allocateAppWidgetId, widgetHost::deleteAppWidgetId)
        HeldWidgetIds.hold(widgetId)
        pendingWidgetId = widgetId
        pendingSpanX = spanX
        pendingSpanY = spanY
        // Nebula: a new id has no look of its own yet (KeptLooks).
        com.jwlei.nebula.widget.KeptLooks.forget(this, listOf(widgetId))
        val options = WidgetSizing.initialBindOptions(spanX, spanY, cellWidth, cellHeight, resources.displayMetrics.density)
        val bound = runCatching {
            AppWidgetManager.getInstance(this).bindAppWidgetIdIfAllowed(widgetId, info.profile, info.provider, options)
        }.getOrDefault(false)
        if (bound) {
            setUpWidget()
            return
        }
        val launched = runCatching {
            bindLauncher.launch(
                Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
                }
            )
        }.isSuccess
        if (!launched) dropWidget(R.string.widget_bind_failed)
    }

    // Nebula: the widget's own setup screen where it has one it needs, as for
    // a picked widget (WidgetController.proceedToConfigure): through the host,
    // which opens one that isn't exported too, else directly.
    private fun setUpWidget() {
        val widgetId = pendingWidgetId
        val info = AppWidgetManager.getInstance(this).getAppWidgetInfo(widgetId)
        if (info == null || !WidgetFeatures.needsSetup(info)) {
            placeWidget(info)
            return
        }
        val opened = runCatching {
            widgetHost.startAppWidgetConfigureActivityForResult(
                this, widgetId, 0, REQUEST_SET_UP_WIDGET, PendingStarts.options()
            )
        }.isSuccess || runCatching {
            setupLauncher.launch(
                Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
                    .setComponent(info.configure)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            )
        }.isSuccess
        if (!opened) dropWidget(R.string.widget_configure_failed)
    }

    // The host's launch of a setup screen answers here (its API predates
    // the result contracts).
    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_SET_UP_WIDGET) onWidgetSetUp(resultCode)
    }

    private fun onWidgetSetUp(resultCode: Int) {
        if (resultCode == RESULT_OK) {
            placeWidget(AppWidgetManager.getInstance(this).getAppWidgetInfo(pendingWidgetId))
        } else {
            dropWidget()
        }
    }

    // Accepted here only, once the widget is bound and set up and has a
    // place. Carried through when this screen is recreated meanwhile: an
    // accepted widget that never reached the page was gone.
    private fun placeWidget(info: AppWidgetProviderInfo?) {
        lifecycleScope.launch {
            withContext(NonCancellable) {
                val placement = findPlacement(pendingSpanX, pendingSpanY)
                when {
                    // Closed meanwhile, its id given back.
                    pendingWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID -> finish()
                    info == null -> dropWidget(R.string.widget_bind_failed)
                    placement == null -> dropWidget(R.string.no_room_anywhere)
                    !accepted(pendingWidgetId) -> dropWidget(R.string.widget_bind_failed)
                    else -> addAcceptedWidget(info, placement)
                }
            }
        }
    }

    private fun accepted(widgetId: Int): Boolean {
        val request = pinRequest()?.takeIf { it.isValid } ?: return false
        val extras = Bundle().apply { putInt(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId) }
        return runLogged("accept pin request") { request.accept(extras) }.getOrDefault(false)
    }

    private suspend fun addAcceptedWidget(info: AppWidgetProviderInfo, placement: Placement) {
        val widgetId = pendingWidgetId
        // The page's from here on, whatever becomes of this screen.
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        // A work app's widget keeps its profile, for a restore to find it by.
        val serial = info.profile?.let { getSystemService(UserManager::class.java)?.getSerialNumberForUser(it) } ?: 0L
        repository.addWidget(
            page = placement.page,
            cellX = placement.cellX,
            cellY = placement.cellY,
            cols = placement.cols,
            rows = placement.rows,
            appWidgetId = widgetId,
            provider = info.provider?.flattenToString().orEmpty(),
            label = info.loadLabel(packageManager).orEmpty().ifBlank { getString(R.string.widget) },
            spanX = pendingSpanX,
            spanY = pendingSpanY,
            userSerial = serial
        )
        say(getString(R.string.added_to_page, placement.page + 1))
        finish()
    }

    // Nebula: the add ended without the widget: its id goes back to Android,
    // with a word on why unless the user called it off.
    private fun dropWidget(why: Int? = null) {
        releasePending()
        if (why == null) finish() else giveUp(why)
    }

    private fun releasePending() {
        val widgetId = pendingWidgetId
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        widgetHost.deleteAppWidgetId(widgetId)
        HeldWidgetIds.release(widgetId)
    }

    private fun giveUp(why: Int) {
        say(getString(why))
        finish()
    }

    // Where the item went, or why nothing did, as the launcher's own adds
    // say it; the app context, as this screen is finishing.
    private fun say(text: String) {
        PillToast.makeText(applicationContext, text, android.widget.Toast.LENGTH_SHORT).show()
    }

    // This screen has no workspace to measure, so a cell is estimated from
    // the window: the grid across the width, and down the part of the
    // height the pages get (the status bar, dock and search bar take the
    // rest). Only the choice of spans rests on it.
    private fun estimatedCellSizePx(cols: Int, rows: Int, paddingHDp: Int, endsDp: Int): Pair<Int, Int> {
        val metrics = resources.displayMetrics
        val width = metrics.widthPixels - 2 * paddingHDp * metrics.density
        val height = metrics.heightPixels * PAGE_HEIGHT_SHARE - endsDp * metrics.density
        return (width / cols.coerceAtLeast(1)).toInt().coerceAtLeast(1) to
            (height / rows.coerceAtLeast(1)).toInt().coerceAtLeast(1)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_PENDING_ID, pendingWidgetId)
        outState.putInt(KEY_SPAN_X, pendingSpanX)
        outState.putInt(KEY_SPAN_Y, pendingSpanY)
    }

    private data class Placement(val page: Int, val cellX: Int, val cellY: Int, val cols: Int, val rows: Int)

    // Where it goes on the screen whose layout shows (PinPlacement); null when
    // there is no room anywhere. The repository relocates again as a backstop
    // if things moved.
    private suspend fun findPlacement(spanX: Int, spanY: Int): Placement? {
        val model = repository.modelFlow.first()
        val prefs = com.jwlei.nebula.modes.ScreenLayouts.onScreen(preferences.flow.first(), model.screen)
        val spot = PinPlacement.find(model, spanX, spanY, prefs.home.gridCols, prefs.home.gridRows) ?: return null
        return Placement(spot.page, spot.cellX, spot.cellY, prefs.home.gridCols, prefs.home.gridRows)
    }

    private companion object {
        const val KEY_PENDING_ID = "pending_widget_id"
        const val KEY_SPAN_X = "pending_span_x"
        const val KEY_SPAN_Y = "pending_span_y"
        const val REQUEST_SET_UP_WIDGET = 1
        const val PAGE_HEIGHT_SHARE = 0.72f
    }
}
