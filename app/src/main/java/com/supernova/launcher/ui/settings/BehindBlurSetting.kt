package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: Blur what's behind, for a surface that can blur the icons and the
// drawer behind it as well as the wallpaper (BehindSurface): a folder's
// card, the popup menu. Off, it blurs the wallpaper alone. Kept in the style
// config (StyleConfig.wallpaperBlurOnly), on by default.
object BehindBlurSetting {
    fun toggle(viewModel: LauncherViewModel, surface: SurfaceId): SettingItem.Toggle = SettingItem.Toggle(
        R.string.blur_behind,
        get = { surface !in StyleConfig.decode(it.styleConfig).wallpaperBlurOnly },
        set = { on ->
            val config = StyleConfig.decode(viewModel.state.value.prefs.styleConfig)
            val only = if (on) config.wallpaperBlurOnly - surface else config.wallpaperBlurOnly + surface
            viewModel.set(Pref.styleConfig, config.copy(wallpaperBlurOnly = only).encode())
        },
        subtitle = R.string.blur_behind_note
    )
}
