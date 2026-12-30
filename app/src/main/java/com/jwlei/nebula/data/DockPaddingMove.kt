package com.jwlei.nebula.data

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import com.jwlei.nebula.ui.DockBgStyle
import com.jwlei.nebula.ui.DockFrame
import com.jwlei.nebula.ui.DockShape
import com.jwlei.nebula.ui.theme.Spacing
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing

// Nebula: the dock's background had a top and bottom padding apart from its
// icons', and with one set the icons' Top padding did nothing (#46). Now the
// icons' padding is the background's reach too. What a dock showed is carried
// into it as the store opens and as a backup is read, once: the background's
// own are unset after it.
object DockPaddingMove {

    private fun pending(set: Spacing): Boolean = set.bgPaddingTop != null || set.bgPaddingBottom != null

    // Null with nothing to carry. With no background they showed nowhere.
    private fun moved(prefs: LauncherPrefs): LauncherPrefs? {
        val set = SurfaceSpacing.of(prefs, SurfaceId.DOCK)
        if (!pending(set)) return null
        val plain = SurfaceSpacing.with(prefs, SurfaceId.DOCK) { it.copy(bgPaddingTop = null, bgPaddingBottom = null) }
        return if (prefs.dock.dockBgStyle == DockBgStyle.NONE) {
            plain
        } else {
            val topped = set.bgPaddingTop?.let { SurfaceSpacing.withDockTopPadding(plain, padding(it)) } ?: plain
            // Behind the navigation bar the bottom one wasn't drawn.
            set.bgPaddingBottom?.takeUnless { DockShape.edgesWhenOn(prefs).behindNav }
                ?.let { withBottom(topped, prefs, it) } ?: topped
        }
    }

    // The icons stood on their own padding, the background reaching past it:
    // its edge was so much off the bottom margin, which now says so.
    private fun withBottom(topped: LauncherPrefs, before: LauncherPrefs, reach: Int): LauncherPrefs {
        val off = (SurfaceSpacing.dockBottomPadding(before) + DockFrame.ROOM).coerceAtLeast(0) - reach
        val margin = (SurfaceSpacing.dockBottomMargin(before) + off).coerceIn(0, SurfaceSpacing.MARGIN_MAX)
        return SurfaceSpacing.with(topped, SurfaceId.DOCK) {
            it.copy(paddingBottom = padding(reach), marginBottom = if (off == 0) it.marginBottom else margin)
        }
    }

    // A background's reach as the icons' padding, which starts ROOM out.
    private fun padding(reach: Int): Int =
        (reach - DockFrame.ROOM).coerceIn(SurfaceSpacing.PADDING_MIN, SurfaceSpacing.PADDING_MAX)

    fun carried(prefs: LauncherPrefs): LauncherPrefs = moved(prefs) ?: prefs

    object Migration : DataMigration<Preferences> {
        private fun of(values: Preferences) = moved(LauncherPreferences.decode(values))

        override suspend fun shouldMigrate(currentData: Preferences): Boolean = of(currentData) != null

        override suspend fun migrate(currentData: Preferences): Preferences {
            val moved = of(currentData) ?: return currentData
            return currentData.toMutablePreferences().also { target ->
                PrefWrite(Pref.dockPaddingV, moved.dock.dockPaddingV).into(target)
                PrefWrite(Pref.styleConfig, moved.colors.styleConfig).into(target)
            }
        }

        override suspend fun cleanUp() = Unit
    }
}
