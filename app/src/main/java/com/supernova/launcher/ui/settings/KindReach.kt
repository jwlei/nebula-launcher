package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.ListWords
import com.supernova.launcher.ui.theme.SurfaceGroup
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: which parts a kind's general style on the Theme page reaches now:
// those that follow it, those with a style of their own (Custom style, another
// part's look among them), and a dock with no background to color. The kind's
// row says so (summary), and so does its sheet for the parts that won't change
// (unreached), which showed the change on its sample whatever the dock did.
internal class KindReach(val follows: List<SurfaceId>, val own: List<SurfaceId>, val bare: List<SurfaceId>) {

    fun summary(context: Context): String = lines(
        context, R.string.kind_followed to follows, R.string.kind_own to own, R.string.kind_bare to bare
    ).joinToString(context.getString(R.string.separator))

    // Null while it reaches them all.
    fun unreached(context: Context): String? =
        lines(context, R.string.kind_sheet_own to own, R.string.kind_sheet_bare to bare)
            .joinToString("\n").ifEmpty { null }

    private fun lines(context: Context, vararg parts: Pair<Int, List<SurfaceId>>): List<String> =
        parts.filter { it.second.isNotEmpty() }.map { (text, surfaces) ->
            context.getString(text, ListWords.join(context, surfaces.map { context.getString(EnumLabels.of(it)) }))
        }

    companion object {
        // Only there while the List is on the home screen (ThemeCards.listLink).
        private val OF_LIST = setOf(SurfaceId.LIST_PANEL, SurfaceId.LIST_APPS, SurfaceId.LETTERS)

        fun of(prefs: LauncherPrefs, group: SurfaceGroup, listShows: Boolean): KindReach {
            val standing = group.surfaces.filter { listShows || it !in OF_LIST }
                .groupBy { SurfaceStanding.of(prefs, it) }
            fun with(vararg which: SurfaceStanding) = group.surfaces.filter { surface ->
                which.any { surface in standing[it].orEmpty() }
            }
            return KindReach(
                follows = with(SurfaceStanding.FOLLOWS, SurfaceStanding.OWN_BORDER),
                own = with(SurfaceStanding.OWN, SurfaceStanding.SAME_LOOK),
                bare = with(SurfaceStanding.NO_BACKGROUND)
            )
        }

        fun of(viewModel: LauncherViewModel, prefs: LauncherPrefs, group: SurfaceGroup): KindReach =
            of(prefs, group, listMissing(prefs, viewModel.state.value.model.items) == null)
    }
}
