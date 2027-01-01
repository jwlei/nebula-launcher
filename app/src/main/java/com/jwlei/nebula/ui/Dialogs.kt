package com.jwlei.nebula.ui

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.ContextWrapper
import android.content.DialogInterface
import android.content.res.ColorStateList
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.TextView
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.activity.ComponentDialog
import androidx.activity.addCallback
import androidx.core.view.doOnLayout
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.content.res.AppCompatResources
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputLayout
import com.jwlei.nebula.R
import com.jwlei.nebula.appGraph
import com.jwlei.nebula.ui.settings.TitleFit

// The app's bottom sheets. The plate, corners and navigation-bar color come
// from the theme's bottomSheetDialogTheme; this only fixes how a sheet opens.
object Sheets {

    // A sheet that opens fully. Material's default parks a tall sheet at a
    // "peek" height - about the top three quarters of the screen - and
    // leaves the rest, which is where the Save button lives, hanging below
    // the fold until the user thinks to drag. An editor should open open.
    // A drag down from the top still dismisses it.
    fun open(context: Context): BottomSheetDialog =
        BottomSheetDialog(context).apply {
            behavior.skipCollapsed = true
            behavior.state = BottomSheetBehavior.STATE_EXPANDED
            // Nebula: a field in the sheet (a name, a search) stays above
            // the keyboard: the sheet's frame takes the keyboard's height off.
            window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            watch(this)
            SheetStatusBar.follow(this)
        }

    // Nebula: before it shows, so a Home press closes it, and the end of the
    // screen under it. One still sliding out as that was made anew (rotation,
    // another language) closed once the slide was over, when its window had gone
    // with the screen, and that crashed.
    fun watch(sheet: BottomSheetDialog) {
        OpenDialogs.track(sheet)
        sheet.closeOn(Lifecycle.Event.ON_DESTROY)
    }

    // Nebula: a sheet that holds its edits until Save. A stray drag or a tap
    // outside never throws them away; Back and Cancel do, on purpose.
    // A guarded sheet can't be cancelled, so Back dismisses it here.
    fun guardEdits(dialog: BottomSheetDialog) {
        dialog.setCancelable(false)
        dialog.setCanceledOnTouchOutside(false)
        dialog.onBackPressedDispatcher.addCallback(dialog) { dialog.dismiss() }
    }

    // Nebula: a sheet that is a page of its own, the whole screen tall with
    // square corners, which a drag doesn't move: the colour pickers, whose
    // bars and wheels a drag down would otherwise fight. Back closes it.
    // After setContentView, which builds the sheet's frame.
    fun fullPage(dialog: BottomSheetDialog) {
        dialog.behavior.isDraggable = false
        dialog.behavior.skipCollapsed = true
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.window?.setDimAmount(0f)
        val sheet = dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet) ?: return
        // No grab handle on something that can't be dragged; a back arrow
        // before the title instead, as the settings pages have.
        sheet.findViewById<View>(R.id.sheetHandle)?.visibility = View.GONE
        sheet.findViewById<View>(R.id.sheetBack)?.let { back ->
            back.visibility = View.VISIBLE
            back.setOnClickListener { dialog.dismiss() }
        }
        sheet.layoutParams = sheet.layoutParams.apply { height = ViewGroup.LayoutParams.MATCH_PARENT }
        // Material gives the sheet its plate in the first layout, not before.
        sheet.doOnLayout {
            (it.background as? com.google.android.material.shape.MaterialShapeDrawable)?.let { plate ->
                plate.shapeAppearanceModel = plate.shapeAppearanceModel.withCornerSize(0f)
            }
        }
    }

    // Nebula: the same in the settings pages' colours, from edge to edge, its
    // title never cut.
    internal fun settingsPage(dialog: BottomSheetDialog, look: PickerLook, title: TextView) {
        TitleFit.watch(title)
        look.sheet(dialog)
        fullPage(dialog)
        AppTraySheet.fillBars(dialog, look)
    }
}

// The dialogs and sheets that may be standing over an activity. The launcher
// takes its own down on a Home press, as it does its menus and the drawer: an
// Edit sheet left up had the press run the home button's action behind it,
// and the drawer opened under the sheet.
//
// Held weakly and only asked while showing, so nothing has to be taken out.
// Main thread only.
object OpenDialogs {

    private val tracked = java.util.Collections.newSetFromMap(java.util.WeakHashMap<Dialog, Boolean>())

    // Before show, for the opening too: with the launcher's animations off
    // the dialog comes and goes without its window animation, as the menus
    // and the folder's shade do (PopupMotion, FolderBehind).
    fun track(dialog: Dialog) {
        tracked += dialog
        val prefs = dialog.context.appGraph.preferences.latest ?: return
        if (!Animations.enabled(prefs)) dialog.window?.setWindowAnimations(0)
    }

    // Dismisses every one opened from this activity; whether any was up.
    fun dismissAll(owner: Activity): Boolean {
        val open = showingOver(owner)
        open.forEach { it.dismiss() }
        return open.isNotEmpty()
    }

