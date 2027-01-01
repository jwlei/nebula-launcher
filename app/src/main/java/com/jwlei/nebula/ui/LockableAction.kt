package com.jwlei.nebula.ui

import android.view.View
import androidx.annotation.DrawableRes
import com.jwlei.nebula.data.SettingEnumSerializer
import com.jwlei.nebula.ui.theme.ContrastRatio
import com.jwlei.nebula.ui.theme.Styles
import kotlinx.serialization.Serializable

// Nebula: what a menu row does that Lock home or Lock drawer can block
// (DesktopLock.guarded, DrawerLock.guarded). Blocked, its row is marked as the
// setting says (LockedLook) and run brings up the padlock that unlocks and
// goes on (LockPad), unless it says to hide the row.
class LockableAction(val hidden: Boolean, val locked: Boolean, val run: (Asked) -> Unit)

// What was asked for when a lock stood in the way: its name, which the padlock
// shows, and where, for a padlock in the menu's place.
class Asked(val title: CharSequence, val anchor: View? = null, val touchX: Float? = null)

// An action or a fold's row that a lock blocks.
internal fun NebulaPopupMenu.markLocked(action: View) =
    LockedMark.on(action, lockedLook, LockedLook.strength(textColor, surfaceColor), textColor)

// What was asked for by a row, and where its menu stood.
private fun NebulaPopupMenu.askedFor(label: CharSequence) = Asked(label, shownFrom, shownAtX)

// Its row, left out while it is hidden.
fun NebulaPopupMenu.addRow(
    label: CharSequence, @DrawableRes icon: Int, action: LockableAction, place: MenuPlace = MenuPlace.ACTION
) {
    if (action.hidden) return
    val row = addRow(label, icon, place) { action.run(askedFor(label)) }
    if (action.locked) markLocked(row)
}

// And under a row that opens others.
fun NebulaPopupMenu.Fold.add(
    label: CharSequence, @DrawableRes icon: Int, action: LockableAction, full: CharSequence = label
) {
    if (!action.hidden) add(label, icon, full, action.locked) { action.run(menu.askedFor(full)) }
}

// How a menu shows what a lock blocks: marked, as any other row, or not at all.
@Serializable(with = LockedLook.Names::class)
enum class LockedLook(val dims: Boolean, val padlock: Boolean) {
    PADLOCK(dims = false, padlock = true),
    DIM(dims = true, padlock = false),
    BOTH(dims = true, padlock = true),
    NONE(dims = false, padlock = false),
    HIDDEN(dims = false, padlock = false);

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<LockedLook>("LockedLook", entries, PADLOCK)

    companion object {
        // How strong a dimmed row's label stays, of its own strength: as
        // little as FADED, but no less than it takes to read it on the menu.
        // Fainter means that the item can't have the action at all
        // (NebulaPopupMenu.addRow's dimmed). On a menu that hardly covers the
        // wallpaper there is no telling what the label is read on.
        fun strength(text: Int, surface: Int): Float {
            if (Styles.isSeeThrough(opacity(surface))) return ON_WALLPAPER
            val percent = (FADED..FULL).firstOrNull {
                val drawn = ContrastRatio.mix(surface, text, opacity(text) * it / FULL)
                ContrastRatio.of(drawn, surface) >= ContrastRatio.TEXT_MIN
            }
            return (percent ?: FULL) / FULL.toFloat()
        }

        private fun opacity(argb: Int): Float = (argb ushr ALPHA_SHIFT) / OPAQUE

        private const val FADED = 60
        private const val FULL = 100
        private const val ON_WALLPAPER = 0.7f
        private const val ALPHA_SHIFT = 24
        private const val OPAQUE = 255f
    }
}
