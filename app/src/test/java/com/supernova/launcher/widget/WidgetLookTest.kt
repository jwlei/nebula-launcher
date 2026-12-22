package com.supernova.launcher.widget

import com.supernova.launcher.data.OwnRoom
import com.supernova.launcher.ui.theme.GradientPick
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// A widget's look (WidgetLooks) is a BlurPanelConfig with padding and a
// content tint and blur: Blur panels stored before those fields still read.
class WidgetLookTest {

    private val json = Json { ignoreUnknownKeys = true }
    private val delta = 0.001f

    @Test
    fun aPanelStoredBeforeLooksReadsWithNoContentLook() {
        val old = json.decodeFromString<BlurPanelConfig>(
            """{"color":"#33FFFFFF","blur":40,"cornerDp":12,"marginXDp":4,"marginYDp":8}"""
        )
        assertEquals(40, old.blur)
        assertEquals(0, old.paddingDp)
        assertNull(old.contentColor)
        assertEquals(0, old.contentBlur)
    }

    @Test
    fun aClocksGradientTextIsKept() {
        val pick = GradientPick(2, light = 60, flip = true)
        val look = BlurPanelConfig(contentColor = "#CCFFFFFF", contentGradient = pick)
        val back = json.decodeFromString<BlurPanelConfig>(json.encodeToString(BlurPanelConfig.serializer(), look))
        assertEquals(look.contentGradient, back.contentGradient)
    }

    @Test
    fun aLookIsBroughtInsideItsRanges() {
        val wild = BlurPanelConfig(blur = 500, cornerDp = -3, paddingDp = 999, contentBlur = -1).bounded()
        assertEquals(BlurPanelConfig.BLUR_MAX, wild.blur)
        assertEquals(0, wild.cornerDp)
        assertEquals(BlurPanelConfig.PADDING_MAX_DP, wild.paddingDp)
        assertEquals(0, wild.contentBlur)
    }

    @Test
    fun aLookStoredBeforeShadowsReadsWithNoneAndItsOwnColours() {
        val old = json.decodeFromString<BlurPanelConfig>("""{"color":"#33FFFFFF","blur":40}""")
        assertFalse(old.contentShadow.shown)
        assertFalse(old.backShadow.shown)
        assertFalse(old.followStyle)
    }

    @Test
    fun shadowsAndFollowingTheThemeAreKept() {
        val look = BlurPanelConfig(
            contentShadow = WidgetShadow("#CC102030", 40),
            backShadow = WidgetShadow(strength = 70),
            followStyle = true
        )
        val back = json.decodeFromString<BlurPanelConfig>(json.encodeToString(BlurPanelConfig.serializer(), look))
        assertEquals(look, back)
    }

    @Test
    fun aShadowsStrengthIsBroughtInsideItsRange() {
        val wild = BlurPanelConfig(
            contentShadow = WidgetShadow(strength = 300),
            backShadow = WidgetShadow(strength = -4)
        ).bounded()
        assertEquals(WidgetShadow.MAX, wild.contentShadow.strength)
        assertEquals(0, wild.backShadow.strength)
    }

    // The strength is a share of the largest shadow, in dp, times the
    // screen's density; the content's drops less than it blurs.
    @Test
    fun aShadowsSizeFollowsItsStrength() {
        val half = WidgetShadow(strength = 50)
        assertEquals(WidgetShadow.CONTENT_MAX_DP, half.radiusPx(density = 2f), delta)
        assertEquals(WidgetShadow.BACK_MAX_DP, half.liftPx(density = 2f), delta)
        assertTrue(half.dropPx(2f) < half.radiusPx(2f))
        assertEquals(0f, WidgetShadow().liftPx(3f), delta)
    }

    // A background shadow needs a background to fall from: a colour, a blur
    // or the theme's.
    @Test
    fun onlyAVisibleBackgroundCastsItsShadow() {
        val lifted = WidgetShadow(strength = 50)
        assertFalse(BlurPanelConfig.plain(cornerDp = 16).copy(backShadow = lifted).castsShadow())
        assertTrue(BlurPanelConfig(color = "#40000000", blur = 0, backShadow = lifted).castsShadow())
        assertTrue(BlurPanelConfig(color = "#00000000", blur = 20, backShadow = lifted).castsShadow())
        assertTrue(BlurPanelConfig.plain(cornerDp = 16).copy(backShadow = lifted, followStyle = true).castsShadow())
        assertFalse(BlurPanelConfig(color = "#40000000").castsShadow())
    }

    // Following the theme, the background wears its surface and a Clock its
    // text, read when drawn; with the theme not known yet, its own colours.
    @Test
    fun aLookFollowingTheThemeWearsItsColours() {
        val theme = WidgetLooks.Followed(surface = 0xCC223344.toInt(), text = 0xFFEEEEEE.toInt())
        val own = BlurPanelConfig(color = "#33FFFFFF", gradient = true, contentColor = "#FF000000")
        assertEquals(own, WidgetLooks.worn(own, theme))
        val following = own.copy(followStyle = true, contentGradient = GradientPick(1))
        val worn = WidgetLooks.worn(following, theme)
        assertEquals("#CC223344", worn.color)
        assertFalse(worn.gradient)
        assertEquals("#FFEEEEEE", worn.contentColor)
        assertNull(worn.contentGradient)
        assertEquals(following, WidgetLooks.worn(following, null))
    }

