package com.supernova.launcher.data

// Nebula: what each icon pack's appfilter says of the installed apps, kept once
// read. Change icon asks every pack for one app's icons, and reading ten
// thousand entries of each again for the next app took seconds; the packs
// themselves are too large to keep open (IconPackRepository.BROWSED_PACKS).
// `installed` are the packages worth keeping; one asked for beside them (just
// installed) has its pack read again.
class PackMatches(private val installed: () -> Set<String>) {

    private class Read(val asked: Set<String>, val byApp: Map<String, List<Pair<String, String>>>)

    private val reads = HashMap<String, Read>()

    @Synchronized
    fun entries(
        pack: String,
        app: String,
        read: () -> Map<String, List<Pair<String, String>>>
    ): List<Pair<String, String>> {
        val known = reads[pack]?.takeIf { app in it.asked } ?: run {
            val asked = installed() + app
            Read(asked, read().filterKeys { it in asked }).also { reads[pack] = it }
        }
        return known.byApp[app].orEmpty()
    }

    @Synchronized
    fun forget(pack: String) {
        reads.remove(pack)
    }

    @Synchronized
    fun clear() = reads.clear()
}
