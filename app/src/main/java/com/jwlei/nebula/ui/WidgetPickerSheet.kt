package com.jwlei.nebula.ui

import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.jwlei.nebula.R
import com.jwlei.nebula.databinding.SheetWidgetPickerBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.os.Build

// The standalone add-widget sheet (the popup menu's per-app "Widgets" row).
// The home edit mode hosts the same adapter in an in-activity sheet.
object WidgetPickerSheet {

    @Suppress("LongParameterList")
    fun show(
        activity: AppCompatActivity,
        cellWidthPx: Int,
        cellHeightPx: Int,
        cols: Int,
        rows: Int,
        // Non-null narrows the sheet to one app (the popup-menu "Widgets"
        // row); the empty state then means "this app has none".
        filterPackage: String? = null,
        // Narrows the list further (Replace offers search widgets only).
        filter: ((AppWidgetProviderInfo) -> Boolean)? = null,
        // Current prefs, for the drawer surface color the sheet wears.
        prefs: com.jwlei.nebula.data.LauncherPrefs,
        onPicked: (AppWidgetProviderInfo) -> Unit,
        onPickShortcut: ((ShortcutTarget) -> Unit)? = null,
        // How the sheet draws its icons; the launcher's own customizations.
        icons: WidgetPickerIcons = WidgetPickerIcons(),
        // Nebula: non-null for a place that holds one widget (a stack, a
        // feed card): widgets alone, the launcher's own among them, of those
        // this lets through. No shortcuts.
        widgetsOnly: ((AppWidgetProviderInfo) -> Boolean)? = null
    ) {
        // The settings pages' colours on the sheet (Nebula: PickerLook), and
        // the dialog's nav bar painted to match so the sheet appears to run
        // under it.
        val look = PickerLook.of(activity, prefs)
        val surface = look.page
        val binding = SheetWidgetPickerBinding.inflate(LayoutInflater.from(readableContext(activity, surface)))
        val dialog = openSheet(activity)
        // Nebula: the list's height fitted to the window (SheetFit).
        binding.widgetPickerRecycler.layoutParams.height =
            SheetFit.listHeightPx(activity, binding.widgetPickerRecycler.layoutParams.height)
        dialog.setContentView(binding.root)
        (binding.root.background?.mutate() as? android.graphics.drawable.GradientDrawable)?.setColor(surface)
        dialog.window?.let { window ->
            // Contrast scrim control is Android 10+; Android 9 keeps its default.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
            }
            window.navigationBarColor = surface
        }

        val adapter = WidgetPickerAdapter(
            onPickWidget = { info ->
                dialog.dismiss()
                // Nebula: a private app's widget after its lock (PrivateWidgetPick).
                if (!PrivateWidgetPick.guard(activity, info) { onPicked(info) }) onPicked(info)
            },
            onPickShortcut = { target ->
                dialog.dismiss()
                onPickShortcut?.invoke(target)
            }
        )
        dress(binding, look, adapter)
        WidgetPickerTabs(binding.widgetPickerTabs, binding.widgetSearch, adapter, binding.widgetPickerRecycler)
            .paint(look)
        binding.widgetPickerRecycler.layoutManager = LinearLayoutManager(activity)
        binding.widgetPickerRecycler.adapter = adapter
        binding.widgetPickerRecycler.itemAnimator = null

        // A single-app picker has nothing to browse; hide search and start
        // expanded. The general picker is searchable and starts collapsed.
        val singleApp = filterPackage != null
        binding.widgetSearch.visibility = if (singleApp) View.GONE else View.VISIBLE
        binding.widgetSearch.doAfterTextChanged { adapter.filter(it?.toString().orEmpty()) }
        sayNoMatches(activity, binding, adapter)
        // Searching opens the sheet fully, above the keyboard.
        dialog.window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        binding.widgetSearch.setOnFocusChangeListener { _, focused ->
            if (focused) dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }

        activity.lifecycleScope.launch {
            // The launcher's own actions are not search widgets either. Its
            // row heads the list, so it shows at once while the apps load.
            val own = if (singleApp || filter != null) null
            else withContext(Dispatchers.Default) { WidgetPickerGroups.launcherGroup(
                activity, icons, WidgetPickerGroups.CellGrid(cellWidthPx, cellHeightPx, cols, rows), widgetsOnly
            ) }
            own?.let { adapter.submit(listOf(it), expandAll = false) }
            val groups = withContext(Dispatchers.Default) {
                listOfNotNull(own) + WidgetPickerGroups.build(
                    activity, cellWidthPx, cellHeightPx, cols, rows, filterPackage, filter ?: widgetsOnly, icons
                )
            }
            if (groups.isEmpty()) {
                binding.widgetPickerEmpty.visibility = View.VISIBLE
                binding.widgetSearch.visibility = View.GONE
            }
            adapter.submit(groups, expandAll = singleApp)
        }

        dialog.show()
    }

    // Nebula: open all the way, as every sheet (Sheets.open): part way up,
    // scrolling its list back up closed it (AddSheetBehavior).
    private fun openSheet(activity: AppCompatActivity) = BottomSheetDialog(activity).apply {
        behavior.state = BottomSheetBehavior.STATE_EXPANDED
        Sheets.watch(this)
    }

    // Nebula: the settings pages' colours.
    private fun dress(
        binding: SheetWidgetPickerBinding,
        look: PickerLook,
        adapter: WidgetPickerAdapter
    ) {
        binding.widgetPickerTitle.setTextColor(look.ink)
        binding.widgetPickerEmpty.setTextColor(look.muted)
        look.search(binding.widgetSearch)
        adapter.look = look
    }

    // A search that found nothing says so, in the line an empty picker uses.
    private fun sayNoMatches(
        activity: AppCompatActivity,
        binding: SheetWidgetPickerBinding,
        adapter: WidgetPickerAdapter
    ) {
        // Said as it shows: a search that emptied the list was only seen.
        StepperSpeech.live(binding.widgetPickerEmpty)
        adapter.onNoMatches = { none ->
            if (!adapter.isEmpty) {
                binding.widgetPickerEmpty.text = activity.getString(
                    R.string.widget_search_no_matches, binding.widgetSearch.text.toString().trim()
                )
                binding.widgetPickerEmpty.visibility = if (none) View.VISIBLE else View.GONE
            }
        }
    }

    // The picker wears a color of its own, but what its layouts read is the
    // theme's: a black one in light mode got dark grey text on black
    // (#498). Views made from this context take them from the day or the
    // night resources, whichever reads on the sheet's own color - the
    // choice the drawer's own text makes. The theme is applied afresh (not
    // the activity's own), so what layouts read through it comes from the
    // chosen resources too.
    fun readableContext(context: Context, surface: Int): Context {
        val dark = com.jwlei.nebula.ui.theme.Styles.DARK_TEXT
        val night = com.jwlei.nebula.ui.theme.Contrast.readableOn(surface, dark, Color.WHITE) != dark
        // The whole configuration, so the app's own language (an override
        // of the activity's on Android 12 and older) carries over.
        val config = Configuration(context.resources.configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                if (night) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        }
        return ContextThemeWrapper(context, R.style.Theme_Nebula).apply { applyOverrideConfiguration(config) }
    }
}
