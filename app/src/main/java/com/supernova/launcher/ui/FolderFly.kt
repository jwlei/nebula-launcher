package com.supernova.launcher.ui

// Nebula: Apps fly out. The apps the folder's icon shows fly from their places
// in it to their tiles in the window, whose plate grows from the icon behind
// them; the others, the labels and the name fade in. Closing flies them back.
internal class FolderFly(scene: FolderScene, private var plan: List<FolderFlight>) :
    FolderStaged(scene, FlyTimes.openMs(plan.size), FlyTimes.CLOSE_MS, pictures = false) {

    private class Flown(val by: FolderFlight, val ghost: FolderGhosts.Ghost) {
        var at = 0f
        var from = 0f
    }

    private val times = FlyTimes(Motion.OUT::getInterpolation)
    private val cut = FolderCardCut(card, scene.icon, scene.cornerPx)
    private val ghosts = FolderGhosts(scene)
    private var flown = emptyList<Flown>()
    private var others = emptyList<FolderScene.Tile>()

    private var plate = 0f
    private var rest = 0f
    private var fromPlate = 0f
    private var fromRest = 0f

    override val shaped: Boolean get() = plate >= FolderUnfold.SHAPED_AT

    init {
        cut.clip()
    }

    override fun start() = take()

    override fun opening(ms: Float) {
        plate = times.plate(ms)
        rest = times.rest(ms)
        flown.forEach { it.at = times.app(ms, it.by.nth) }
        show()
    }

    override fun unclip() = cut.unclip()

    override fun putBack() = ghosts.clear()

    override fun leave(fromOpen: Boolean) {
        if (fromOpen) {
            plan = scene.flying()
            take()
            flown.forEach { it.at = 1f }
        }
        flown.forEach { it.from = it.at }
        fromPlate = plate
        fromRest = rest
        cut.clip()
    }

    override fun leaving(done: Float) {
        val left = times.left(done)
        plate = fromPlate * left
        rest = fromRest * times.restLeft(done)
        flown.forEach { it.at = it.from * left }
        show()
    }

    private fun take() {
        val tiles = scene.apps.tiles()
        val byId = tiles.associateBy { it.id }
        flown = plan.mapNotNull { flight ->
            byId[flight.id]?.let { Flown(flight, FolderGhosts.Ghost(it, whole = false)) }
        }
        others = tiles - flown.map { it.ghost.tile }.toSet()
        ghosts.show(flown.map { it.ghost })
    }

    private fun show() {
        cut.show(plate, plate, restX, restY)
        ghosts.place(restX, restY)
        scene.apps.beside.forEach { ghosts.fade(it, rest) }
        others.filter(scene.apps::holds).forEach { ghosts.fade(it.view, rest) }
        flown.filter { ghosts.has(it.ghost) }.forEach(::fly)
    }

    private fun fly(app: Flown) {
        val ghost = app.ghost
        val back = 1f - app.at
        ghost.dx = (scene.icon.x + app.by.x - ghost.x) * back
        ghost.dy = (scene.icon.y + app.by.y - ghost.y) * back
        ghost.scale = mix(app.by.side / ghost.tile.icon.width.coerceAtLeast(1), 1f, app.at)
        ghost.turn = app.by.turn * back
        ghosts.fade(ghost.tile.label, times.label(app.at))
    }
}
