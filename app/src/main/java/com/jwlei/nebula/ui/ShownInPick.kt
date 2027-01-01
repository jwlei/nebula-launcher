package com.jwlei.nebula.ui

import android.content.Context
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import androidx.core.text.inSpans
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.DrawerGroupType
import com.jwlei.nebula.data.DrawerPlaces.InAll
import com.jwlei.nebula.data.GroupPick
import com.jwlei.nebula.ui.settings.groups.GroupIcons

// Nebula: Show <app or folder> in: the drawer's tabs and folders to put it in,
// each kind in a card of its own, ticked where it is. A folder says where it
// shows itself, and a line under the title what the ticks mean for All, which a
// folder or a tab can take it out of. places: tabs first, then folders.
class ShownInPick(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val pick: GroupPick,
    private val places: List<DrawerGroup>
) {
    private val key = viewModel.memberKey(pick)
    private val saved = places.map { viewModel.isPicked(pick, it) }.toBooleanArray()
    private val drawer = viewModel.drawerPlaces()
    private val allName = DrawerTabSet.allName(context, viewModel.state.value.prefs)

    // The places it is in, or, in none, what that means.
    fun value(): CharSequence {
        val names = places.filterIndexed { index, _ -> saved[index] }.map { place ->
            val tab = place.type == DrawerGroupType.TAB
            context.getString(if (tab) R.string.shown_in_tab else R.string.shown_in_folder, place.name)
        }
        if (names.isEmpty()) return note(saved) ?: context.getString(R.string.option_none)
        // Some languages have the kind first ("carpeta Música"): a capital for
        // that, and none put on a name of the user's own.
        val joined = ListWords.join(context, names)
        val nameFirst = places.any { joined.startsWith(it.name) }
        return if (nameFirst) joined else joined.replaceFirstChar(Char::titlecase)
    }

    // onSaved: once what changed is on its way to the store.
    fun show(onSaved: () -> Unit = {}) {
        if (places.isEmpty()) return
        val look = PickerLook.of(context, viewModel.state.value.prefs)
        val icons = GroupIcons(context, viewModel, ItemIcons(context, viewModel))
        PickSheet(
            look,
            context.getString(R.string.shown_in_title, pick.label),
            places.map { label(it, look) },
            places.map { place ->
                val tab = place.type == DrawerGroupType.TAB
                PickSheet.PickIcon(if (tab) icons.tabIcon(place) else icons.folder(place), tab && !place.hasCustomIcon)
            },
            headings()
        ).many(saved, note = ::note) { ticks ->
            places.indices.filter { ticks[it] != saved[it] }.forEach { index ->
                viewModel.setGroupMembership(places[index].id, mapOf(pick to ticks[index]))
            }
            ticks.copyInto(saved)
            onSaved()
        }
    }

    private fun headings(): Map<Int, CharSequence> = listOf(
        DrawerGroupType.TAB to R.string.group_tabs_header, DrawerGroupType.FOLDER to R.string.group_folders_header
    ).mapNotNull { (type, heading) ->
        places.indexOfFirst { it.type == type }.takeIf { it >= 0 }?.let { it to context.getString(heading) }
    }.toMap()

    // A folder's name, and under it where the folder shows.
    private fun label(place: DrawerGroup, look: PickerLook): CharSequence {
        if (place.type == DrawerGroupType.TAB) return place.name
        val where = drawer.of(place, allName)
        val said = if (where.isEmpty()) {
            context.getString(R.string.shown_in_nowhere)
        } else {
            context.getString(R.string.shown_in_place, ListWords.join(context, where))
        }
        return SpannableStringBuilder(place.name).append("\n")
            .inSpans(RelativeSizeSpan(SMALLER), ForegroundColorSpan(look.muted)) { append(said) }
    }

    // None for a work app while the Work tab has those: All never does.
    private fun note(ticks: BooleanArray): CharSequence? {
        if (pick is GroupPick.App && pick.app.work && viewModel.workTabActive()) return null
        val holders = places.filterIndexed { index, _ -> ticks[index] }.map { it.id }.toSet()
        return when (val all = drawer.with(key, holders).inAll(key)) {
            InAll.Only -> context.getString(R.string.shown_in_only, allName)
            InAll.Too -> context.getString(R.string.shown_in_also, allName)
            is InAll.LeftOut -> context.getString(R.string.shown_in_left_out, allName, all.by)
            InAll.Nowhere -> context.getString(R.string.shown_in_nowhere)
            null -> null
        }
    }

    private companion object {
        // The settings' second line beside their titles.
        const val SMALLER = 0.875f
    }
}