    // Colors from: a look from before the choice is the theme's with Follow
    // the theme on, else its own; a picked source wears that source's
    // colours, and one this build doesn't know is read as the old flag.
    @Test
    fun aLooksColoursComeFromItsSource() {
        assertEquals(LookSource.OWN, BlurPanelConfig().source)
        assertEquals(LookSource.THEME, BlurPanelConfig(followStyle = true).source)
        assertEquals(LookSource.WALLPAPER, BlurPanelConfig().from(LookSource.WALLPAPER).source)
        assertFalse(BlurPanelConfig(followStyle = true).from(LookSource.SYSTEM).followStyle)
        assertEquals(LookSource.OWN, BlurPanelConfig(colorsFrom = "LATER").source)
        val tones = WidgetLooks.Followed(surface = 0xFF112233.toInt(), text = 0xFFFFFFFF.toInt())
        assertEquals("#FF112233", WidgetLooks.worn(BlurPanelConfig().from(LookSource.SYSTEM), tones).color)
    }

    // The folder card's look comes whole: its corners and blur are followed
    // with its colours, and from any other source they are the look's own.
    @Test
    fun aLookFromTheFolderFollowsItsCornersAndBlurToo() {
        val folder = BlurPanelConfig(followStyle = true).from(LookSource.FOLDER)
        assertEquals(LookSource.FOLDER, folder.source)
        assertTrue(folder.cornerFollows && folder.blurFollows)
        assertFalse(folder.followStyle)
        LookSource.entries.filter { it != LookSource.FOLDER }.forEach { source ->
            val left = folder.from(source)
            assertFalse(source.name, left.cornerFollows || left.blurFollows)
        }
        val back = json.decodeFromString<BlurPanelConfig>(json.encodeToString(BlurPanelConfig.serializer(), folder))
        assertEquals(folder, back)
    }

    @Test
    fun aLookStoredBeforeFolderCardsFollowsNoCornersOrBlur() {
        val old = json.decodeFromString<BlurPanelConfig>("""{"color":"#33FFFFFF","blur":40,"cornerDp":12}""")
        assertFalse(old.cornerFollows || old.blurFollows)
    }

    // A Clock's text has one opacity, its style's: the look's colour is taken
    // solid, so the two never multiply, and no look leaves its own colour.
    @Test
    fun aClocksTextTakesTheLooksColourAtItsStylesOpacityOnly() {
        val red = BlurPanelConfig(contentColor = "#80FF0000")
        assertEquals(0x7FFF0000, ClockDecor.textColorOf(red, own = -1, opacity = 50))
        assertEquals(0xFFFF0000.toInt(), ClockDecor.chosenColor(BlurPanelConfig(contentColor = "#00FF0000")))
        assertEquals(0x7FFFFFFF, ClockDecor.textColorOf(null, own = -1, opacity = 50))
        assertNull(ClockDecor.chosenColor(BlurPanelConfig()))
    }

    // The one padding a look had before its sides came apart is all three;
    // sides set clear it, and a look from before reads with no border.
    @Test
    fun aLooksOldPaddingIsEverySideUntilItsSidesAreSet() {
        val old = json.decodeFromString<BlurPanelConfig>("""{"color":"#33FFFFFF","paddingDp":10}""")
        assertEquals(OwnRoom(10, 10, 10), old.ownPadding())
        assertNull(old.borderWidth)
        assertNull(old.borderColor)
        val set = old.withPadding(OwnRoom(top = 4))
        assertEquals(0, set.paddingDp)
        assertEquals(OwnRoom(top = 4), set.ownPadding())
        assertNull(BlurPanelConfig().ownPadding())
        assertNull(old.withPadding(OwnRoom()).ownPadding())
    }

    @Test
    fun aLooksSidesAndBorderAreKeptAndBounded() {
        val look = BlurPanelConfig(padding = OwnRoom(side = 99), borderWidth = 9, borderColor = "#FF102030")
        val back = json.decodeFromString<BlurPanelConfig>(json.encodeToString(BlurPanelConfig.serializer(), look))
        assertEquals(look, back)
        val bounded = look.bounded()
        assertEquals(OwnRoom(side = BlurPanelConfig.PADDING_MAX_DP), bounded.padding)
        assertEquals(com.supernova.launcher.ui.theme.SurfaceBorder.MAX_DP, bounded.borderWidth)
    }

    @Test
    fun aNewLookStartsClearWithTheWidgetsCorners() {
        val plain = BlurPanelConfig.plain(cornerDp = 18)
        assertEquals(0, plain.blur)
        assertEquals(18, plain.cornerDp)
        assertEquals("#00000000", plain.color)
    }
}
