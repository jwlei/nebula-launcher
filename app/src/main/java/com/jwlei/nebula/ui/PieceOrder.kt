package com.jwlei.nebula.ui

// Nebula: moves within the things that stand down a screen, for the app
// drawer's order (DrawerStack) and the home screen's (HomeStack). Pure.
// apps: what fills the room between the others; dock: always under it.
internal class PieceOrder<T>(private val apps: T, private val dock: T) {

    // all with piece dragged to a place among those shown. Dropped over the
    // apps the dock lands right below them, and the apps stop right above it.
    // Those turned off keep their places among the others.
    fun moved(all: List<T>, shown: List<T>, piece: T, to: Int): List<T> {
        if (piece !in shown) return all
        val left = underApps((shown - piece).toMutableList().apply { add(to.coerceIn(0, size), piece) }, piece)
            .iterator()
        return underApps(all.map { if (it in shown) left.next() else it }, dock)
    }

    private fun underApps(order: List<T>, moved: T): List<T> {
        val at = order.indexOf(dock)
        if (at < 0 || at > order.indexOf(apps)) return order
        val (piece, beside, after) = if (moved == apps) Triple(apps, dock, 0) else Triple(dock, apps, 1)
        return (order - piece).toMutableList().apply { add(indexOf(beside) + after, piece) }
    }
}
