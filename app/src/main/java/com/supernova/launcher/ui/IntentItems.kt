package com.supernova.launcher.ui

import android.content.Intent

// Nebula: an icon that holds an intent (an activity from the picker, a
// shortcut made the old way, one read out of a backup) is started as written.
// GRANTS are the flags that hand a file's access on with it, which no icon
// needs: taken off before the start, so an intent out of someone else's
// backup can't pass a file of Nebula's own to another app.
object IntentItems {
    const val GRANTS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
}
