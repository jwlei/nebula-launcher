package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DrawerIndexButton.END
import com.supernova.launcher.ui.DrawerIndexButton.OFF
import com.supernova.launcher.ui.DrawerIndexButton.START
import com.supernova.launcher.ui.DrawerSearchShow.BAR
import com.supernova.launcher.ui.DrawerSearchShow.BOTH
import com.supernova.launcher.ui.DrawerSearchShow.INDEX
import com.supernova.launcher.ui.IndexButtonPlace.BAR_BESIDE_END
import com.supernova.launcher.ui.IndexButtonPlace.BAR_END
import com.supernova.launcher.ui.IndexButtonPlace.BAR_START
import com.supernova.launcher.ui.IndexButtonPlace.TABS_END
import kotlin.test.Test
import kotlin.test.assertEquals

// Nebula: the Search by index button in the search bar is drawn inside it, at
// its right end; left or right of the bar or by the tabs it stands outside.
class IndexInBarTest {

    private fun placed(place: IndexButtonPlace, show: DrawerSearchShow): LauncherPrefs =
        IndexButtonPlace.with(LauncherPrefs(drawerSearchShow = show), place)

    private fun LauncherPrefs.has(
        why: String,
        inside: Boolean,
        beside: DrawerIndexButton,
        byTheTabs: DrawerIndexButton
    ) {
        assertEquals(inside, IndexInBar.inside(this), "$why: inside the bar")
        assertEquals(beside, IndexInBar.beside(this), "$why: beside the bar")
        assertEquals(byTheTabs, DrawerSearchRow.besideTabs(this), "$why: by the tabs")
    }

    @Test
    fun itIsInOnePlaceAtMost() {
        placed(BAR_END, BOTH).has("at the bar's right end", inside = true, beside = OFF, byTheTabs = OFF)
        placed(BAR_BESIDE_END, BOTH).has("right of the bar", inside = false, beside = END, byTheTabs = OFF)
        placed(BAR_START, BOTH).has("at the bar's left", inside = false, beside = START, byTheTabs = OFF)
        placed(TABS_END, BOTH).has("by the tabs", inside = false, beside = OFF, byTheTabs = END)
        // No bar to be inside: it goes by the tabs.
        placed(BAR_END, INDEX).has("without the search bar", inside = false, beside = OFF, byTheTabs = END)
        placed(BAR_BESIDE_END, INDEX).has("no bar to be right of", inside = false, beside = OFF, byTheTabs = END)
        placed(BAR_END, BAR).has("turned off", inside = false, beside = OFF, byTheTabs = OFF)
    }
}
