package com.supernova.launcher.data

import android.content.res.Resources

// Nebula: the phone's own icon shape, which Follow system cuts every icon
// to. Part of the icon disk cache's signature (AppCatalog): changed in the
// phone's settings, the icons kept on disk were still the old shape.
// config_icon_mask is Android's own, with no id an app can name: by its
// name is the only way to it.
@android.annotation.SuppressLint("DiscouragedApi")
internal object SystemIconMask {

    private val id by lazy { Resources.getSystem().getIdentifier("config_icon_mask", "string", "android") }

    fun key(): Int = runCatching { Resources.getSystem().getString(id).hashCode() }.getOrDefault(0)
}
