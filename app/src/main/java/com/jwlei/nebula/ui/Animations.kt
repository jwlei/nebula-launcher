package com.jwlei.nebula.ui

import android.animation.ValueAnimator
import android.content.Context
import android.os.Build
import android.provider.Settings
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SettingEnumSerializer

// Master animation switch. Every animation the launcher owns (launch reveal,
// folder/popup transitions, drag fades, page effects, search fade, wallpaper
// zoom) consults this at its site; system-driven animations are unaffected.
// The system's "Remove animations" (animator scale 0) turns them off too, as
// in Launcher3 (#555): an animator would only jump to its end then, but
// scroller-driven motion (page flips, smooth scrolls) ignores the scale and
// would play on, so every site asks here. Other scales reach the animators
// by themselves; timing the launcher keeps on its own clock reads
// [systemScale].
object Animations {
    fun enabled(prefs: LauncherPrefs): Boolean = !prefs.screen.disableAnimations && ValueAnimator.areAnimatorsEnabled()

    // The system's animator duration scale: 0 with animations removed, 1 at
    // normal speed, 2 at half speed.
    fun systemScale(context: Context): Float =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ValueAnimator.getDurationScale()
        } else {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.coerceAtLeast(0f)

    // The system's transition animation scale, which stretches what it plays as
    // an app opens (its window's reveal, zoom or slide), 0 for none. Developer
    // options sets it apart from the animator scale.
    fun transitionScale(context: Context): Float =
        Settings.Global.getFloat(context.contentResolver, Settings.Global.TRANSITION_ANIMATION_SCALE, 1f)
            .coerceAtLeast(0f)

    // Duration multiplier for the launcher's own animations; 0 when disabled.
    fun factor(prefs: LauncherPrefs): Float =
        if (!enabled(prefs)) 0f else prefs.screen.animationSpeed.factor

    // Scales a base duration by the animation-speed preference.
    fun duration(prefs: LauncherPrefs, baseMs: Long): Long =
        (baseMs * factor(prefs)).toLong().coerceAtLeast(0L)

    // Whether a jump to another page (home press, page action, desktop
    // previews, a drag's edge flip) or a list's paging scrolls there or lands
    // at once.
    fun scrollPages(prefs: LauncherPrefs): Boolean = enabled(prefs)

    // Whether home page swipes play the chosen scroll effect. Only the
    // launcher's own switch turns it off: the effect follows the finger and
    // the scroller's settle, neither of which the system scale slows, so it
    // plays with the system's animations removed too, as the reference
    // launcher's does (#191).
    fun pageEffects(prefs: LauncherPrefs): Boolean = !prefs.screen.disableAnimations
}

// Playback speed for launcher-owned animations. RELAXED keeps the tuned
// durations; FAST plays them in about half the time. "Disable animations"
// stays the on/off gate.
@kotlinx.serialization.Serializable(with = AnimationSpeed.Names::class)
enum class AnimationSpeed(val factor: Float) {
    RELAXED(1.0f),
    FAST(0.5f);

    // Its name in the store and in a backup, read back leniently. The four
    // speeds before these two map to the nearer one.
    object Names : SettingEnumSerializer<AnimationSpeed>(
        "AnimationSpeed", entries, RELAXED,
        aliases = mapOf("SLOW" to RELAXED, "DEFAULT" to RELAXED, "FASTER" to FAST)
    )

    companion object {
        fun fromName(name: String): AnimationSpeed = Names.parse(name)
    }
}