    fun showingOver(owner: Activity): List<Dialog> =
        tracked.filter { it.isShowing && ownerOf(it.context) === owner }

    // Nebula: not private, for a sheet opened with a SettingsContext.
    fun ownerOf(from: Context): Activity? {
        var context: Context? = from
        while (context is ContextWrapper) {
            if (context is Activity) return context
            context = context.baseContext
        }
        return null
    }
}

// Nebula: the context a dialog over the launcher is built from: the settings
// pages' colours (SettingsContext), so a confirm reads like the sheet beside
// it. In Settings, and before the settings are read, the context as it is.
fun Context.dialogColors(): Context =
    appGraph.preferences.latest?.let { SettingsContext.of(this, it) } ?: this

// show(), for a dialog the launcher may open: a Home press closes it.
fun MaterialAlertDialogBuilder.showTracked(): AlertDialog = create().also {
    OpenDialogs.track(it)
    it.show()
}

// Nebula: for a dialog opened past the phone's lock (AppLock), once it shows:
// it closes when the activity under it goes out of sight (Home, recents, the
// screen off), or whoever opened that again would find it still there with no
// lock asked for. The watch ends with the dialog, as the home screen's
// activity lives on for days and would keep every closed one.
fun ComponentDialog.closeOnStop() = closeOn(Lifecycle.Event.ON_STOP)

private fun ComponentDialog.closeOn(gone: Lifecycle.Event) {
    val screen = (OpenDialogs.ownerOf(context) as? LifecycleOwner)?.lifecycle ?: return
    val watch = LifecycleEventObserver { _, event -> if (event == gone) dismiss() }
    screen.addObserver(watch)
    lifecycle.addObserver(
        LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_DESTROY) screen.removeObserver(watch) }
    )
}

// Nebula: a confirm whose button takes something away for good (Reset,
// Delete, Clear): that button in red. On a dialog already shown, which is
// when its buttons are there.
fun AlertDialog.destructive(which: Int = DialogInterface.BUTTON_POSITIVE): AlertDialog = apply {
    getButton(which)?.setTextColor(context.getColor(R.color.accentRedText))
}

// A text field for a dialog. A bare EditText handed to setView lands flush
// against the dialog's edges with an underline and nothing else; this wraps
// it in the theme's outlined field (the same one the sheets use) and gives it
// the dialog's own 24dp gutter, so a rename dialog reads like the rest of the
// app rather than like a form from 2014.
object DialogField {

    fun wrap(input: EditText): View {
        val context = input.context
        val density = context.resources.displayMetrics.density
        // The field's own hint becomes the floating label; without this the
        // hint would draw twice, once in the box and once on its border.
        val hint = input.hint
        input.hint = null
        // An EditText that arrives with the platform underline keeps it:
        // TextInputLayout only draws its box over a field with no background
        // of its own.
        input.background = null
        // The outlined box draws no inner space of its own for a plain
        // EditText, and the platform padding went with the background:
        // without this the text sits on the border.
        val padH = context.dp(FIELD_PAD_H_DP)
        val padV = context.dp(FIELD_PAD_V_DP)
        input.setPaddingRelative(padH, padV, padH, padV)
        // Names of apps, folders, groups and cards: nothing an autofill
        // service has an answer for.
        input.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
        // Configured here rather than left to the theme's textInputStyle: an
        // EditText built in code arrives wrapped in Material's own edit-text
        // overlay, and a TextInputLayout created from that context does not
        // pick the app's outlined style up.
        val field = TextInputLayout(context).apply {
            this.hint = hint
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            val radius = context.dp(14).toFloat()
            setBoxCornerRadii(radius, radius, radius, radius)
            setBoxStrokeColorStateList(
                AppCompatResources.getColorStateList(context, R.color.text_input_stroke)
            )
            val accent = context.themeColor(android.R.attr.colorAccent)
            hintTextColor = ColorStateList.valueOf(accent)
            defaultHintTextColor = ColorStateList.valueOf(context.getColor(R.color.textSecondary))
            // TextInputLayout is a LinearLayout and casts the child's params
            // to its own; generic ViewGroup params make addView throw.
            addView(
                input,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }
        input.doAfterTextChanged { field.error = null }
        return FrameLayout(context).apply {
            setPadding(context.dp(24), context.dp(8), context.dp(24), 0)
            addView(
                field,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }
    }

    // Nebula: what is wrong with a wrapped field's text, on a line under it
    // until the text changes. The field's own error is a bubble, which lay
    // over the dialog's buttons.
    fun refuse(input: EditText, message: Int) {
        input.requestFocus()
        generateSequence(input.parent) { it.parent }.filterIsInstance<TextInputLayout>().first().error =
            input.context.getString(message)
    }

    private const val FIELD_PAD_H_DP = 16
    private const val FIELD_PAD_V_DP = 14
}

private fun Context.themeColor(attr: Int): Int {
    val typed = obtainStyledAttributes(intArrayOf(attr))
    val color = typed.getColor(0, 0)
    typed.recycle()
    return color
}
