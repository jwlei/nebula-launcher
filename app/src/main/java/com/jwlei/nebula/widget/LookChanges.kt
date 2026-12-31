package com.jwlei.nebula.widget

import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.WidgetPlace
import com.jwlei.nebula.data.WidgetStacks

// Nebula: what putting back a backup's looks does to the widgets here
// (KeptLooks.restoring), told before it is done.
internal object LookChanges {

    // Whether a widget that is here now, by its id or, bound again since, by
    // its place, gets another look than it has. looks: theirs, as
    // KeptLooks.collect has them. What a kept look leaves out stays as it is.
    fun any(
        then: List<LauncherItem>,
        kept: Map<String, KeptLook>,
        now: List<LauncherItem>,
        looks: Map<String, KeptLook>
    ): Boolean {
        val here = places(now)
        val byId = here.mapNotNull { (place, id) -> id?.let { it to place } }.toMap()
        return places(then).any { (place, id) ->
            val at = if (id == null) place.takeIf { it in here } else byId[id]
            val look = kept[place]
            at != null && look != null && !look.isIn(looks[at] ?: KeptLook())
        }
    }

    private fun places(items: List<LauncherItem>): Map<String, Int?> = items.flatMap { item ->
        WidgetStacks.of(item).mapIndexed { index, widget -> WidgetPlace.item(item.id, index) to widget.appWidgetId }
    }.toMap()

    private fun KeptLook.isIn(now: KeptLook): Boolean = (look == null || look == now.look) &&
        (clock == null || clock == now.clock) && (settings == null || settings == now.settings)
}
