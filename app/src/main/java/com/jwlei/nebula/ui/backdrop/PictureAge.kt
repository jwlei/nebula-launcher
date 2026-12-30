package com.jwlei.nebula.ui.backdrop

// Nebula: the picture Backdrop blurs beside the screen and the wallpaper as
// they are now (BackdropAge.of). taken: there is one. fits: of a screen of
// this size. earlier: of an earlier wallpaper. oldFill: its bars were painted
// over in an earlier way (BarFill). Pure, for tests.
internal class PictureAge(
    private val taken: Boolean,
    private val fits: Boolean = true,
    private val earlier: Boolean = false,
    private val oldFill: Boolean = false
) {

    // What Settings says is wrong with it.
    enum class Fault { MISSING, OUTDATED }

    // One of another size (turned sideways, a foldable's other screen) fills
    // this one meanwhile (PictureFit). The accessibility service takes a new
    // one by itself; for the screen capture it will do, as the user would have
    // to be asked at every turn.
    fun missing(method: CaptureMethod): Boolean = !taken || (!fits && method == CaptureMethod.SERVICE)

    fun fault(method: CaptureMethod): Fault? = when {
        missing(method) -> Fault.MISSING
        earlier -> Fault.OUTDATED
        else -> null
    }

    // What the home screen does about it. TAKE: a new one, by itself. NOTICE:
    // the new wallpaper's notification asks (WallpaperNotice).
    enum class Step { NONE, NOTICE, TAKE }

    // changed: another wallpaper since the home screen came up. The screen
    // capture takes none by itself, so whatever else is wrong with the picture,
    // a new wallpaper is asked about.
    fun step(method: CaptureMethod, changed: Boolean): Step {
        val replaced = taken && (earlier || changed)
        return when {
            method == CaptureMethod.SERVICE && (missing(method) || oldFill) -> Step.TAKE
            replaced -> Step.NOTICE
            else -> Step.NONE
        }
    }
}
