package com.supernova.launcher.ui

import android.os.SystemClock
import android.view.View
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.databinding.ViewEditModeBinding

// Nebula: edit mode's remove button, which removes the page at a second tap
// (SecondTap). In between it is red, and the words stand where the dots and
// "+" were. It goes back by itself after a while, and as soon as the row
// shows another page or edit mode closes: the second tap is for the page
// asked about.
internal class EditRemoveButton(private val overlay: ViewEditModeBinding) {

    private val button = overlay.editRemovePage
    private val taps = SecondTap()
    private val lapse = Runnable { rest() }
    private var row: EditRowState? = null

    fun tap(remove: () -> Unit) {
        when (taps.tap(SystemClock.uptimeMillis())) {
            SecondTap.Answer.ASK -> {
                show()
                val again = button.context.getString(R.string.remove_again)
                button.announceForAccessibility(again)
                button.postDelayed(lapse, LAPSE_MS)
            }
            SecondTap.Answer.TOO_SOON -> Unit
            SecondTap.Answer.DO -> {
                rest()
                remove()
            }
        }
    }

    fun show(state: EditRowState) {
        val same = state == row
        row = state
        if (same) show() else rest()
    }

    fun rest() {
        button.removeCallbacks(lapse)
        taps.forget()
        show()
    }

    private fun show() {
        val asking = taps.asking
        button.wear(if (asking) SecondTap.FILL else EditControls.PLAIN)
        val name = if (asking) R.string.remove_again else R.string.remove_page
        button.contentDescription = button.context.getString(name)
        overlay.editRemoveAgain.isVisible = asking
        overlay.editPageDots.visibility = if (asking) View.GONE else View.VISIBLE
        overlay.editAddPage.isVisible = !asking && row?.canAdd == true
    }

    private companion object {
        // Long enough to hear the words and tap again.
        const val LAPSE_MS = 4000L
    }
}
