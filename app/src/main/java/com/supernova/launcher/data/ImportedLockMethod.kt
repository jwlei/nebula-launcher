package com.supernova.launcher.data

// Nebula: Root as the way to lock the screen (RootLock) is only ever picked
// by hand, under Advanced on the Gestures page. A backup that holds it, from
// this phone or another, brings the default instead, unless Root is what is
// in use here already.
internal object ImportedLockMethod {

    fun applied(imported: LauncherPrefs, here: LauncherPrefs): LauncherPrefs =
        if (imported.lockMethod == LockMethod.ROOT && here.lockMethod != LockMethod.ROOT) {
            imported.copy(lockMethod = LauncherPrefs().lockMethod)
        } else {
            imported
        }
}
