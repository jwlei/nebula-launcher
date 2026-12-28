package com.supernova.launcher.ui.settings.preview

// Nebula: how the Folders preview shows its folder (FolderStage) in the room
// it has (FolderRoom): at rest the part the changed row is about, large enough
// to judge, enlarged the whole of it.
internal data class FolderShot(
    // How many of the window's rows, null for all it opens with.
    val rows: Int?,
    val icon: Icon,
    // Drawn as large as it fits, up to this many times its own size.
    val most: Float = 1f,
    // Else at its own size, from this corner of the window on.
    val corner: Corner? = null
) {
    // Where the folder's icon stands: beside its window, where the settings
    // open the window from it, on its own, or nowhere.
    enum class Icon { BESIDE, OPENS, ALONE, NONE }

    enum class Corner { TOP, FOOT }

    companion object {
        val WHOLE = FolderShot(rows = null, Icon.OPENS)

        // fullScreen: the window is the whole screen, or a panel over it,
        // which no part of it tells.
        fun of(lead: FolderLead, fullScreen: Boolean): FolderShot = when {
            lead == FolderLead.ICON -> FolderShot(rows = null, Icon.ALONE, most = ICON_MOST)
            fullScreen || lead == FolderLead.COUNT -> FolderShot(rows = null, Icon.BESIDE)
            lead == FolderLead.PLACE -> FolderShot(rows = 1, Icon.OPENS, most = PLACE_MOST)
            lead == FolderLead.EDGES -> FolderShot(rows = null, Icon.NONE, corner = Corner.TOP)
            lead == FolderLead.FOOT -> FolderShot(rows = null, Icon.NONE, corner = Corner.FOOT)
            lead == FolderLead.BEHIND -> FolderShot(rows = 1, Icon.NONE, most = BEHIND_MOST)
            else -> FolderShot(rows = 2, Icon.BESIDE)
        }

        private const val ICON_MOST = 2.25f

        // One over its icon is no larger than one above it.
        private const val PLACE_MOST = 0.75f

        // Leaves about half of the card to what is behind the window.
        private const val BEHIND_MOST = 0.7f
    }
}
