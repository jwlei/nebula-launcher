package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.FolderLook
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SwipeIcon
import com.jwlei.nebula.data.withFolders
import com.jwlei.nebula.data.withLabels
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing

// Nebula (F2): one folder's settings as it is drawn: its own values where it
// has them (FolderLook), else the Folders page's. All that draws a folder
// reads the prefs this gives: the card and its spacing (FolderPopup,
// FolderSpacing), its icon size and labels (FolderMemberAdapter),
// close-on-launch, the name and count, and scrolling.
object FolderLooks {

    // The folders with a look of their own, by id: placed ones (home) and
    // drawer groups (drawer).
    data class Owned(val home: Map<String, FolderLook>, val drawer: Map<String, FolderLook>) {
        val count: Int get() = home.size + drawer.size
    }

    // The Folders page's own way of opening (F3).
    fun page(prefs: LauncherPrefs): FolderLook = DrawerExtras.of(prefs).folderPage

    // How the folder opens, and where on its card the name goes: its own way,
    // else the page's.
    fun opening(prefs: LauncherPrefs, own: FolderLook?): FolderLook {
        val look = FolderLook.of(own).over(page(prefs))
        return look.copy(nameAt = look.nameAt ?: DrawerExtras.of(prefs).folderNameAt)
    }

    fun prefs(prefs: LauncherPrefs, own: FolderLook?): LauncherPrefs =
        own?.takeUnless { it.isDefault }?.let { spaced(applied(prefs, it), it) } ?: prefs

    // What the folder's icon is drawn from: the Folders page's, but for its
    // own arrangement of its apps, which wins over Prioritize first icon too.
    // Its window's own colours stay out of it: the plate's are every folder's.
    fun iconPrefs(prefs: LauncherPrefs, own: FolderLook?): LauncherPrefs {
        val apps = own?.iconApps ?: return prefs
        return prefs.withFolders { copy(folderPreviewStyle = apps.style, folderPrioritizeFirst = apps.firstLarger) }
    }

    // What the folder's icon shows while Swipe to open folder is on: its own
    // choice, else the page's.
    fun swipeIcon(prefs: LauncherPrefs, own: FolderLook?): SwipeIcon =
        FolderLook.of(own).over(page(prefs)).swipeIcon ?: SwipeIcon.FIRST_APP

    // The look with that picked in its Edit sheet; the page's own is no
    // choice of its own, so the folder follows the page again.
    fun withSwipeIcon(prefs: LauncherPrefs, own: FolderLook?, icon: SwipeIcon): FolderLook =
        FolderLook.of(own).copy(swipeIcon = icon.takeIf { it != swipeIcon(prefs, null) })

    // How large a folder's icons are, by the prefs it is drawn with.
    fun iconScale(prefs: LauncherPrefs): Float =
        if (prefs.folders.folderMatchDesktop) prefs.icons.iconScale else prefs.folders.folderIconScale

    private fun spaced(prefs: LauncherPrefs, look: FolderLook): LauncherPrefs {
        val spaced = prefs.withFolders {
            copy(
                folderPaddingH = look.paddingH ?: prefs.folders.folderPaddingH,
                folderPaddingV = look.paddingV ?: prefs.folders.folderPaddingV,
                folderMarginH = look.marginH ?: prefs.folders.folderMarginH,
                folderMarginV = look.marginV ?: prefs.folders.folderMarginV
            )
        }
        if (look.marginH == null && look.marginV == null) return spaced
        // Nebula: its own margins over the Folders page's Padding rows
        // (FolderSpacing.of), which then read the prefs set above.
        return SurfaceSpacing.with(spaced, SurfaceId.FOLDER) {
            it.copy(
                paddingSide = it.paddingSide.takeIf { look.marginH == null },
                paddingTop = it.paddingTop.takeIf { look.marginV == null },
                paddingBottom = it.paddingBottom.takeIf { look.marginV == null }
            )
        }
    }

    private fun applied(prefs: LauncherPrefs, look: FolderLook): LauncherPrefs {
        val styled = iconPrefs(FolderOwnStyle.prefs(prefs, look), look)
        return styled
            .withFolders {
                copy(
                    folderIconScale = look.iconScale ?: prefs.folders.folderIconScale,
                    folderMatchDesktop = look.matchIcons ?: prefs.folders.folderMatchDesktop,
                    folderLabels = look.labels ?: prefs.folders.folderLabels,
                    folderLabelAt = look.labelAt ?: prefs.folders.folderLabelAt,
                    folderCloseOnLaunch = look.closeOnLaunch ?: prefs.folders.folderCloseOnLaunch,
                    folderShowName = look.showName ?: prefs.folders.folderShowName,
                    folderShowCount = look.showCount ?: prefs.folders.folderShowCount,
                    folderScroll = look.scroll ?: prefs.folders.folderScroll,
                    folderColumns = look.columnsSet ?: prefs.folders.folderColumns
                )
            }
            .withLabels { copy(labelConfig = labels(prefs, look.labelStyle)) }
    }

    // The Folders page's label style with the folder's own values over it.
    private fun labels(prefs: LauncherPrefs, own: LabelOverride?): String {
        if (own == null || own.isEmpty()) return prefs.labels.labelConfig
        val config = LabelConfig.decode(prefs.labels.labelConfig)
        val page = config.stored(LabelContext.FOLDER)
        val merged = LabelOverride(
            size = own.size ?: page.size,
            font = own.font ?: page.font,
            shadow = own.shadow ?: page.shadow,
            singleLine = own.singleLine ?: page.singleLine,
            shadowColor = own.shadowColor ?: page.shadowColor,
            shadowStrength = own.shadowStrength ?: page.shadowStrength
        )
        return config.with(LabelContext.FOLDER, merged).encode()
    }
}
