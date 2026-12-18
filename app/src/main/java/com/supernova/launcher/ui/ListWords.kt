package com.supernova.launcher.ui

import android.content.Context
import android.icu.text.ListFormatter

// Nebula: names in a row, joined as the app's language joins a list ("A, B
// and C", "A、B和C") rather than always with ", ". Empty for none.
object ListWords {

    fun join(context: Context, items: List<CharSequence>): String =
        ListFormatter.getInstance(context.resources.configuration.locales[0]).format(items)
}
