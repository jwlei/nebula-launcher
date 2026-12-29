package com.jwlei.nebula.data

// Nebula: Root as the way to lock the screen (RootLock) is only ever picked
// by hand, under Advanced on the Gestures page. A backup that holds it, from
// this phone or another, brings the default instead, unless Root is what is
// in use here already.
internal object ImportedLockMethod {

    fun applied(imported: LauncherPrefs, here: LauncherPrefs): LauncherPrefs =
        if (imported.gestures.lockMethod == LockMethod.ROOT && here.gestures.lockMethod != LockMethod.ROOT) {
            imported.withGestures { copy(lockMethod = LauncherPrefs().gestures.lockMethod) }
        } else {
            imported
        }
}
