package com.jwlei.nebula.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.StringRes
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.shape.MaterialShapeDrawable
import com.jwlei.nebula.ActivityEvents
import com.jwlei.nebula.R

// Nebula: every message wears the look of the Undo bar (PillBar): the raised
// plate, its text colour, and a thin line around it. Dialogs are built by
// outlinedDialog, toasts by PillToast, and nothing calls Android's own for
// either.

// A dialog's builder, with the line around its plate.
fun outlinedDialog(context: Context): MaterialAlertDialogBuilder = MaterialAlertDialogBuilder(context).apply {
    (background as? MaterialShapeDrawable)
        ?.setStroke(context.dp(1).toFloat(), context.getColorStateList(R.color.snackbar_outline))
}

// A toast that looks as PillBar's bars do. Android shows an app's own only
// while one of its screens is in front, and drops it unseen otherwise, under
// another app's prompt too: the message is a plain one then.
object PillToast {

    private var resumed = 0

    fun watch(app: Application) = app.registerActivityLifecycleCallbacks(object : ActivityEvents() {
        override fun onActivityResumed(activity: Activity) {
            resumed++
        }

        override fun onActivityPaused(activity: Activity) {
            resumed--
        }
    })

    fun makeText(context: Context, @StringRes text: Int, duration: Int): Toast =
        makeText(context, context.getText(text), duration)

    @Suppress("DEPRECATION")
    fun makeText(context: Context, text: CharSequence, duration: Int): Toast =
        if (resumed > 0) {
            Toast(context).also {
                it.duration = duration
                it.view = pill(context, text)
            }
        } else {
            Toast.makeText(context, text, duration)
        }

    private fun pill(from: Context, text: CharSequence): TextView {
        // The application has no theme, and no colours of the user's.
        val context = if (OpenDialogs.ownerOf(from) != null) {
            from
        } else {
            ContextThemeWrapper(from, R.style.Theme_Nebula).dialogColors()
        }
        return TextView(context, null, 0, R.style.Widget_Nebula_Snackbar_Text).apply {
            this.text = text
            gravity = Gravity.CENTER
            setBackgroundResource(R.drawable.bg_snackbar)
            setPadding(context.dp(SIDE_DP), context.dp(TOP_DP), context.dp(SIDE_DP), context.dp(TOP_DP))
            maxWidth = minOf(
                resources.getDimensionPixelSize(R.dimen.snackbar_max_width),
                resources.displayMetrics.widthPixels - 2 * context.dp(SIDE_DP)
            )
        }
    }

    private const val SIDE_DP = 24
    private const val TOP_DP = 14
}
