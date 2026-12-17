package com.supernova.launcher.ui.theme

// Nebula: a surface drawn as another picked for it (StyleConfig.sameAs)
// while it has no style of its own, in place of its kind's: the drawer dock
// as the home dock. Picked on the surface's Own style row (SurfaceRows).

// The surface it follows: the one picked for it, else the one it always
// follows (SurfaceId.follows), if any.
fun StyleConfig.source(id: SurfaceId): SurfaceId? = pickedFor(id) ?: id.follows

// The surface it is drawn as, the resolver giving it that one's look whole
// (Styles); null for none picked, or while it has a style of its own.
fun StyleConfig.shownAs(id: SurfaceId): SurfaceId? = pickedFor(id)?.takeIf { !isOwn(id) }

// Whether following on from one surface comes to another.
fun StyleConfig.leadsTo(from: SurfaceId, to: SurfaceId): Boolean {
    val seen = mutableSetOf<SurfaceId>()
    var at: SurfaceId? = from
    while (at != null && seen.add(at)) {
        if (at == to) return true
        at = sameAs[at] ?: at.follows
    }
    return false
}

// Drawn as another (target), or as before with null: no style of its own
// either way, the one it kept stored for when it has one again.
fun StyleConfig.withSameAs(id: SurfaceId, target: SurfaceId?): StyleConfig =
    withOwn(id, false).copy(sameAs = if (target == null) sameAs - id else sameAs + (id to target))

// A pick that would come round to the surface again is none.
private fun StyleConfig.pickedFor(id: SurfaceId): SurfaceId? = sameAs[id]?.takeIf { !leadsTo(it, id) }
