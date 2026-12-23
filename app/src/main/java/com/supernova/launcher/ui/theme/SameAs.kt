package com.supernova.launcher.ui.theme

// Nebula: a surface drawn as another picked for it (StyleConfig.sameAs),
// once its Custom style is on, in place of the style it has: the drawer dock
// as the home dock. Picked on its Same look as row (SurfaceRows.sameAs).

// The surface it is drawn as, the resolver giving it that one's look whole
// (Styles); null for none picked, or while its Custom style is off.
fun StyleConfig.shownAs(id: SurfaceId): SurfaceId? = pickedFor(id)?.takeIf { isOwn(id) }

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

// Drawn as another (target), or with null as its own style again, which
// stays stored meanwhile. Either way its Custom style is on.
fun StyleConfig.withSameAs(id: SurfaceId, target: SurfaceId?): StyleConfig =
    (if (isOwn(id)) this else withOwn(id, true)).copy(
        sameAs = if (target == null) sameAs - id else sameAs + (id to target)
    )

// Its own style on and started from what it is drawn with: drawn as no
// other surface, and with nothing kept to go back to.
fun StyleConfig.startedFresh(id: SurfaceId): StyleConfig =
    withOwn(id, true, fresh = true).let { it.copy(sameAs = it.sameAs - id, kept = it.kept - id) }

// A pick that would come round to the surface again is none.
private fun StyleConfig.pickedFor(id: SurfaceId): SurfaceId? = sameAs[id]?.takeIf { !leadsTo(it, id) }
