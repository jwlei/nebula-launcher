package com.jwlei.nebula.onboarding

import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.DeviceProfile
import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherModel
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.modes.ScreenKind
import com.jwlei.nebula.modes.ScreenLayouts
import com.jwlei.nebula.modes.ScreenSettings
import kotlin.test.Test
import kotlin.test.assertEquals

// Quick start sizes the home screen in view: on an unfolded foldable whose
// inner screen has one of its own, Packed went to the cover screen's.
class RunHomeTest {

    private val ownWide = ScreenSettings.edited(
        LauncherPrefs(dock = DockPrefs(dockCount = 5, dockPages = 1))
    ) { copy(wide = true) }
    private val unfolded = RunHome(isRerun = true, wide = true)
    private val folded = RunHome(isRerun = true, wide = false)
    private val packed = OnboardingChoices.Density.PACKED.writes(DeviceProfile.MEDIUM)
    private val roomy = OnboardingChoices.Density.ROOMY.writes(DeviceProfile.MEDIUM)

    @Test
    fun unfoldedAGridGoesToTheUnfoldedScreenAlone() {
        val after = LauncherPreferences.applied(ownWide, unfolded.writes(packed, ownWide, LauncherModel()))

        assertEquals(sizes(ownWide), sizes(folded.shown(after)))
        assertEquals(Triple(7, 6, 6), sizes(unfolded.shown(after)))
        assertEquals(
            OnboardingChoices.Density.PACKED,
            OnboardingChoices.Density.of(unfolded.shown(after), DeviceProfile.MEDIUM)
        )
    }

    @Test
    fun withNoHomeScreenOfItsOwnTheUnfoldedScreenSetsTheMainOne() {
        val prefs = LauncherPrefs()
        val after = LauncherPreferences.applied(prefs, unfolded.writes(packed, prefs, LauncherModel()))

        assertEquals(Triple(7, 6, 6), sizes(after))
    }

    @Test
    fun aFirstRunWritesWhatWasChosen() =
        assertEquals(packed, RunHome(isRerun = false, wide = true).writes(packed, ownWide, LauncherModel()))

    // A preset after a Shuffle writes the list's colours to the setting the
    // screens' grids are in, and puts the grid back: neither is lost.
    @Test
    fun theGridKeepsWhatElseIsWrittenWithIt() {
        val listed = HomeScreens.withList(ownWide) { copy(columns = 6) }
        val both = roomy + PrefWrite(Pref.homeScreens, listed.home.homeScreens)
        val after = LauncherPreferences.applied(ownWide, unfolded.writes(both, ownWide, LauncherModel()))

        assertEquals(6, HomeScreens.list(after).columns)
        assertEquals(Triple(5, 4, 5), sizes(unfolded.shown(after)))
    }

    // Unfolded with Settings on top, the launcher still has the cover
    // screen's layout: the dock kept whole is the unfolded screen's.
    @Test
    fun theDockThatKeepsItsIconsIsTheOneInView() {
        val open = ScreenLayouts.switched(LauncherModel(), ScreenKind.WIDE) { "none" }
            .copy(items = List(6) { dockItem(it) })
        val behind = ScreenLayouts.switched(open, ScreenKind.MAIN) { "none" }
        val six = ScreenSettings.edited(ownWide) { withGrid(ScreenKind.WIDE, gridOf(ScreenKind.WIDE).copy(dock = 6)) }
        val after = LauncherPreferences.applied(six, unfolded.writes(roomy, six, behind))

        assertEquals(6, unfolded.shown(after).dock.dockCount)
        assertEquals(6, unfolded.layout(six, behind).items.size)
    }

    private fun dockItem(rank: Int) =
        LauncherItem(id = "$rank", itemType = ItemType.APP, container = ContainerType.DOCK, rank = rank)

    private fun sizes(prefs: LauncherPrefs) = Triple(prefs.home.gridCols, prefs.home.gridRows, prefs.dock.dockCount)
}
