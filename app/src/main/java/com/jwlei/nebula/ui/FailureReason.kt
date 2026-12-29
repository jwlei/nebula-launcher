package com.jwlei.nebula.ui

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.imports.UnreadableBackupException

// Why something failed, for the end of a "... failed: %s" message. Only an
// unreadable backup has its reason in the user's language: any other is the
// system's own text.
internal fun Throwable.reason(context: Context): String = when (this) {
    is UnreadableBackupException -> context.getString(reason)
    else -> message ?: context.getString(R.string.failure_unknown)
}
