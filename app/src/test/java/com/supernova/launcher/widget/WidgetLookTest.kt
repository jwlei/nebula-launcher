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

    // As a Blur panel was first stored: each field that came later reads as off.
    @Test
    fun aPanelStoredBeforeTheLaterFieldsReadsWithoutThem() {
        val old = json.decodeFromString<BlurPanelConfig>(
            """{"color":"#33FFFFFF","blur":40,"cornerDp":12,"marginXDp":4,"marginYDp":8}"""
        )
        assertEquals(40, old.blur)
        assertEquals("padding", 0, old.paddingDp)
        assertNull("content colour", old.contentColor)
        assertEquals("content blur", 0, old.contentBlur)
        assertFalse("content shadow", old.contentShadow.shown)
        assertFalse("background shadow", old.backShadow.shown)
        assertFalse("theme's colours", old.followStyle)
        assertFalse("folder card's corners", old.cornerFollows)
        assertFalse("folder card's blur", old.blurFollows)
    }

    @Test
    fun aLookIsBroughtInsideItsRanges() {
        val wild = BlurPanelConfig(
            blur = 500, cornerDp = -3, paddingDp = 999, contentBlur = -1,
            contentShadow = WidgetShadow(strength = 300), backShadow = WidgetShadow(strength = -4)
        ).bounded()
        assertEquals("blur", BlurPanelConfig.BLUR_MAX, wild.blur)
        assertEquals("corners", 0, wild.cornerDp)
        assertEquals("padding", BlurPanelConfig.PADDING_MAX_DP, wild.paddingDp)
        assertEquals("content blur", 0, wild.contentBlur)
        assertEquals("content shadow", WidgetShadow.MAX, wild.contentShadow.strength)
        assertEquals("background shadow", 0, wild.backShadow.strength)
    }

    @Test
    fun aClocksGradientTextShadowsAndFollowingTheThemeAreKept() {
        val look = BlurPanelConfig(
            contentColor = "#CCFFFFFF",
            contentGradient = GradientPick(2, light = 60, flip = true),
            contentShadow = WidgetShadow("#CC102030", 40),
            backShadow = WidgetShadow(strength = 70),
            followStyle = true
        )
        val back = json.decodeFromString<BlurPanelConfig>(json.encodeToString(BlurPanelConfig.serializer(), look))
        assertEquals(look, back)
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

    private val pick = GradientPick(2, light = 70, flip = true, angle = 90)
    private val panel = BlurPanelConfig(color = "#80112233", blur = 30)

    @Test
    fun aWallpaperGradientIsPutOnWholeAndChangesNothingElse() {
        val next = panel.withGradient(pick)
        assertEquals(pick, next.gradientPick())
        assertEquals(
            panel.copy(
                gradient = true, gradientIndex = 2, gradientLight = 70, gradientFlip = true, gradientAngle = 90
            ),
            next
        )
    }

    // Only the switch goes: what was picked stays stored.
    @Test
    fun noGradientTurnsItOffAndKeepsWhatWasPicked() {
        val worn = panel.withGradient(pick)
        val off = worn.withGradient(null)
        assertNull(off.gradientPick())
        assertEquals(worn.copy(gradient = false), off)
    }

    @Test
    fun aNewLookStartsClearWithTheWidgetsCorners() {
        val plain = BlurPanelConfig.plain(cornerDp = 18)
        assertEquals(0, plain.blur)
        assertEquals(18, plain.cornerDp)
        assertEquals("#00000000", plain.color)
    }
}
