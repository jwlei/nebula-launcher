package com.jwlei.nebula.ui

import android.os.Build
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.PopupWindow
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.annotation.RequiresApi
import com.jwlei.nebula.R

// Nebula: a folder card's window, which knows when it is Back that closes it
// (onBack, run once it has closed). A PopupWindow handles Back itself and
// calls dismiss() for it, the same as a tap outside or a launch does.
//
// Back comes as a key, or on Android 16 (where the app's target opts it in)
// as a callback. The window sees neither before the popup does, so the key is
// told by the popup's own tracking of it, still on as it calls dismiss(), and
// the callback is one registered over the popup's. Code that closes the card
// goes through dismiss(animate), which is never taken for Back.
//
// announceClose: a screen reader is told "Folder closed" as it goes (#650),
// unless something else takes its place (dismissSilently, goBack).
class FolderWindow(
    private val content: View,
    private val onBack: (() -> Unit)?,
    private var announceClose: Boolean = false
) : PopupWindow(content, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, true) {

    init {
        if (onBack != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) listenForBack()
    }

    // Nebula: the card out of sight with what it darkens and blurs, or back: an
    // item taken out of it is on its way to what lies behind. Set by FolderPopup.
    internal var onAside: ((Boolean) -> Unit)? = null

    fun aside(away: Boolean) {
        if (isShowing) onAside?.invoke(away)
    }

    override fun dismiss() = if (backIsPressed()) goBack() else close()

    // Speak while its content still has focus, before dismiss hands the
    // window back to the launcher (#650).
    private fun close() {
        if (announceClose && isShowing) {
            content.announceForAccessibility(content.context.getString(R.string.folder_closed))
        }
        super.dismiss()
    }

    // Launches, replacements and cleanup are not a manual return to the launcher.
    fun dismissSilently(animate: Boolean) {
        announceClose = false
        dismiss(animate)
    }

    // A new touch ends a Back press that was called off (slid off the
    // button), which the popup leaves tracked: the tap is not Back. Every
    // touch goes on to the listener given, which keeps its own clicks.
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    override fun setTouchInterceptor(l: View.OnTouchListener?) = super.setTouchInterceptor(
        l?.let {
            View.OnTouchListener { view, event ->
                if (event.actionMasked == MotionEvent.ACTION_DOWN) content.keyDispatcherState?.reset()
                it.onTouch(view, event)
            }
        }
    )

    private fun goBack() {
        val open = isShowing
        // Back to the folder it was opened from is no return to the launcher.
        if (onBack != null) announceClose = false
        close()
        if (open) onBack?.invoke()
    }

    // Esc too: a popup closes for it as for Back.
    private fun backIsPressed(): Boolean = content.keyDispatcherState?.let { keys ->
        BACK_KEYS.any { keys.isTracking(KeyEvent(KeyEvent.ACTION_UP, it)) }
    } == true

    // As the content is attached, after the popup's own callback: the last
    // one registered is asked first. The keyboard's comes later still, so
    // Back hides the keyboard before it leaves the folder.
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun listenForBack() {
        val callback = OnBackInvokedCallback(::goBack)
        content.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                v.findOnBackInvokedDispatcher()
                    ?.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback)
            }

            override fun onViewDetachedFromWindow(v: View) {
                v.findOnBackInvokedDispatcher()?.unregisterOnBackInvokedCallback(callback)
            }
        })
    }

    private companion object {
        val BACK_KEYS = listOf(KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE)
    }
}
