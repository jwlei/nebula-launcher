package com.jwlei.nebula.ui

import com.jwlei.nebula.data.FolderPrefs
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withFolders
import org.junit.Assert.assertEquals
import org.junit.Test

// The choice over the four bars, and the bars: each reads and sets the other.
class FolderBehindPartsTest {

    private val window = LauncherPrefs(folders = FolderPrefs(folderMode = FolderMode.WINDOW))
    private val full = LauncherPrefs(folders = FolderPrefs(folderMode = FolderMode.IMMERSIVE))

    // From the public release: one amount for both places.
    private val shared = window.withFolders { copy(folderDim = DIM, folderBehindBlur = BLUR) }

    // As the rows store it, and read back.
    private fun LauncherPrefs.stored(to: LauncherPrefs) =
        LauncherPreferences.applied(this, FolderBehindParts.writes(to))

    private fun LauncherPrefs.pick(parts: FolderBehindParts) = stored(parts.picked(this))
    private fun LauncherPrefs.dim(over: FolderOver, percent: Int) =
        stored(FolderBehindEffect.DARKEN.set(this, over, percent))
    private fun LauncherPrefs.blur(over: FolderOver, percent: Int) =
        stored(FolderBehindEffect.BLUR.set(this, over, percent))

    // Home darken, home blur, drawer darken, drawer blur, as the page has them.
    private fun bars(prefs: LauncherPrefs) = FolderOver.entries.flatMap { over ->
        FolderBehindEffect.entries.map { it.shown(prefs, over) }
    }

    // The same four, as a folder opening in that mode is drawn with them.
    private fun drawn(prefs: LauncherPrefs, mode: FolderMode = FolderMode.WINDOW) = FolderOver.entries.flatMap {
        listOf(FolderBehind.dimOf(prefs, mode, it), FolderBehind.blurOf(prefs, it))
    }

    private val apart = shared.dim(FolderOver.HOME, 100).blur(FolderOver.HOME, 0).dim(FolderOver.DRAWER, 0)

    @Test
    fun aSetupWithOneAmountForBothLooksTheSameInBoth() {
        val old = mapOf(
            window.withFolders { copy(folderDim = 0) } to FolderBehindParts.NOTHING,
            window.withFolders { copy(folderDim = DIM) } to FolderBehindParts.DARKEN,
            window.withFolders { copy(folderBehindBlur = BLUR) } to FolderBehindParts.BLUR,
            shared to FolderBehindParts.DARKEN_AND_BLUR,
            full.withFolders { copy(folderDim = DIM, folderBehindBlur = BLUR) } to FolderBehindParts.DARKEN_AND_BLUR
        )
        for ((prefs, parts) in old) {
            val one = listOf(prefs.folders.folderDim.coerceAtLeast(0), prefs.folders.folderBehindBlur)
            assertEquals(parts, FolderBehindParts.of(prefs))
            assertEquals(one + one, bars(prefs))
            assertEquals(one + one, drawn(prefs, prefs.folders.folderMode))
        }
    }

    // Never set: none round a window, full screen's own shade behind one.
    @Test
    fun anUnsetShadeIsTheWayOfOpeningsInBoth() {
        assertEquals(listOf(0, 0, 0, 0), bars(window))
        assertEquals(FolderBehindParts.NOTHING, FolderBehindParts.of(window))
        assertEquals(listOf(FULL, 0, FULL, 0), bars(full))
        assertEquals(FolderBehindParts.DARKEN, FolderBehindParts.of(full))
        // A folder that opens the other way of its own has that way's.
        assertEquals(listOf(FULL, 0, FULL, 0), drawn(window, FolderMode.IMMERSIVE))
        assertEquals(listOf(0, 0, 0, 0), drawn(full, FolderMode.WINDOW))
    }

    // One bar set, or put at what it reads already, leaves the other place's
    // shade unset, and off and on again it is unset still.
    @Test
    fun anUnsetShadeStaysUnsetUntilItsOwnBarIsSet() {
        assertEquals(full, full.dim(FolderOver.HOME, FULL))
        val home = full.dim(FolderOver.HOME, DIM)
        assertEquals(listOf(DIM, 0, 0, 0), drawn(home, FolderMode.WINDOW))
        assertEquals(listOf(DIM, 0, FULL, 0), drawn(home, FolderMode.IMMERSIVE))
        val drawer = full.dim(FolderOver.DRAWER, DIM)
        assertEquals(FolderBehind.DIM_AUTO, drawer.folders.folderDim)
        assertEquals(listOf(FULL, 0, DIM, 0), drawn(drawer, FolderMode.IMMERSIVE))

        val off = full.pick(FolderBehindParts.NOTHING)
        assertEquals(listOf(0, 0, 0, 0), drawn(off, FolderMode.IMMERSIVE))
        assertEquals(full, off.pick(FolderBehindParts.DARKEN))
        assertEquals(FolderBehind.DIM_AUTO, full.pick(FolderBehindParts.DARKEN_AND_BLUR).folders.folderDim)
    }

