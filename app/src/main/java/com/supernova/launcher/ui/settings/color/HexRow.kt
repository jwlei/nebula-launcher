package com.supernova.launcher.ui.settings.color

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.widget.EditText
import android.widget.Toast
import com.supernova.launcher.R
import com.supernova.launcher.databinding.ViewColorPickerBinding

// Nebula: the picker's hex field and its copy and paste buttons. A colour
// typed (once whole, applies) or pasted goes to onHex, which says whether it
// read as one.
internal class HexRow(
    private val context: Context,
    binding: ViewColorPickerBinding,
    private val onHex: (text: String, live: Boolean) -> Boolean
) {
    private val field: EditText = binding.colorHex
    private var updating = false

    init {
        field.filters = arrayOf(InputFilter.LengthFilter(LENGTH), InputFilter { source, start, end, _, _, _ ->
            val kept = source.subSequence(start, end).filter(::isHex)
            if (kept.length == end - start) null else kept.toString().uppercase()
        })
        field.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                val text = s?.toString().orEmpty()
                if (!updating && applies(text, done = false)) onHex(text, true)
            }
        })
        // Nebula: six digits wait for the keyboard's Done, as they may be
        // the start of eight; false lets the keyboard close as usual.
        field.setOnEditorActionListener { _, _, _ ->
            val text = field.text.toString()
            if (applies(text, done = true)) onHex(text, false)
            false
        }
        binding.colorCopy.setOnClickListener { copy() }
        binding.colorPaste.setOnClickListener { paste() }
    }

    // The colour made elsewhere, shown unless it is being typed.
    fun show(hex: String) {
        if (field.hasFocus()) return
        updating = true
        field.setText(hex)
        updating = false
    }

    fun stopTyping() = field.clearFocus()

    private fun copy() {
        clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.color_hex), field.text))
        // Android 13 and up say so themselves.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(context, R.string.color_copied, Toast.LENGTH_SHORT).show()
        }
    }

    private fun paste() {
        val text = clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)
        stopTyping()
        if (text == null || !onHex(text.toString(), false)) {
            Toast.makeText(context, R.string.color_paste_none, Toast.LENGTH_SHORT).show()
        }
    }

    private val clipboard: ClipboardManager get() = context.getSystemService(ClipboardManager::class.java)

    private fun isHex(c: Char): Boolean = c == '#' || c.isDigit() || c.uppercaseChar() in 'A'..'F'

    internal companion object {
        // "#AARRGGBB"
        private const val LENGTH = 9
        private const val RGB_DIGITS = 6
        private const val ARGB_DIGITS = 8

        // Nebula: whether typed text is a whole colour to apply. Eight
        // digits are at once; six only when typing is done, or "#80FF0000"
        // would be saved as an opaque #80FF00 on its way there.
        fun applies(text: String, done: Boolean): Boolean {
            val digits = text.trim().removePrefix("#").length
            return digits == ARGB_DIGITS || (done && digits == RGB_DIGITS)
        }
    }
}
