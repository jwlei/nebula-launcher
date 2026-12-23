package com.supernova.launcher.ui

import android.content.ContentResolver
import android.net.Uri
import java.io.OutputStream

// Nebula: the file an export was given, emptied first. Opened plainly, since
// Android 10 a longer file picked to be written over keeps its own end after
// the new text, and such a backup or theme can't be read. A provider that
// knows no "wt" is asked the plain way.
fun ContentResolver.openForExport(uri: Uri): OutputStream {
    val emptied = runCatching { openOutputStream(uri, "wt") }.getOrNull()
    return checkNotNull(emptied ?: openOutputStream(uri, "w")) { "can't open the file" }
}
