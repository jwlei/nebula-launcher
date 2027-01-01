package com.jwlei.nebula.ui

import android.content.Context
import android.content.ContextWrapper
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SettingEnumSerializer
import kotlinx.serialization.Serializable

// Nebula: what stands in the way of a change while Lock home or Lock drawer is
// on: a card with what was asked for, a padlock to hold (PadlockHold) and a
// tick for whether the lock goes on again as Nebula is left. Held, it unlocks
// and goes on with what was asked. Back or a tap outside leaves all as it was.
// It is one of the launcher's menus, in their colours, blur and shape.
class LockPad(
    // Which lock: "Home is locked".
    @StringRes private val said: Int,
    private val asked: Asked?,
    // The lock's Relock automatically, which the tick starts as.
    private val relocks: Boolean,
    private val onUnlock: (relocks: Boolean) -> Unit
) {

    // Who shows it: the home screen, which owns the menus.
    interface Host {
        // fill: puts the card in the menu made for it.
        fun showLockPad(asked: Asked?, fill: (NebulaPopupMenu) -> Unit)
    }

    // Somewhere with no menus of the launcher's it is only said.
    fun show(context: Context, prefs: LauncherPrefs) {
        val host = hostOf(context)
            ?: return PillToast.makeText(context, said, Toast.LENGTH_SHORT).show()
        host.showLockPad(asked) { menu -> menu.addPanel(card(context, menu, prefs)) }
    }

    private fun card(context: Context, menu: NebulaPopupMenu, prefs: LauncherPrefs): View {
        val ink = menu.textColor
        val tick = tick(context, ink)
        val padlock = ImageView(context).apply {
            setImageResource(R.drawable.ic_padlock)
            imageTintList = ColorStateList.valueOf(ink)
            contentDescription = context.getString(R.string.desktop_unlock)
            val pad = context.dp(PADLOCK_PAD_DP)
            setPadding(pad, pad, pad, pad)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(MenuPlate.tile(ink))
            }
        }
        PadlockHold(padlock, { Animations.enabled(prefs) }) {
            // Long enough to see it open.
            padlock.postDelayed({
                if (!menu.isShowing) return@postDelayed
                menu.dismiss()
                onUnlock(tick.isChecked)
            }, OPEN_MS)
        }.ink(ink)
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(context.dp(SIDE_DP), context.dp(TOP_DP), context.dp(SIDE_DP), 0)
            addView(line(context, asked?.title ?: context.getString(said), ink, TITLE_SP, strong = true), ownSize())
            if (asked != null) addView(line(context, context.getString(said), ink, SAID_SP), ownSize())
            val size = context.dp(PADLOCK_DP)
            addView(padlock, LinearLayout.LayoutParams(size, size).apply {
                topMargin = context.dp(AROUND_DP)
                bottomMargin = context.dp(AROUND_DP)
            })
            addView(line(context, context.getString(R.string.lock_pad_hold), ink, SAID_SP), ownSize())
            addView(tick, ownSize())
        }
    }

    // A line says how wide the card is. Told to fill it, as a column's views are
    // unless asked otherwise, it has no say, and its height is another width's.
    private fun ownSize() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
    )

    private fun tick(context: Context, ink: Int) = CheckBox(context).apply {
        setText(R.string.lock_pad_relock)
        isChecked = relocks
        setTextColor(ink)
        buttonTintList = ColorStateList.valueOf(ink)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, SAID_SP)
        maxWidth = context.dp(WIDEST_DP)
        minHeight = context.dp(TOUCH_DP)
    }

    private fun line(context: Context, text: CharSequence, ink: Int, sp: Float, strong: Boolean = false) =
        TextView(context).apply {
            this.text = text
            gravity = Gravity.CENTER
            maxWidth = context.dp(WIDEST_DP)
            setTextColor(ink)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
            if (strong) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }

    companion object {
        // What a pull asked for: "Move Camera".
        fun moving(context: Context, name: CharSequence?): String =
            if (name.isNullOrEmpty()) context.getString(R.string.move)
            else context.getString(R.string.edit_order_drag, name)

        private tailrec fun hostOf(context: Context?): Host? = when (context) {
            is Host -> context
            is ContextWrapper -> hostOf(context.baseContext)
            else -> null
        }

        // How much darker the screen gets behind it.
        const val DIM = 0.32f

        private const val OPEN_MS = 180L
        private const val PADLOCK_DP = 84
        private const val PADLOCK_PAD_DP = 24
        private const val AROUND_DP = 12
        private const val SIDE_DP = 16
        private const val TOP_DP = 10
        private const val TOUCH_DP = 48
        private const val WIDEST_DP = 260
        private const val TITLE_SP = 16f
        private const val SAID_SP = 14f
    }
}

// Darkens what is behind the menu. Once it shows: a popup has no such setting,
// only its window.
internal fun NebulaPopupMenu.dimBehind(amount: Float) {
    val root = window.contentView.rootView
    val params = root.layoutParams as? WindowManager.LayoutParams ?: return
    params.flags = params.flags or WindowManager.LayoutParams.FLAG_DIM_BEHIND
    params.dimAmount = amount
    root.context.getSystemService(WindowManager::class.java)?.updateViewLayout(root, params)
}

// Where the padlock shows: where the menu it was asked for in stood, or the
// item pulled, or in the middle of the screen.
@Serializable(with = PadlockPlace.Names::class)
enum class PadlockPlace {
    IN_PLACE,
    CENTER;

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<PadlockPlace>("PadlockPlace", entries, IN_PLACE)
}
