package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.FolderDirection
import com.jwlei.nebula.data.FolderGrow
import com.jwlei.nebula.data.FolderLook
import com.jwlei.nebula.data.FolderOpen
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withFolders
import com.jwlei.nebula.ui.FolderBehindEffect
import com.jwlei.nebula.ui.FolderMode
import com.jwlei.nebula.ui.FolderOver
import com.jwlei.nebula.ui.settings.FolderStyleRows
import com.jwlei.nebula.ui.settings.FolderGridRows
import com.jwlei.nebula.ui.settings.preview.FolderShot.Corner
import com.jwlei.nebula.ui.settings.preview.FolderShot.Icon
import com.jwlei.nebula.ui.settings.SurfaceTemplate
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import kotlin.test.Test
import kotlin.test.assertEquals

// What of the folder its preview shows for the row changed last.
class PreviewFolderLeadTest {

    private val prefs = LauncherPrefs()

    private fun ledBy(next: LauncherPrefs): FolderLead = PreviewFolderLead().run {
        assertEquals(FolderLead.FOLDER, follow(prefs, null))
        follow(next, null)
    }

    private fun extras(edit: DrawerExtras.() -> DrawerExtras) = DrawerExtras.with(prefs, edit)

    private fun page(look: FolderLook) = extras { copy(folderPage = look) }

    @Test
    fun theRowsAboutWhereItOpens() {
        val centred = !DrawerExtras.of(prefs).folderCentred
        val arrow = !DrawerExtras.of(prefs).folderArrow
        listOf(
            page(FolderLook(direction = FolderDirection.ON_ICON)), page(FolderLook(open = FolderOpen.STATIC)),
            page(FolderLook(grow = FolderGrow.TOP)), extras { copy(folderCentred = centred) },
            extras { copy(folderArrow = arrow) },
            prefs.withFolders { copy(folderMode = FolderMode.entries.first { it != prefs.folders.folderMode }) }
        ).forEach { assertEquals(FolderLead.PLACE, ledBy(it)) }
    }

    @Test
    fun columnsAndRowsShown() {
        assertEquals(FolderLead.COUNT, ledBy(prefs.withFolders { copy(folderColumns = 5) }))
        assertEquals(FolderLead.COUNT, ledBy(page(FolderGridRows.withRows(FolderLook(), 2))))
    }

    @Test
    fun theWindowsEdges() {
        fun room(foot: Int?, top: Int?) = SurfaceSpacing.with(prefs, SurfaceId.FOLDER) {
            it.copy(paddingBottom = foot, paddingTop = top)
        }
        assertEquals(FolderLead.EDGES, ledBy(prefs.withFolders { copy(folderPaddingH = 20) }))
        assertEquals(FolderLead.EDGES, ledBy(SurfaceTemplate.withCorner(prefs, SurfaceId.FOLDER, 4)))
        assertEquals(FolderLead.EDGES, ledBy(room(foot = null, top = 40)))
        assertEquals(FolderLead.FOOT, ledBy(room(foot = 40, top = null)))
    }

    @Test
    fun itsIconAndWhatIsBehindIt() {
        assertEquals(FolderLead.ICON, ledBy(prefs.withFolders {
            copy(folderIconOutline = !prefs.folders.folderIconOutline)
        }))
        assertEquals(FolderLead.ICON, ledBy(extras { copy(folderAppSize = 130) }))
        assertEquals(FolderLead.ICON, ledBy(extras { copy(folderIconPlate = !folderIconPlate) }))
        val blurred = FolderBehindEffect.BLUR.set(prefs, FolderOver.DRAWER, 70)
        assertEquals(FolderLead.BEHIND, ledBy(blurred))
    }

    // Let go of, a bar's value is drawn again as it is stored.
    @Test
    fun itStaysTillSomethingElseIsChangedOrThePageIsLeft() {
        val lead = PreviewFolderLead()
        lead.follow(prefs, null)
        val wide = prefs.withFolders { copy(folderPaddingH = 20) }
        repeat(2) { assertEquals(FolderLead.EDGES, lead.follow(wide, null)) }
        assertEquals(FolderLead.FOLDER, lead.follow(wide.withFolders {
            copy(folderLabels = !wide.folders.folderLabels)
        }, null))
        lead.follow(prefs, null)
        lead.leave()
        assertEquals(FolderLead.FOLDER, lead.now)
        assertEquals(FolderLead.FOLDER, lead.follow(prefs, null))
        assertEquals(FolderLead.EDGES, lead.follow(wide, null))
    }

    @Test
    fun severalAtOnceAreAboutTheWholeFolder() =
        assertEquals(FolderLead.FOLDER, ledBy(prefs.withFolders { copy(folderPaddingH = 20, folderColumns = 5) }))

    @Test
    fun aFoldersOwnPageStartsAnewAndLeadsByItsOwnLook() {
        val lead = PreviewFolderLead()
        fun shown(look: FolderLook) = lead.follow(FolderStyleRows.previewed(prefs, look), look)
        lead.follow(prefs.withFolders { copy(folderPaddingH = 20) }, null)
        assertEquals(FolderLead.FOLDER, shown(FolderLook()))
        assertEquals(FolderLead.ICON, shown(FolderLook(iconPlate = false)))
        // One bar for the top and the foot.
        val tall = FolderLook(iconPlate = false, marginV = 30)
        assertEquals(FolderLead.EDGES, shown(tall))
        assertEquals(FolderLead.PLACE, shown(tall.copy(direction = FolderDirection.ON_ICON)))
    }

    @Test
    fun eachIsShownItsOwnWay() {
        fun shot(lead: FolderLead) = FolderShot.of(lead, fullScreen = false)
        assertEquals(FolderShot(rows = 2, Icon.BESIDE), shot(FolderLead.FOLDER))
        assertEquals(1 to Icon.OPENS, shot(FolderLead.PLACE).let { it.rows to it.icon })
        assertEquals(FolderShot(rows = null, Icon.BESIDE), shot(FolderLead.COUNT))
        assertEquals(Corner.TOP, shot(FolderLead.EDGES).corner)
        assertEquals(Corner.FOOT, shot(FolderLead.FOOT).corner)
        assertEquals(Icon.ALONE, shot(FolderLead.ICON).icon)
        assertEquals(Icon.NONE, shot(FolderLead.BEHIND).icon)
    }

    @Test
    fun aFullScreenFolderIsShownWholeButForItsIcon() {
        FolderLead.entries.forEach { lead ->
            val shot = FolderShot.of(lead, fullScreen = true)
            assertEquals(null, shot.rows)
            assertEquals(null, shot.corner)
            assertEquals(if (lead == FolderLead.ICON) Icon.ALONE else Icon.BESIDE, shot.icon)
        }
    }
}
