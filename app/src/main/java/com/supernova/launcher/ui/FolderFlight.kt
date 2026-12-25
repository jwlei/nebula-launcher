package com.supernova.launcher.ui

// Nebula: Apps fly out's plan, pure so it is tested: which apps fly, from
// where in the folder's icon, and when.
//
// id: the app's. x, y: its middle from the icon's middle and side its size, in
// px as the icon is shown; turn in degrees. nth: how many leave before it.
internal data class FolderFlight(
    val id: String, val x: Float, val y: Float, val side: Float, val turn: Float, val nth: Int
) {
    // The apps an icon draws now, those underneath first. of: how many it was
    // given, some of which its arrangement may have no place for. widthPx: the
    // icon as it is shown.
    class Shown(val apps: List<IndexedValue<FolderIconApps.App>>, val of: Int, val widthPx: Float)

    companion object {
        // Past this many the rest only fade.
        const val MOST = 9

        // In the order they are drawn. inIcon: the apps the icon was given, by
        // id, in its order; not as many as it has says one of them has no
        // picture, and which stands where is not known: none fly.
        fun of(inIcon: List<String>, shown: Shown?): List<FolderFlight> {
            if (shown == null || inIcon.size != shown.of) return emptyList()
            return shown.apps.filter { (index, _) -> index < MOST }.map { (index, app) ->
                FolderFlight(
                    inIcon[index], app.x * shown.widthPx, app.y * shown.widthPx, app.side * shown.widthPx,
                    Math.toDegrees(app.turn).toFloat(), index
                )
            }
        }
    }
}

// When: every app takes APP_MS, each APART_MS after the one before; the plate
// goes with the first, and what doesn't fly fades in between.
internal class FlyTimes(private val ease: (Float) -> Float) {

    fun plate(ms: Float): Float = app(ms, 0)
    fun app(ms: Float, nth: Int): Float = partOf(ms, APART_MS * nth, APART_MS * nth + APP_MS, ease)
    fun rest(ms: Float): Float = partOf(ms, REST_FROM, REST_TO)

    // A label comes with the end of its app's flight.
    fun label(app: Float): Float = partOf(app, LABEL_FROM, 1f)

    // The close: all of them back together, what doesn't fly gone first.
    fun left(done: Float): Float = 1f - ease(done)
    fun restLeft(done: Float): Float = 1f - partOf(done, 0f, REST_GONE)

    companion object {
        const val CLOSE_MS = 220L
        private const val LEAST_MS = 300L
        private const val APP_MS = 240f
        private const val APART_MS = 15f
        private const val REST_FROM = 135f
        private const val REST_TO = 270f
        // Before the plate has closed in on them: it is quick at first.
        private const val REST_GONE = 0.2f
        private const val LABEL_FROM = 0.7f

        // Until the last one has landed.
        fun openMs(flying: Int): Long =
            maxOf(LEAST_MS, (APP_MS + APART_MS * (flying - 1)).toLong())
    }
}
