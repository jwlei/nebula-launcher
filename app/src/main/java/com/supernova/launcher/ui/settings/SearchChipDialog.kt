package com.supernova.launcher.ui.settings

import android.content.Context
import android.content.DialogInterface
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.search.CustomSearchChip
import com.supernova.launcher.ui.DialogField

// The name and address of one of the user's own "Search with" providers.
internal object SearchChipDialog {

    // chip: the one to edit, null for a new one, which can't be removed.
    fun show(context: Context, chip: CustomSearchChip?, onRemove: () -> Unit, onDone: (CustomSearchChip) -> Unit) {
        val name = EditText(context).apply {
            setHint(R.string.edit_name)
            setSingleLine()
            setText(chip?.name)
        }
        val url = EditText(context).apply {
            setHint(R.string.search_web_custom_url)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            setSingleLine()
            setText(chip?.template ?: "https://")
            setSelection(length())
        }
        val fields = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(DialogField.wrap(name))
            addView(DialogField.wrap(url))
        }
        val builder = MaterialAlertDialogBuilder(context)
            .setTitle(R.string.search_web_custom_title)
            .setMessage(R.string.search_web_custom_message)
            .setView(ScrollView(context).apply { addView(fields) })
            .setPositiveButton(R.string.ok, null)
            .setNegativeButton(R.string.cancel, null)
        if (chip != null) builder.setNeutralButton(R.string.remove) { _, _ -> onRemove() }
        val dialog = builder.show()
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
            val label = name.text.toString().trim()
            val template = url.text.toString().trim()
            when {
                label.isEmpty() -> name.showError(R.string.group_name_required)
                !CustomSearchChip.isValidTemplate(template) -> url.showError(R.string.search_chip_invalid)
                else -> {
                    onDone(CustomSearchChip(label, template, chip?.enabled ?: true))
                    dialog.dismiss()
                }
            }
        }
    }

    private fun EditText.showError(message: Int) {
        requestFocus()
        error = context.getString(message)
    }
}
