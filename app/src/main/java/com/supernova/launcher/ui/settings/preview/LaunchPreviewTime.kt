package com.supernova.launcher.ui.settings.preview

// Nebula: the App animation preview's clock against the speeds an open
// really plays at. The launcher's own part (Circle's fill, the lifted icon)
// runs at the Animation speed set, as LauncherActivity runs it (Animations),
// stretched by the system's animator scale as any animator is; what the
// system plays (the window's reveal, zoom, slide or fade) by its transition
// animation scale.
internal object LaunchPreviewTime {

    // How long each part takes against its normal length: 2 is half speed,
    // 0 no animation at all.
    data class Speeds(val own: Float, val system: Float) {
        val normal: Boolean get() = own == NORMAL && system == NORMAL

        // The slower part's, never under normal: how long an open is given.
        val slowest: Float get() = maxOf(own, system, NORMAL)

        // A length the system plays, at its scale.
        fun bySystem(ms: Long): Long = scaled(ms.toFloat(), system)

        companion object {
            val NORMAL_SPEEDS = Speeds(NORMAL, NORMAL)

            // factor: Animations.factor, 0 with animations off.
            fun of(factor: Float, animatorScale: Float, transitionScale: Float): Speeds =
                Speeds(factor * animatorScale, transitionScale)
        }
    }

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

    // The pill to play it at normal speed: only when a part plays at another.
    fun offersNormal(speeds: Speeds): Boolean = !speeds.normal
}
