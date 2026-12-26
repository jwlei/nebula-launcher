package com.supernova.launcher.ui.settings

import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.supernova.launcher.R
import com.supernova.launcher.data.AppItemEdits
import com.supernova.launcher.data.IconPack
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.PlacedIcons
import com.supernova.launcher.databinding.ItemPlacedPackBinding
import com.supernova.launcher.databinding.SheetPlacedIconsBinding
import com.supernova.launcher.ui.AppTraySheet
import com.supernova.launcher.ui.IconBacking
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.PickerLook
import com.supernova.launcher.ui.PillBar
import com.supernova.launcher.ui.SettingsContext
import com.supernova.launcher.ui.Sheets
import com.supernova.launcher.ui.UndoBar
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.ownCopy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Nebula: Icons > Icons on the home screen: one icon pack for the apps on the
// home screen, in the dock or in folders, whichever are ticked, beside the pack
// every other icon wears (PlacedIcons). Each pack shows its icons for those very
// apps and how many of them it has one for. Undo follows either button.
internal class PlacedIconsSheet(
    private val activity: AppCompatActivity,
    private val viewModel: LauncherViewModel,
    // Where the Undo bar shows, and what it sits above.
    private val host: View,
    private val anchor: () -> View?
) {
    // An app the pack has an icon for: its name in the pack, and the icon.
    private class Found(val name: String, val icon: Drawable)

    private val look = PickerLook.of(activity, viewModel.state.value.prefs)
    private val colors = SettingsContext.of(activity, viewModel.state.value.prefs)
    private val views = SheetPlacedIconsBinding.inflate(LayoutInflater.from(colors))
    private val dialog: BottomSheetDialog = Sheets.open(colors)
    private val model: LauncherModel = viewModel.state.value.model

    private val ticked = mutableSetOf<PlacedIcons.Place>()
    private val rows = LinkedHashMap<IconPack, ItemPlacedPackBinding>()

    // Each pack's icons, by AppItemEdits.appKey; missing until it is read.
    private val found = HashMap<IconPack, Map<String, Found>>()
    private var picked: IconPack? = null

    fun show() {
        PlacedIcons.Place.entries.forEach(::addPlace)
        views.placedReset.setOnClickListener {
            change(R.plurals.placed_icons_reset_done) { PlacedIcons.reset(it, ticked.toSet()) }
        }
        views.placedApply.setOnClickListener { apply() }
        update()

        dialog.setContentView(views.root)
        look.sheet(dialog)
        Sheets.fullPage(dialog)
        AppTraySheet.fillBars(dialog, look)
        val reading = activity.lifecycleScope.launch { readPacks() }
        dialog.setOnDismissListener { reading.cancel() }
        dialog.show()
    }

    private fun addPlace(place: PlacedIcons.Place) {
        val count = PlacedIcons.apps(model, setOf(place)).size
        val title = when (place) {
            PlacedIcons.Place.HOME -> R.string.settings_section_home
            PlacedIcons.Place.DOCK -> R.string.settings_section_dock
            PlacedIcons.Place.FOLDERS -> R.string.settings_section_folders
        }
        if (place == PlacedIcons.Place.HOME && count > 0) ticked += place
        views.placedPlaces.addView(CheckBox(colors).apply {
            val apps = resources.getQuantityString(R.plurals.placed_icons_apps, count, count)
            text = context.getString(R.string.placed_icons_place, context.getString(title), apps)
            textSize = PLACE_SP
            setTextColor(look.ink)
            minHeight = context.dp(PLACE_ROW_DP)
            setPaddingRelative(context.dp(PLACE_GAP_DP), 0, 0, 0)
            isChecked = place in ticked
            isEnabled = count > 0
            alpha = if (count > 0) 1f else DIMMED
            setOnCheckedChangeListener { _, on ->
                if (on) ticked += place else ticked -= place
                update()
            }
        }, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        views.placedPlaces.background = look.plate(look.card, CARD_RADIUS_DP)
    }

    private suspend fun readPacks() {
        val packs = viewModel.availableIconPacks()
        views.placedNone.isVisible = packs.isEmpty()
        packs.forEachIndexed { index, pack ->
            val row = ItemPlacedPackBinding.inflate(LayoutInflater.from(colors), views.placedPacks, false)
            row.packLabel.text = pack.label
            row.root.background = look.row(index == 0, index == packs.lastIndex, look.card, lined = index > 0)
            row.root.setOnClickListener {
                picked = pack
                update()
            }
            rows[pack] = row
            views.placedPacks.addView(row.root)
        }
        update()
        val apps = PlacedIcons.apps(model, PlacedIcons.Place.entries.toSet())
        packs.forEach { pack ->
            found[pack] = withContext(Dispatchers.Default) { iconsFor(pack.packageName, apps) }
            update()
        }
    }

    private fun iconsFor(pack: String, apps: List<LauncherItem>): Map<String, Found> {
        val catalog = viewModel.appCatalog()
        return apps.distinctBy(AppItemEdits::appKey).mapNotNull { app ->
            val key = AppItemEdits.appKey(app) ?: return@mapNotNull null
            catalog.packMatches(pack, app.packageName.orEmpty(), app.className.orEmpty()).firstNotNullOfOrNull { name ->
                catalog.packDrawable(pack, name)?.let { key to Found(name, IconBacking.on(look.card, it)) }
            }
        }.toMap()
    }

    // The packs' icons and counts for the ticked places, and what can be done.
    private fun update() {
        val apps = PlacedIcons.apps(model, ticked)
        rows.forEach { (pack, row) ->
            row.packSelected.isInvisible = pack != picked
            row.root.isSelected = pack == picked
            val icons = found[pack] ?: return@forEach
            val covered = apps.mapNotNull { icons[AppItemEdits.appKey(it)] }
            row.packCovers.text = activity.getString(R.string.placed_icons_covers, covered.size, apps.size)
            showIcons(row.packPreview, covered.distinctBy { it.name })
        }
        val covers = picked?.let(found::get)?.let { icons -> apps.any { AppItemEdits.appKey(it) in icons } }
        enable(views.placedApply, covers == true)
        enable(views.placedReset, PlacedIcons.changed(model, ticked) > 0)
    }

    private fun showIcons(strip: LinearLayout, icons: List<Found>) {
        strip.removeAllViews()
        icons.take(PREVIEWS).forEach { icon ->
            strip.addView(ImageView(colors).apply { setImageDrawable(icon.icon.ownCopy()) }, previewSize())
        }
    }

    private fun previewSize() = LinearLayout.LayoutParams(colors.dp(PREVIEW_DP), colors.dp(PREVIEW_DP)).apply {
        marginEnd = colors.dp(PREVIEW_GAP_DP)
    }

    private fun enable(button: View, on: Boolean) {
        button.isEnabled = on
        button.alpha = if (on) 1f else DIMMED
    }

    private fun apply() {
        val pack = picked ?: return
        val names = found[pack].orEmpty().mapValues { it.value.name }
        viewModel.noteIconPack(pack.packageName)
        change(R.plurals.placed_icons_done) { PlacedIcons.applied(it, ticked.toSet(), pack.packageName, names) }
    }

    private fun change(done: Int, edit: (LauncherModel) -> LauncherModel) {
        dialog.dismiss()
        activity.lifecycleScope.launch {
            val before = viewModel.editPlacedIcons(edit)
            val text = if (before.isEmpty()) {
                activity.getString(R.string.placed_icons_same)
            } else {
                activity.resources.getQuantityString(done, before.size, before.size)
            }
            val bar = PillBar.make(host, text, UndoBar.DURATION_MS).apply { anchorView = anchor() }
            if (before.isNotEmpty()) {
                bar.setAction(R.string.undo) {
                    activity.lifecycleScope.launch {
                        viewModel.editPlacedIcons { PlacedIcons.restored(it, before) }
                    }
                }
            }
            bar.show()
        }
    }

    private companion object {
        const val CARD_RADIUS_DP = 20
        const val PLACE_SP = 16f
        const val PLACE_ROW_DP = 48
        const val PLACE_GAP_DP = 12
        const val PREVIEWS = 6
        const val PREVIEW_DP = 32
        const val PREVIEW_GAP_DP = 8
        const val DIMMED = 0.4f
    }
}
