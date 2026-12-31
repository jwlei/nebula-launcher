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
    // the new wallpaper's notification asks (WallpaperNotice). PROMPT: Android's
    // own question comes up at once (ScreenCapture).
    enum class Step { NONE, NOTICE, PROMPT, TAKE }

    // changed: another wallpaper since the home screen came up. The screen
    // capture takes none by itself, so whatever else is wrong with the picture,
    // a new wallpaper is asked about: by Android's question the first time, and
    // once that has been up for this wallpaper (prompted) by the notification,
    // so a no is not asked again at every return home.
    fun step(method: CaptureMethod, changed: Boolean, prompted: Boolean): Step {
        val replaced = taken && (earlier || changed)
        return when {
            method == CaptureMethod.SERVICE && (missing(method) || oldFill) -> Step.TAKE
            method != CaptureMethod.SERVICE && taken && earlier && !prompted -> Step.PROMPT
            replaced -> Step.NOTICE
            else -> Step.NONE
        }
    }
}
