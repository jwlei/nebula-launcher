package com.supernova.launcher.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.children
import androidx.core.view.isNotEmpty
import androidx.core.view.isVisible
import androidx.core.view.setPadding
import com.supernova.launcher.R
import com.supernova.launcher.data.IconPack
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.databinding.ItemIconPackRowBinding
import com.supernova.launcher.databinding.ItemIconTileBinding
import com.supernova.launcher.databinding.SheetChangeIconBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Nebula: Change icon as a page of its own (#18): every icon pack on one row
// with the icons it has for the app, so they are compared and picked without
// opening a pack. Over them the packs used last, and the icons that are no
// pack's. The rows are there at once and fill in as the packs are read, one
// after another, the line on top first.
internal class IconPickerPage(
    private val context: Context,
    private val scope: CoroutineScope,
    private val viewModel: LauncherViewModel,
    private val offer: Offer
) {
    // An icon that is no pack's: its glyph, its name under it and in full.
    // asRow: on a line of its own over the packs', its glyph as it is drawn.
    class Source(
        val glyph: Int,
        val label: Int,
        val spoken: Int = label,
        val asRow: Boolean = false,
        val run: () -> Unit
    )

    class Offer(
        val packs: List<IconPack>,
        // RecentPacks.line.
        val recent: List<String>,
        val sources: List<Source>,
        // The app being edited, or a folder's apps; none for a drawer tab.
        val apps: List<LaunchableApp>,
        val openPack: (IconPack) -> Unit,
        val onPick: (pack: String, name: String) -> Unit
    )

    // A pack's icon for the app, by its name in the pack.
    private class Found(val name: String, val icon: Drawable)

    private val colors = SettingsContext.of(context, viewModel.state.value.prefs)
    private val look = PickerLook.of(context, viewModel.state.value.prefs)
    private val inflater = LayoutInflater.from(colors)
    private val views = SheetChangeIconBinding.inflate(inflater)
    private val dialog = Sheets.open(colors)

    private val rows = HashMap<String, ItemIconPackRowBinding>()
    private val tiles = HashMap<String, ItemIconTileBinding>()

    fun show() {
        val (lines, sources) = offer.sources.partition { it.asRow }
        sources.forEach { views.iconSources.addView(sourceTile(it).root) }
        views.iconSources.background = look.row(first = true, last = true, fill = look.card, lined = false)
        val byPackage = offer.packs.associateBy { it.packageName }
        offer.recent.mapNotNull(byPackage::get).forEach { pack ->
            views.recentLine.addView(recentTile(pack).also { tiles[pack.packageName] = it }.root)
        }
        views.recentLine.weightSum = RECENT_ROOM
        views.recentPacks.isVisible = tiles.isNotEmpty()
        lines.forEach { views.iconPackRows.addView(sourceRow(it)) }
        offer.packs.forEach { pack ->
            views.iconPackRows.addView(packRow(pack).also { rows[pack.packageName] = it }.root)
        }
        val last = views.iconPackRows.childCount - 1
        views.iconPackRows.children.forEachIndexed { index, row ->
            row.background = look.row(index == 0, index == last, look.card, lined = index > 0)
        }
        views.noIconPacks.isVisible = offer.packs.isEmpty()

        dialog.setContentView(views.root)
        look.sheet(dialog)
        Sheets.fullPage(dialog)
        AppTraySheet.fillBars(dialog, look)
        val filling = scope.launch { fill() }
        dialog.setOnDismissListener { filling.cancel() }
        dialog.show()
    }

    fun close() = dialog.dismiss()

    private suspend fun fill() {
        val first = offer.recent.toSet()
        offer.packs.sortedByDescending { it.packageName in first }.forEach { pack ->
            val found = withContext(Dispatchers.Default) { iconsIn(pack.packageName) }
            // The pack itself stands for it where no one app is asked for.
            val own = if (offer.apps.size == 1) null else withContext(Dispatchers.Default) {
                runCatching { context.packageManager.getApplicationIcon(pack.packageName) }.getOrNull()
            }
            tiles[pack.packageName]?.let { fillTile(it, pack, found, own) }
            rows[pack.packageName]?.let { fillRow(it, pack, found, own) }
        }
    }

    private fun iconsIn(pack: String): List<Found> {
        val catalog = viewModel.appCatalog()
        return offer.apps.asSequence()
            .flatMap { catalog.packMatches(pack, it.packageName, it.className) }
            .distinct()
            .mapNotNull { name -> catalog.packDrawable(pack, name)?.let { Found(name, IconBacking.on(look.card, it)) } }
            .take(MOST_ICONS)
            .toList()
    }

    private fun sourceTile(source: Source): ItemIconTileBinding {
        val tile = ItemIconTileBinding.inflate(inflater, views.iconSources, false)
        tile.tileIcon.setPadding(colors.dp(GLYPH_INSET_DP))
        tile.tileIcon.setImageDrawable(AppCompatResources.getDrawable(colors, source.glyph))
        tile.tileIcon.imageTintList = ColorStateList.valueOf(look.ink)
        tile.tileLabel.setText(source.label)
        tile.root.contentDescription = context.getString(source.spoken)
        tile.root.setOnClickListener { source.run() }
        return tile
    }

    private fun recentTile(pack: IconPack): ItemIconTileBinding {
        val tile = ItemIconTileBinding.inflate(inflater, views.recentLine, false)
        tile.tileLabel.text = pack.label
        tile.tileTag.isVisible = pack.packageName == viewModel.state.value.prefs.iconPack
        tile.tileTag.setText(R.string.sample_in_use)
        tile.root.setOnClickListener { offer.openPack(pack) }
        return tile
    }

    // A tap puts on the pack's icon for the app; a pack with none for it
    // leaves the line. Without one app to ask for, it opens the pack.
    private fun fillTile(tile: ItemIconTileBinding, pack: IconPack, found: List<Found>, own: Drawable?) {
        val best = found.firstOrNull()
        when {
            own != null -> tile.tileIcon.setImageDrawable(own.ownCopy())
            best != null -> {
                tile.tileIcon.setImageDrawable(best.icon.ownCopy())
                tile.root.setOnClickListener { offer.onPick(pack.packageName, best.name) }
            }
            else -> {
                views.recentLine.removeView(tile.root)
                views.recentPacks.isVisible = views.recentLine.isNotEmpty()
            }
        }
    }

    // One tap puts it on: there is no page behind it for an arrow to open.
    private fun sourceRow(source: Source): View {
        val row = ItemIconPackRowBinding.inflate(inflater, views.iconPackRows, false)
        row.packName.setText(source.label)
        AppCompatResources.getDrawable(colors, source.glyph)?.let { row.packIcons.addView(colors.iconCell(it)) }
        row.packArrow.visibility = View.INVISIBLE
        row.root.contentDescription = context.getString(source.spoken)
        row.root.setOnClickListener { source.run() }
        row.packIcons.setOnClickListener { source.run() }
        row.packIcons.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        return row.root
    }

    private fun packRow(pack: IconPack): ItemIconPackRowBinding {
        val row = ItemIconPackRowBinding.inflate(inflater, views.iconPackRows, false)
        row.packName.text = pack.label
        row.root.contentDescription = context.getString(R.string.icon_pack_all_icons, pack.label)
        row.root.setOnClickListener { offer.openPack(pack) }
        // The strip takes its own touches to scroll; beside its icons a tap
        // is the row's.
        row.packIcons.setOnClickListener { offer.openPack(pack) }
        row.packIcons.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        return row
    }

    private fun fillRow(row: ItemIconPackRowBinding, pack: IconPack, found: List<Found>, own: Drawable?) {
        found.forEach { icon ->
            row.packIcons.addView(colors.iconCell(icon.icon).apply {
                contentDescription = "${pack.label}, ${readableIconName(icon.name)}"
                setBackgroundResource(R.drawable.ripple_icon)
                setOnClickListener { offer.onPick(pack.packageName, icon.name) }
            })
        }
        if (found.isNotEmpty()) return
        if (offer.apps.isEmpty() && own != null) {
            row.packIcons.addView(
                colors.iconCell(own).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
            )
        } else {
            row.packIcons.addView(android.widget.TextView(colors).apply {
                setText(R.string.icon_pack_no_icon)
                setTextColor(look.muted)
                textSize = NO_ICON_SP
            })
        }
    }

    private companion object {
        const val GLYPH_INSET_DP = 10
        const val NO_ICON_SP = 13f

        // The most icons on a pack's row; the whole pack has the rest.
        const val MOST_ICONS = 12

        // How many tiles share the line on top, so a few stay their size.
        const val RECENT_ROOM = 5f
    }
}

private const val CELL_DP = 48
private const val CELL_INSET_DP = 4

// An icon on a row.
private fun Context.iconCell(icon: Drawable) = ImageView(this).apply {
    setImageDrawable(icon)
    scaleType = ImageView.ScaleType.FIT_CENTER
    setPadding(dp(CELL_INSET_DP))
    layoutParams = LinearLayout.LayoutParams(dp(CELL_DP), ViewGroup.LayoutParams.MATCH_PARENT)
}
