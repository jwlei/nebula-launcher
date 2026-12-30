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

    // Whether one is to be taken without the user, whatever its wallpaper.
    fun unfit(method: CaptureMethod): Boolean = missing(method) || oldFill
}
