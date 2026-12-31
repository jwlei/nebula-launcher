package com.jwlei.nebula.ui

import com.jwlei.nebula.data.SettingEnumSerializer

// How an opened folder presents: the classic anchored window card, or a
// full-screen immersive sheet over a dimmed scrim.
@kotlinx.serialization.Serializable(with = FolderMode.Names::class)
enum class FolderMode {
    WINDOW,
    IMMERSIVE;

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<FolderMode>("FolderMode", entries, WINDOW)

    companion object {
        fun fromName(name: String): FolderMode = Names.parse(name)
    }
}

// How folder content moves when it overflows: vertical scrolling or
// horizontal paging.
// Nebula: and the other two: pages turned up and down, and scrolling
// sideways. The first two keep the names they are stored under. paged: it
// comes to rest on a page; vertical: it moves up and down.
@kotlinx.serialization.Serializable(with = FolderScroll.Names::class)
enum class FolderScroll(val paged: Boolean, val vertical: Boolean) {
    VERTICAL(paged = false, vertical = true),
    HORIZONTAL(paged = true, vertical = false),
    VERTICAL_PAGES(paged = true, vertical = true),
    HORIZONTAL_SCROLL(paged = false, vertical = false);

    fun with(paged: Boolean = this.paged, vertical: Boolean = this.vertical): FolderScroll =
        entries.first { it.paged == paged && it.vertical == vertical }

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<FolderScroll>("FolderScroll", entries, HORIZONTAL)

    companion object {
        fun fromName(name: String): FolderScroll = Names.parse(name)
    }
}