// App-launch transition styles (launchAnimation pref). LauncherActivity's
// launchWithAnimation plays them; ADAPTIVE_ICON is the default.
@kotlinx.serialization.Serializable(with = LaunchAnimation.Names::class)
enum class LaunchAnimation {
    // Launcher3's own launch, the clip reveal from the icon: the same
    // launch as REVEAL.
    SYSTEM,
    // The icon's color fills the screen from it as a circle, then the app
    // fades in (LaunchPrelude.circle).
    CIRCLE,
    // The tapped icon lifts on launch and settles in place on Back.
    // Supply its position when the system handles the return.
    ADAPTIVE_ICON,
    // The clip reveal from the icon (Marshmallow style).
    REVEAL,
    // Lollipop style: the app rises from below the screen.
    SLIDE_UP,
    // The system's scale-up from the icon (Jellybean style).
    ZOOM,
    // The app slides in from the right over the sinking launcher.
    SLIDE_LEFT,
    // Nebula: a card in the icon's color grows from the icon over the whole
    // screen, then the app comes in over it (LaunchCard).
    ICON_CARD,
    // Nebula: such a card, the icon in its middle, rises from the foot of
    // the screen. Recent Android ignores Slide up's window animation.
    RISING_CARD,
    // Nebula: Zoom, and the icons round the tapped one move aside for it
    // (NeighboursPart).
    NEIGHBOURS_PART;

    // Its name in the store and in a backup, read back leniently. Nebula:
    // upstream's Blink is gone. Recent Android played its default instead of
    // it, so whoever has it stored gets System.
    object Names : SettingEnumSerializer<LaunchAnimation>(
        "LaunchAnimation", entries, ADAPTIVE_ICON, aliases = mapOf("BLINK" to SYSTEM)
    )

    companion object {
        fun fromName(name: String): LaunchAnimation = Names.parse(name)
    }
}

// How the app drawer arrives (drawerTransition pref). SLIDE_UP is the
// BottomSheetBehavior slide the drawer has always used; ZOOM and FADE park the
// sheet at its open position and animate it in place, so nothing slides; a
// swipe up opens them outright instead of pulling the sheet under the finger.
// Nebula: NONE is placed as those two are and takes no time, while the
// launcher's other animations play. New ones go at the end; the pictures are
// DrawerMotion's.
// openMs, closeMs: before the Animation speed pref.
@kotlinx.serialization.Serializable(with = DrawerTransition.Names::class)
enum class DrawerTransition(val openMs: Long, val closeMs: Long) {
    SLIDE_UP(DrawerOpenCurve.SLIDE_MS, DrawerOpenCurve.SLIDE_CLOSE_MS),
    ZOOM(DrawerOpenCurve.IN_PLACE_MS, DrawerOpenCurve.IN_PLACE_MS),
    FADE(DrawerOpenCurve.IN_PLACE_MS, DrawerOpenCurve.IN_PLACE_MS),
    NONE(0L, 0L),
    // Slide up, with the apps coming up row by row behind it (RowCascade).
    ROWS_RISE(DrawerOpenCurve.SLIDE_MS, DrawerOpenCurve.SLIDE_CLOSE_MS),
    // Seen through a circle that grows from where the swipe began.
    CIRCLE(DrawerOpenCurve.CIRCLE_MS, DrawerOpenCurve.CIRCLE_CLOSE_MS),
    // The dock's plate opens out into the drawer.
    FROM_DOCK(DrawerOpenCurve.DOCK_MS, DrawerOpenCurve.DOCK_CLOSE_MS),
    // In from the end side, the home screen giving way to the other.
    FROM_SIDE(DrawerOpenCurve.SIDE_MS, DrawerOpenCurve.SIDE_CLOSE_MS);

    // Whether the sheet slides up and down, and so rides a finger.
    val slides: Boolean get() = this == SLIDE_UP || this == ROWS_RISE

    // Whether it is part of a sheet standing in place that shows, drawn
    // frame by frame (DrawerMoves).
    val cuts: Boolean get() = this == CIRCLE || this == FROM_DOCK

    // Whether a drawer let go moves on to where it lands; on: the launcher's
    // animations as a whole.
    fun settles(on: Boolean): Boolean = on && this != NONE

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<DrawerTransition>("DrawerTransition", entries, SLIDE_UP)

    companion object {
        fun fromName(name: String): DrawerTransition = Names.parse(name)
    }
}

