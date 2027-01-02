package com.jwlei.nebula.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.isVisible
import androidx.core.view.setPadding
import com.jwlei.nebula.R
import com.jwlei.nebula.data.IconPack
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.databinding.ItemIconPackRowBinding
import com.jwlei.nebula.databinding.ItemIconTileBinding
import com.jwlei.nebula.databinding.SheetChangeIconBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Nebula: Change icon as a page of its own (#18): a card for each icon pack
// with its icon for the app, which a tap on the icon puts on and one beside it
// opens the pack, the packs used last first. A folder
// has many apps, so there each pack is a row of their icons. The packs with
// none come after, then Transparent, and the other icons that are no pack's are
// at the foot. The cards come as the packs are read, one after another.
internal class IconPickerPage(
    private val context: Context,
    private val scope: CoroutineScope,
    private val viewModel: LauncherViewModel,
    private val offer: Offer
) {
    // An icon that is no pack's: its glyph, its name under it and in full.
    // asCard: a card after the packs', its glyph as it is drawn.
    class Source(
        val glyph: Int,
        val label: Int,
        val spoken: Int = label,
        val asCard: Boolean = false,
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

    // A folder's apps fill a row.
    private val rowed = offer.apps.size > 1
    private val cards = IconPackCards(views.iconPackRows, look, inflater)
    private val without = IconPackCards(views.iconPacksWithout, look, inflater)
    private val last = IconPackCards(views.iconCardsLast, look, inflater)

    fun show() {
        offer.sources.filterNot { it.asCard }.forEach { views.iconSources.addView(sourceTile(it).root) }
        views.iconSources.background = look.row(first = true, last = true, fill = look.card, lined = false)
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
        val (recent, others) = offer.packs.partition { it.packageName in offer.recent }
        recent.sortedBy { offer.recent.indexOf(it.packageName) }.forEach { addPack(it) }
        others.forEach { addPack(it) }
        offer.sources.filter { it.asCard }.forEach(::addSource)
    }

    private suspend fun addPack(pack: IconPack) {
        val found = withContext(Dispatchers.Default) { iconsIn(pack.packageName) }
        val openAll = { offer.openPack(pack) }
        val best = found.firstOrNull()
        when {
            // The pack itself stands for it where no app is asked for.
            offer.apps.isEmpty() -> {
                val own = withContext(Dispatchers.Default) {
                    runCatching { context.packageManager.getApplicationIcon(pack.packageName) }.getOrNull()
                }
                cards.add(IconPackCards.Card(pack.label, note(pack, 0), own, run = openAll))
            }
            best == null -> {
                views.withoutLabel.isVisible = true
                without.add(IconPackCards.Card(pack.label, note(pack, 0), run = openAll))
            }
            rowed -> views.iconPackRows.addView(packRow(pack, found))
            else -> cards.add(
                IconPackCards.Card(
                    pack.label, note(pack, found.size), best.icon.ownCopy(),
                    pick = IconPackCards.Pick(spoken(pack, best)) { offer.onPick(pack.packageName, best.name) },
                    run = openAll
                )
            )
        }
    }

    // One tap puts it on: there is nothing behind it for an arrow to open.
    private fun addSource(source: Source) = last.add(
        IconPackCards.Card(
            context.getString(source.label), icon = AppCompatResources.getDrawable(colors, source.glyph),
            opens = false, run = source.run
        )
    )

    // That it is the pack in use, and that it has more icons for the app than
    // the one on its card.
    private fun note(pack: IconPack, icons: Int): String? = listOfNotNull(
        context.getString(R.string.sample_in_use)
            .takeIf { pack.packageName == viewModel.state.value.prefs.icons.iconPack },
        context.resources.getQuantityString(R.plurals.icon_pack_icons, icons, icons).takeIf { icons > 1 }
    ).joinToString(" · ").ifEmpty { null }

    private fun spoken(pack: IconPack, icon: Found) = "${pack.label}, ${readableIconName(icon.name)}"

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

    private fun packRow(pack: IconPack, found: List<Found>): View {
        val row = ItemIconPackRowBinding.inflate(inflater, views.iconPackRows, false)
        row.packName.text = pack.label
        // Its icons are on the row to see, so they are not counted.
        val inUse = note(pack, icons = 0)
        row.packNote.text = inUse
        row.packNote.isVisible = inUse != null
        row.root.contentDescription =
            listOfNotNull(context.getString(R.string.icon_pack_all_icons, pack.label), inUse).joinToString()
        row.root.background = look.row(first = true, last = true, fill = look.card, lined = false)
        row.root.setOnClickListener { offer.openPack(pack) }
        // The strip takes its own touches to scroll; beside its icons a tap
        // is the row's.
        row.packIcons.setOnClickListener { offer.openPack(pack) }
        row.packIcons.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        found.forEach { icon ->
            row.packIcons.addView(colors.iconCell(icon.icon).apply {
                contentDescription = spoken(pack, icon)
                setBackgroundResource(R.drawable.ripple_icon)
                setOnClickListener { offer.onPick(pack.packageName, icon.name) }
            })
        }
        return row.root
    }

    private companion object {
        const val GLYPH_INSET_DP = 10

        // The most icons on a pack's row; the whole pack has the rest.
        const val MOST_ICONS = 12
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
