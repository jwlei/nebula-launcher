package com.jwlei.nebula.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.ContextWrapper
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.annotation.StringRes
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SettingEnumSerializer
import kotlinx.serialization.Serializable

// Nebula: what stands in the way of a change while Lock home or Lock drawer is
// on: a card with a padlock to hold (LockCard). Held, it unlocks and goes on
// with what was asked. Back or a tap outside leaves all as it was. It is one of
// the launcher's menus, in their colours, blur and shape.
class LockPad(
    // Which lock: "Home is locked".
    @StringRes private val said: Int,
    // The lock's Relock automatically, which the tick starts as.
    private val relocks: Boolean,
    private val onUnlock: (relocks: Boolean) -> Unit
) {

    // Who shows it: the home screen, which owns the menus.
    interface Host {
        // from: what asked, in a sheet's own window; null for the home screen's.
        // card: makes it, for the menu that it is shown in.
        fun showLockPad(from: View?, card: (NebulaPopupMenu) -> LockCard)

        // A touch in a sheet, for the padlock to come up under (LastPress).
        fun notePress(event: MotionEvent)
    }

    // Somewhere with no menus of the launcher's it is only said.
    fun show(context: Context, prefs: LauncherPrefs, from: View? = null) {
        val host = hostOf(context)
            ?: return PillToast.makeText(context, said, Toast.LENGTH_SHORT).show()
        host.showLockPad(from) { menu ->
            LockCard(context, menu.textColor, menu.surfaceColor, context.getString(said), relocks).apply {
                padlock.speed = { Animations.factor(prefs) }
                padlock.onOpened = {
                    menu.dismiss()
                    onUnlock(relocksAgain)
                }
            }
        }
    }

    companion object {
        // A row whose lock may be asked for, in a window of its own.
        @SuppressLint("ClickableViewAccessibility")
        fun hear(row: View) = row.setOnTouchListener { _, event ->
            hostOf(row.context)?.notePress(event)
            false
        }

        private tailrec fun hostOf(context: Context?): Host? = when (context) {
            is Host -> context
            is ContextWrapper -> hostOf(context.baseContext)
            else -> null
        }

        // How much darker the screen gets behind it.
        const val DIM = 0.32f
    }
}

// Darkens what is behind the menu, which takes every touch from then on: one
// beside it closes it. Android 16 gives those to the darkening, and neither the
// home screen nor a sheet would hear of them (makeModal). Once it shows: a popup
// has no such settings, only its window.
internal fun NebulaPopupMenu.dimBehind(amount: Float) {
    val root = window.contentView.rootView
    val params = root.layoutParams as? WindowManager.LayoutParams ?: return
    params.flags = (params.flags or WindowManager.LayoutParams.FLAG_DIM_BEHIND) and
        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL.inv()
    params.dimAmount = amount
    root.context.getSystemService(WindowManager::class.java)?.updateViewLayout(root, params)
}

// Where the padlock shows: under the finger that asked for the change, or in the
// middle of the screen.
@Serializable(with = PadlockPlace.Names::class)
enum class PadlockPlace {
    IN_PLACE,
    CENTER;

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<PadlockPlace>("PadlockPlace", entries, IN_PLACE)
}
