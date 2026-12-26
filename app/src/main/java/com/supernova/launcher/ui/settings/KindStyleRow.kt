package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.ui.theme.SurfaceGroup
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: under a surface's Custom style, while it follows its kind's style: a
// way into that style's sheet from here. Without it the only thing to do about
// the colors on this page was to split the surface off from its kind, or to
// know that they are on the Theme page.
internal object KindStyleRow {

    // Null for one that follows another surface, or no kind.
    fun of(context: Context, actions: SettingsCatalogue.Actions, surface: SurfaceId): SettingItem? =
        SurfaceGroup.of(surface)?.takeIf { surface.follows == null }?.let { group ->
            SettingItem.Row(
                // Named after the kind, whose own row on Theme the search finds.
                0,
                titleText = context.getString(R.string.kind_style, context.getString(EnumLabels.of(group))),
                subtitle = { context.getString(R.string.kind_style_summary) },
                onClick = { actions.openGeneralPicker(group) },
                visibleIf = { SurfaceStanding.of(it, surface) in FOLLOWING }
            )
        }

    private val FOLLOWING = setOf(SurfaceStanding.FOLLOWS, SurfaceStanding.OWN_BORDER)
}
