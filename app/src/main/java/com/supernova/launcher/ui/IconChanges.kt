package com.supernova.launcher.ui

// Nebula: the packages whose icons alone were drawn anew (an app updated, or
// edited), each with how many times: beside LauncherUiState.iconGeneration,
// which has every icon drawn again. Counted, as a screen may see only the last
// of several states: since tells it all it missed.
data class IconChanges(private val times: Map<String, Int> = emptyMap()) {

    operator fun plus(packages: Set<String>) =
        IconChanges(times + packages.associateWith { (times[it] ?: 0) + 1 })

    fun since(last: IconChanges): Set<String> = BadgeDiff.changedKeys(last.times, times)
}