    @Test
    fun eachBarMovesItsOwnAmountAlone() {
        assertEquals(listOf(5, BLUR, DIM, BLUR), bars(shared.dim(FolderOver.HOME, 5)))
        assertEquals(listOf(DIM, 5, DIM, BLUR), bars(shared.blur(FolderOver.HOME, 5)))
        assertEquals(listOf(DIM, BLUR, 5, BLUR), bars(shared.dim(FolderOver.DRAWER, 5)))
        assertEquals(listOf(DIM, BLUR, DIM, 5), bars(shared.blur(FolderOver.DRAWER, 5)))
        // All dark with no blur in one place, blurred alone in the other.
        assertEquals(listOf(100, 0, 0, BLUR), bars(apart))
        assertEquals(bars(apart), drawn(apart))
    }

    // Put level, the drawer keeps its amount as the home screen's moves on.
    @Test
    fun theDrawerDoesNotFollowOnceBothAreTheSameAgain() {
        val level = apart.dim(FolderOver.DRAWER, 100)
        assertEquals(listOf(40, 0, 100, BLUR), bars(level.dim(FolderOver.HOME, 40)))
    }

    @Test
    fun theChoiceSaysWhatIsOnInEitherPlace() {
        assertEquals(FolderBehindParts.DARKEN_AND_BLUR, FolderBehindParts.of(apart))
        val drawer = window.blur(FolderOver.DRAWER, 1)
        assertEquals(FolderBehindParts.BLUR, FolderBehindParts.of(drawer))
        assertEquals(FolderBehindParts.DARKEN_AND_BLUR, FolderBehindParts.of(drawer.dim(FolderOver.HOME, 1)))
        assertEquals(FolderBehindParts.NOTHING, FolderBehindParts.of(drawer.blur(FolderOver.DRAWER, 0)))
    }

    @Test
    fun theChoiceTurnsOffInBothAndLeavesWhatIsOnAsItIs() {
        for (parts in FolderBehindParts.entries) {
            val now = apart.pick(parts)
            val expected = listOf(100, 0, 0, BLUR).zip(listOf(parts.darkens, parts.blurs, parts.darkens, parts.blurs))
                .map { (amount, on) -> if (on) amount else 0 }
            assertEquals(expected, bars(now))
            assertEquals(parts, FolderBehindParts.of(now))
        }
    }

    // By the choice, a place that had none has none again; or by the bars.
    @Test
    fun whatIsTurnedOnAgainHasTheAmountsItHadInEach() {
        assertEquals(bars(apart), bars(apart.pick(FolderBehindParts.NOTHING).pick(FolderBehindParts.DARKEN_AND_BLUR)))
        val both = shared.dim(FolderOver.DRAWER, 80)
        val byBars = both.dim(FolderOver.HOME, 0).dim(FolderOver.DRAWER, 0)
        assertEquals(FolderBehindParts.BLUR, FolderBehindParts.of(byBars))
        assertEquals(both, byBars.pick(FolderBehindParts.DARKEN_AND_BLUR))
        // Picked twice, it still knows.
        val twice = both.pick(FolderBehindParts.NOTHING).pick(FolderBehindParts.NOTHING)
        assertEquals(both, twice.pick(FolderBehindParts.DARKEN_AND_BLUR))
    }

    @Test
    fun whatNeverHadAnAmountStartsWithOneInBoth() {
        for (prefs in listOf(window, window.withFolders { copy(folderDim = 0) })) {
            val on = prefs.pick(FolderBehindParts.DARKEN_AND_BLUR)
            val start = listOf(FolderBehindEffect.START_DIM, FolderBehindEffect.START_BLUR)
            assertEquals(start + start, bars(on))
        }
    }

    // Each bar's reset, and its undo: the other three stay.
    @Test
    fun eachBarGoesBackOnItsOwn() {
        val fresh = LauncherPrefs(folders = FolderPrefs(folderMode = FolderMode.IMMERSIVE))
        val was = apart.withFolders { copy(folderMode = FolderMode.IMMERSIVE) }
        val defaults = listOf(FULL, 0, FULL, 0)
        FolderOver.entries.flatMap { over -> FolderBehindEffect.entries.map { it to over } }
            .forEachIndexed { index, (effect, over) ->
                val reset = was.stored(effect.setFrom(was, over, fresh))
                assertEquals(bars(was).toMutableList().also { it[index] = defaults[index] }, bars(reset))
                assertEquals(effect.read(fresh).at(over).now, effect.read(reset).at(over).now)
                assertEquals(was, reset.stored(effect.setFrom(reset, over, was)))
            }
    }

    @Test
    fun theChoicesResetTakesAllFourBack() {
        val was = apart.pick(FolderBehindParts.BLUR)
        val reset = was.stored(FolderBehindParts.setFrom(was, window))
        assertEquals(window, reset)
        assertEquals(was, reset.stored(FolderBehindParts.setFrom(reset, was)))
    }

    private companion object {
        const val DIM = 30
        const val BLUR = 60
        const val FULL = FolderBehind.FULL_SCREEN_DIM
    }
}
