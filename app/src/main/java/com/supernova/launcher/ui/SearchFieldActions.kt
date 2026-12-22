package com.supernova.launcher.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.Toast
import com.supernova.launcher.R

// IME_FLAG_NO_PERSONALIZED_LEARNING is applied before focus, so the flag
// is present when the input connection starts. No full-screen keyboard
// (a phone in landscape): the live results stay in view while typing.
internal fun EditText.setSearchImeOptions(privateKeyboard: Boolean) {
    val target = EditorInfo.IME_ACTION_SEARCH or EditorInfo.IME_FLAG_NO_EXTRACT_UI or
        EditorInfo.IME_FLAG_NO_FULLSCREEN or
        (if (privateKeyboard) EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING else 0)
    if (imeOptions != target) imeOptions = target
}

// A calculation's answer, tapped in the results.
internal fun Context.copyCalculation(value: String) {
    getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("calculation", value))
    Toast.makeText(this, R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show()
}