// Forced status-bar icon tint (darkStatusIcons pref). AUTO follows the theme
// (light theme = dark icons); WALLPAPER asks the wallpaper whether dark text
// reads on it (ui/WallpaperStatusIcons); LIGHT forces
// APPEARANCE_LIGHT_STATUS_BARS on (dark icons), DARK forces it off (light icons).
@kotlinx.serialization.Serializable(with = StatusBarIcons.Names::class)
enum class StatusBarIcons {
    AUTO,
    WALLPAPER,
    LIGHT,
    DARK;

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<StatusBarIcons>("StatusBarIcons", entries, WALLPAPER)

    companion object {
        fun fromName(name: String): StatusBarIcons = Names.parse(name)
    }
}

// Navigation bar button tint (navBarButtons pref): STATUS_BAR uses whatever
// the status bar choice is; the rest mean what StatusBarIcons' do (LIGHT is
// the light-bar appearance, i.e. dark buttons).
@kotlinx.serialization.Serializable(with = NavBarButtons.Names::class)
enum class NavBarButtons {
    STATUS_BAR,
    AUTO,
    WALLPAPER,
    LIGHT,
    DARK;

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<NavBarButtons>("NavBarButtons", entries, AUTO)

    companion object {
        fun fromName(name: String): NavBarButtons = Names.parse(name)
    }
}

// Launcher orientation (homeOrientation pref). DEFAULT pins portrait exactly
// like the old homeRotation=false; AUTO_ROTATE follows the sensor; PORTRAIT
// and LANDSCAPE force an axis but allow the 180-degree sensor flip.
enum class HomeOrientation {
    DEFAULT,
    AUTO_ROTATE,
    PORTRAIT,
    LANDSCAPE;

    companion object {
        fun named(name: String): HomeOrientation? = entries.firstOrNull { it.name.equals(name, ignoreCase = true) }

        // "" is DEFAULT; the old rotation flag was carried in (RetiredPrefs).
        fun fromPrefs(prefs: LauncherPrefs): HomeOrientation = named(prefs.screen.homeOrientation) ?: DEFAULT
    }
}

// Wallpaper parallax (wallpaperScrollMode pref). REVERSE pans the wallpaper
// against the page swipe direction.
enum class WallpaperScrollMode {
    ON,
    OFF,
    REVERSE;

    companion object {
        private const val ONE_PAGE_OFFSET = 0.5f

        fun named(name: String): WallpaperScrollMode? =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) }

        // "" is ON; the old flag was carried in (RetiredPrefs).
        fun fromPrefs(prefs: LauncherPrefs): WallpaperScrollMode = named(prefs.home.wallpaperScrollMode) ?: ON

        // The scroll position offset() takes, from the pager's position. The
        // infinite-scroll wrap (the last position of a copy sliding onto the next
        // copy's first page) runs the position back from the last page to the
        // first, so the wallpaper sweeps across in step with the swipe instead
        // of jumping as it starts (#461).
        fun scrollPosition(realPage: Int, positionOffset: Float, pages: Int, wrapping: Boolean): Float =
            if (wrapping) (pages - 1) * (1f - positionOffset) else realPage + positionOffset
    }

    // Where across the wallpaper (0..1) the screen sits at this scroll
    // position, in pages: a one-page home screen sits in the middle, and so
    // does every page with the scrolling off (Nebula).
    fun offset(scrollPosition: Float, pages: Int): Float {
        val forward = if (pages <= 1 || this == OFF) {
            ONE_PAGE_OFFSET
        } else {
            (scrollPosition / (pages - 1)).coerceIn(0f, 1f)
        }
        return if (this == REVERSE) 1f - forward else forward
    }

    // Whether an offset goes to the wallpaper now. Off holds it still, so it
    // goes once: when the mode is picked, and when this window has been told
    // nothing yet (`sentPages`, the page count last sent with, -1 for a new
    // or resized window). Never sent, the wallpaper stays at its left edge,
    // where the system puts one nobody placed (upstream #708).
    fun sends(modeChanged: Boolean, pages: Int, sentPages: Int): Boolean =
        this != OFF || modeChanged || pages != sentPages
}
