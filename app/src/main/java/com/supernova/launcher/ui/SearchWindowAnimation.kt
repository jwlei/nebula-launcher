package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.SettingEnumSerializer
import kotlinx.serialization.Serializable

// Nebula: how a floating search window comes (Settings > Animations > Search
// window animation). FADE is each window style's own motion
// (SearchWindowMotion); BAR grows the window out of the home screen's search
// bar and closes it back in there, where it can (SearchBarGrow). Kept in
// SearchBarConfig, as LauncherPrefs has no room.
@Serializable(with = SearchWindowAnimation.Names::class)
enum class SearchWindowAnimation {
    FADE,
    BAR;

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<SearchWindowAnimation>("SearchWindowAnimation", entries, FADE)

    companion object {
        fun of(prefs: LauncherPrefs): SearchWindowAnimation =
            SearchBarConfig.decode(prefs.searchBarConfig).windowAnimation

        // The search bar settings with this choice in them.
        fun with(searchBarConfig: String, animation: SearchWindowAnimation): String =
            SearchBarConfig.decode(searchBarConfig).copy(windowAnimation = animation).encode()
    }
}
