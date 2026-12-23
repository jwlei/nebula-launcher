package com.supernova.launcher.onboarding

import com.supernova.launcher.data.LauncherItem

// Nebula: whether the home screen is still the one the first run planted, so
// a new grid may plant it again. A first run opened again after the user
// left it part way (Home, then the screen recreated) could otherwise build
// the layout over icons they had moved, added, removed or edited since. The
// ids are new on every build and the names follow the language, so neither
// counts.
internal object PlantedLayout {

    fun isPlanted(current: List<LauncherItem>, planted: List<LauncherItem>): Boolean =
        current.isNotEmpty() && current.size == planted.size &&
            current.map { place(it) }.toSet() == planted.map { place(it) }.toSet()

    // The same for either screen's layout, the phone's or the tablet's: a
    // foldable opened part way through the first run asks on the other screen
    // than the one it was planted for. plantedFor builds it (tablet or not).
    fun isPlantedForEither(
        current: List<LauncherItem>,
        plantedFor: (tablet: Boolean) -> List<LauncherItem>
    ): Boolean = listOf(false, true).any { isPlanted(current, plantedFor(it)) }

    private fun place(item: LauncherItem): LauncherItem = item.copy(id = "", label = "")
}
