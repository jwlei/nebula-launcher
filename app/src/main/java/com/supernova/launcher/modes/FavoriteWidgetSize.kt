package com.supernova.launcher.modes

import android.app.Activity
import android.view.View
import androidx.core.view.isVisible
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.databinding.DialogDesktopGridBinding
import com.supernova.launcher.ui.StepperSpeech
import com.supernova.launcher.ui.Steppers
import com.supernova.launcher.ui.TouchRoom
import com.supernova.launcher.ui.dialogColors
import com.supernova.launcher.ui.showTracked

// How many rows and columns of the favorites a widget takes, on the grid
// dialog's steppers. In a list it has the whole width, so only its rows.
object FavoriteWidgetSize {

    private const val MAX_COLS = 8

    fun show(activity: Activity, widget: FavoriteWidget, inGrid: Boolean, onPicked: (FavoriteWidget) -> Unit) {
        val colors = activity.dialogColors()
        val binding = DialogDesktopGridBinding.inflate(android.view.LayoutInflater.from(colors))
        binding.gridPreviewBox.isVisible = false
        binding.subgridRow.isVisible = false
        (binding.colsDown.parent as View).isVisible = inGrid
        var now = widget
        fun set(cols: Int = now.cols, rows: Int = now.rows): Boolean {
            if (cols !in 1..MAX_COLS || rows !in 1..FavoriteWidgets.MAX_ROWS) return false
            now = now.copy(cols = cols, rows = rows)
            StepperSpeech.show(binding.colsValue, "%d".format(cols))
            StepperSpeech.show(binding.rowsValue, "%d".format(rows))
            return true
        }
        set()
        Steppers.hold(binding.rowsUp, { set(rows = now.rows + 1) })
        Steppers.hold(binding.rowsDown, { set(rows = now.rows - 1) })
        Steppers.hold(binding.colsUp, { set(cols = now.cols + 1) })
        Steppers.hold(binding.colsDown, { set(cols = now.cols - 1) })
        StepperSpeech.grid(binding)
        TouchRoom.grid(binding)
        MaterialAlertDialogBuilder(colors)
            .setTitle(widget.label)
            .setView(binding.root)
            .setPositiveButton(R.string.save) { _, _ -> onPicked(now) }
            .setNegativeButton(R.string.cancel, null)
            .showTracked()
    }
}
