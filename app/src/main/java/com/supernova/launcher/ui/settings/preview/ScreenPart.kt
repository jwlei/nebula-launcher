package com.supernova.launcher.ui.settings.preview

// Nebula: the part of a preview's card that stands for the phone's screen,
// from its left edge to its right in the card, in px. A dock drawn smaller to
// show whole (DockPreviewColumn) takes less than the card's width: the
// wallpaper is then only there (PreviewPane), the card's own colour beside it,
// so what reaches the screen's edges reaches the wallpaper's and what stands
// off them does so by its share.
internal data class ScreenPart(val left: Float, val right: Float) {

    companion object {
        // Laid out whole pixels, a screen as wide as its card may miss this
        // much of it.
        private const val SLACK_PX = 2f

        // Null where the screen fills a card so wide.
        fun of(card: Int, left: Float, right: Float): ScreenPart? =
            ScreenPart(left, right).takeIf { card - (right - left) > SLACK_PX }

        // How far what lies in the card's corner moves in, to be on the
        // screen's part or beside it and never across its edge. beside: the
        // room between the card's edge and the part's; reach: how far from the
        // card's edge it comes.
        fun shift(beside: Float, reach: Float): Float = if (reach <= beside) 0f else beside
    }
}
