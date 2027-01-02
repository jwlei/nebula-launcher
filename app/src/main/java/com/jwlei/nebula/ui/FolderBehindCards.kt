package com.jwlei.nebula.ui

// Nebula: what lies behind the open folder (FolderBehind), handed from one card
// to the next. A folder inside opens as the outer card closes, and Back does
// the same the other way: with a shade each, one fading out while the other
// came in, the background flashed bright between them. One still on its way
// out is kept as it stands instead, and goes on to the new folder's amounts.
internal class FolderBehindCards(private val make: (FolderBehind.Strength) -> Shade) {

    interface Shade {
        val isUp: Boolean
        fun show()
        fun fadeIn(durationMs: Long)
        fun fadeOut(durationMs: Long)

        // As faded out, but up still, to fade in again.
        fun clear(durationMs: Long)
        fun dismiss()

        // Stays as it is now until it fades in to these amounts, or out.
        fun turnTo(strength: FolderBehind.Strength)
    }

    private var last: Card? = null

    // For the folder opening now; null with nothing to darken or blur, and
    // then one on its way out goes on fading.
    fun next(strength: FolderBehind.Strength): Card? {
        if (strength == FolderBehind.Strength.NONE) return null
        val from = last?.takeIf { it.leaving && it.shade.isUp }
        from?.shade?.turnTo(strength)
        from?.isMine = false
        return Card(from?.shade ?: make(strength), isNew = from == null).also { last = it }
    }

    // One folder's hold on the shade. Its closing goes on for a while, and no
    // longer reaches a shade that is another folder's by then.
    inner class Card(internal val shade: Shade, private val isNew: Boolean) {
        internal var leaving = false
            private set

        internal var isMine = true

        fun show() {
            if (isNew) shade.show()
        }

        fun fadeIn(durationMs: Long) {
            if (isMine) shade.fadeIn(durationMs)
        }

        fun clear(durationMs: Long) {
            if (isMine) shade.clear(durationMs)
        }

        fun fadeOut(durationMs: Long) {
            leaving = true
            if (isMine) shade.fadeOut(durationMs)
        }

        fun dismiss() {
            if (isMine) shade.dismiss()
        }
    }
}
