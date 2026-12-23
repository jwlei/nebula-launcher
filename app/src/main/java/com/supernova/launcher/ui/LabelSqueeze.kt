package com.supernova.launcher.ui

// Nebula: a name a few pixels too wide for its label has its letters set a
// little closer together and shows whole, where the fade (FadingTextView) took
// its last letter: "Firefox Nightly" beside the drawer's letter column. A name
// that is too wide even then keeps its own spacing and fades.
internal object LabelSqueeze {

    // The most a letter moves in, in ems: closer than this, letters touch.
    const val CLOSEST = -0.05f

    // Keeps rounding from pushing the last letter's edge out of the room.
    private const val SLACK_PX = 1f

    // The spacing (in ems, 0 or below) that fits a name into `room`: the name
    // is `natural` wide as it is and `closest` wide with its letters at
    // CLOSEST. Null when that is too wide as well.
    fun spacing(natural: Float, closest: Float, room: Float): Float? {
        val target = room - SLACK_PX
        return when {
            natural <= target -> 0f
            closest > target -> null
            // A line's width goes down evenly as its letters move in.
            else -> CLOSEST * (natural - target) / (natural - closest)
        }
    }
}
