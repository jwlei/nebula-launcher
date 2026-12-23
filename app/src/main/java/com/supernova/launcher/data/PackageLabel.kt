package com.supernova.launcher.data

import android.content.pm.PackageManager

// Nebula: an app's name from its package, in the launcher's own profile;
// null once the app is gone.
internal fun PackageManager.appLabel(packageName: String): CharSequence? =
    runCatching { getApplicationLabel(getApplicationInfo(packageName, 0)) }.getOrNull()
