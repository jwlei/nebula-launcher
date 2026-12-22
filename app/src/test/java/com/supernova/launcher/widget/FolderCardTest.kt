package com.supernova.launcher.widget

import com.supernova.launcher.data.PaneGlass
import com.supernova.launcher.ui.theme.BorderType
import com.supernova.launcher.ui.theme.GradientPick
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.WidgetRoom
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// A Folder widget wears its folder's card (FolderCard) until something on it
// is changed, and then the rest of the card still.
class FolderCardTest {

    private val card = FolderCard(
        surface = 0xCC223344.toInt(), text = 0xFFEEEEEE.toInt(), gradient = null, blur = 40,
        cornersDp = listOf(28f, 28f, 28f, 28f),
        outline = SurfaceBorder.Outline(2, 0x80FF0000.toInt(), type = BorderType.LINE),
        glass = null, padding = WidgetRoom(12, 10, 8)
    )
    private val uneven = card.copy(cornersDp = listOf(28f, 16f, 0f, 8f))
    private val look = FolderCard.DEFAULT_LOOK

    @After
    fun forgetTheCards() = FolderCards.forget(intArrayOf(ID, OTHER))

    @Test
    fun aWidgetWithNoLookOfItsOwnWearsTheWholeCard() {
        val worn = card.wear(look)
        assertEquals("#CC223344", worn.color)
        assertEquals("#FFEEEEEE", worn.contentColor)
        assertEquals(28, worn.cornerDp)
        assertEquals(40, worn.blur)
        assertFalse(worn.gradient)
        assertEquals(LookSource.FOLDER, worn.source)
    }

    @Test
    fun itsOwnCornersAndBlurStayOverTheCards() {
        val worn = card.wear(look.copy(cornerDp = 4, cornerFollows = false))
        assertEquals(listOf(4, 40), listOf(worn.cornerDp, worn.blur))
        assertEquals("#CC223344", worn.color)
        val sharp = card.wear(look.copy(blur = 0, blurFollows = false))
        assertEquals(listOf(28, 0), listOf(sharp.cornerDp, sharp.blur))
    }

    // The look has one radius, the smallest, which cuts into no corner; the
    // background draws each, until the look's own radius is all round.
    @Test
    fun cornersThatDifferAreEachDrawnWhileFollowed() {
        assertEquals(0, uneven.wear(look).cornerDp)
        assertEquals(uneven.cornersDp, uneven.uneven(look))
        assertNull(uneven.uneven(look.copy(cornerFollows = false)))
        assertNull(card.uneven(look))
    }

    @Test
    fun aGradientCardIsWornAsOneAndLeavesWithIt() {
        val pick = GradientPick(2, light = 70, flip = true, angle = 90)
        val worn = card.copy(gradient = pick).wear(look)
        assertEquals(pick, worn.gradientPick())
        assertEquals("#CC223344", worn.color)
        assertNull(card.wear(worn).gradientPick())
    }

    // Custom starts from the look as worn, not from what is stored of it.
    @Test
    fun leavingTheFoldersCardKeepsWhatWasWorn() {
        val own = card.wear(look).from(LookSource.OWN)
        assertEquals(listOf("#CC223344", "#FFEEEEEE"), listOf(own.color, own.contentColor))
        assertEquals(listOf(28, 40), listOf(own.cornerDp, own.blur))
        assertFalse(own.cornerFollows || own.blurFollows)
    }

    @Test
    fun aLookFollowsTheBorderOfItsOwnFoldersCardOnly() {
        FolderCards.keep(ID, card)
        assertEquals(card.outline, WidgetLooks.followedOutline(ID, look))
        assertEquals(SurfaceBorder.Outline.NONE, WidgetLooks.followedOutline(OTHER, look))
        assertEquals(WidgetLooks.shared.outline, WidgetLooks.followedOutline(ID, look.from(LookSource.THEME)))
    }

    @Test
    fun aCardIsKeptUntilItsWidgetGoes() {
        FolderCards.keep(ID, card)
        FolderCards.keep(OTHER, uneven)
        FolderCards.keep(ID, uneven)
        assertEquals(uneven, FolderCards.of(ID))
        FolderCards.forget(intArrayOf(ID))
        assertNull(FolderCards.of(ID))
        assertEquals(uneven, FolderCards.of(OTHER))
    }

    // Glass is drawn without the wallpaper's picture.
    @Test
    fun onlyACardThatDrawsItsBlurWantsThePicture() {
        assertFalse(FolderCards.anyBlur)
        FolderCards.keep(ID, card.copy(blur = 0))
        FolderCards.keep(OTHER, card.copy(glass = PaneGlass(frost = 40, tint = 0)))
        assertFalse(FolderCards.anyBlur)
        FolderCards.keep(ID, card)
        assertTrue(FolderCards.anyBlur)
    }

    private companion object {
        const val ID = 7
        const val OTHER = 8
    }
}
