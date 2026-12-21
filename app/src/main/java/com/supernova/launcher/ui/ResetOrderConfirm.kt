package com.supernova.launcher.ui

import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R

// Nebula: Reset custom app order asks first: the order made by drag is
// lost, and nothing brings it back.
object ResetOrderConfirm {
    fun show(context: Context, onReset: () -> Unit) {
        MaterialAlertDialogBuilder(context.dialogColors())
            .setTitle(R.string.reset_order_title)
            .setMessage(R.string.reset_order_message)
            .setPositiveButton(R.string.reset_order_confirm) { _, _ -> onReset() }
            .setNegativeButton(R.string.cancel, null)
            .showTracked()
            .destructive()
    }
}
