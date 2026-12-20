package com.supernova.launcher.ui.settings.preview

// Nebula: the App animation preview's clock against the Animation speed
// setting. The launcher's own part of an open (Circle's fill, the lifted
// icon) runs at that speed, as LauncherActivity runs it (Animations); what
// the system plays (the window's reveal, zoom or fade) at its own.
internal object LaunchPreviewTime {

    // The speed the launcher plays at: its own part takes factor times as long.
    const val NORMAL = 1f

    // `o` ms into the preview is this far into the normal-speed timeline;
    // at no length at all (animations off), all the way.
    fun atNormal(o: Long, factor: Float): Float = if (factor <= 0f) Float.MAX_VALUE else o / factor

    // A normal-speed length played at factor.
    fun scaled(ms: Float, factor: Float): Long = (ms * factor).toLong().coerceAtLeast(0L)

    // How far through a length the preview is; done at once for none.
    fun fraction(o: Long, duration: Long): Float =
        if (duration <= 0L) 1f else (o / duration.toFloat()).coerceIn(0f, 1f)

    // The pill to play it at normal speed: only when the setting is another.
    fun offersNormal(factor: Float): Boolean = factor != NORMAL
}
