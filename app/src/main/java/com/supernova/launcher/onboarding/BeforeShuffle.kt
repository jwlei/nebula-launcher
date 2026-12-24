package com.supernova.launcher.onboarding

import android.os.Bundle
import com.supernova.launcher.data.DeviceProfile
import com.supernova.launcher.data.IconShape
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.modes.ScreenKind

// Nebula: what Shuffle draws beyond its preset (a shape, a finish, a grid and
// a lettering), as they stood before the first Shuffle. A named preset picked
// after one puts them back first: a preset sets colours and materials alone, so
// "Nebula" came with Shuffle's hexagons, packed grid and hidden names.
internal data class BeforeShuffle(
    val shape: IconShape,
    val finish: OnboardingChoices.Finish?,
    val density: OnboardingChoices.Density?,
    val names: OnboardingChoices.Names?
) {

    // Over prefs as they are now; a preset's own writes go on top of these.
    fun writes(prefs: LauncherPrefs, profile: DeviceProfile, night: Boolean): List<PrefWrite<*>> =
        OnboardingChoices.shapeWrites(shape) +
            finish?.writes(prefs, night).orEmpty() +
            density?.writes(profile).orEmpty() +
            names?.writes().orEmpty()

    // With each part a later choice changed as that choice left it.
    fun changed(was: BeforeShuffle, now: BeforeShuffle) = BeforeShuffle(
        shape = if (now.shape != was.shape) now.shape else shape,
        finish = if (now.finish != was.finish) now.finish else finish,
        density = if (now.density != was.density) now.density else density,
        names = if (now.names != was.names) now.names else names
    )

    // For the saved instance state, so a rotation keeps it.
    fun encode(): Array<String> =
        arrayOf(shape.name, finish?.name.orEmpty(), density?.name.orEmpty(), names?.name.orEmpty())

    companion object {
        private const val PARTS = 4

        fun of(prefs: LauncherPrefs, profile: DeviceProfile) = BeforeShuffle(
            prefs.iconShape,
            OnboardingChoices.Finish.of(prefs),
            OnboardingChoices.Density.of(prefs, profile),
            OnboardingChoices.Names.of(prefs)
        )

        fun decode(saved: Array<String>?): BeforeShuffle? {
            val parts = saved?.takeIf { it.size == PARTS } ?: return null
            val (shape, finish, density) = parts
            val names = parts.last()
            return IconShape.entries.find { it.name == shape }?.let { found ->
                BeforeShuffle(
                    found,
                    OnboardingChoices.Finish.entries.find { it.name == finish },
                    OnboardingChoices.Density.entries.find { it.name == density },
                    OnboardingChoices.Names.entries.find { it.name == names }
                )
            }
        }
    }
}

// Nebula: the home screen a density sizes (RunHome), and the screen it is
// worked out for: a foldable's two differ in both.
internal data class SizedHome(val screen: ScreenKind, val profile: DeviceProfile)

// Nebula: the preset step's Shuffle as the activity holds it: whether it was
// the last pick there (so it, not a preset, shows as chosen), and what to put
// back when a named preset follows it.
internal class ShufflePick {

    var on = false
        private set

    private var before: BeforeShuffle? = null

    // What before's density is of: the phone may be folded or opened by the
    // time it is put back.
    private var sized: SizedHome? = null

    // A second Shuffle keeps what stood before the first.
    fun shuffled(prefs: LauncherPrefs, home: SizedHome) {
        if (!on) {
            before = BeforeShuffle.of(prefs, home.profile)
            sized = home
        }
        on = true
    }

    // A choice made by hand after a Shuffle is the person's own, so a named
    // preset picked later leaves it, where it puts Shuffle's back.
    fun picked(was: LauncherPrefs, now: LauncherPrefs, home: SizedHome) {
        val old = BeforeShuffle.of(was, home.profile)
        val new = BeforeShuffle.of(now, home.profile)
        if (new.density != old.density) sized = home
        before = before?.changed(old, new)
    }

    // For a named preset: the writes under its own, none without a Shuffle first.
    // Shuffle left the grid of the other home screen alone, so the grid of the
    // one it was on isn't put there: it keeps its own.
    fun left(prefs: LauncherPrefs, home: SizedHome, night: Boolean): List<PrefWrite<*>> {
        val of = sized ?: home
        val back = before?.takeIf { on }?.writes(prefs, of.profile, night).orEmpty()
        on = false
        before = null
        sized = null
        return if (of.screen == home.screen) back else back.filterNot { it.spec in RunHome.SIZES }
    }

    fun save(out: Bundle) {
        out.putBoolean(KEY_ON, on)
        before?.let { out.putStringArray(KEY_BEFORE, it.encode()) }
        sized?.let {
            out.putString(KEY_SCREEN, it.screen.key)
            out.putInt(KEY_PROFILE, PROFILES.indexOf(it.profile))
        }
    }

    fun restore(saved: Bundle?) {
        on = saved?.getBoolean(KEY_ON, false) ?: false
        before = BeforeShuffle.decode(saved?.getStringArray(KEY_BEFORE))
        sized = saved?.getString(KEY_SCREEN)?.let { screen ->
            PROFILES.getOrNull(saved.getInt(KEY_PROFILE, -1))?.let { SizedHome(ScreenKind.of(screen), it) }
        }
    }

    private companion object {
        const val KEY_ON = "shuffled"
        const val KEY_BEFORE = "before_shuffle"
        const val KEY_SCREEN = "shuffled_screen"
        const val KEY_PROFILE = "shuffled_profile"
        val PROFILES = listOf(DeviceProfile.PHONE, DeviceProfile.MEDIUM, DeviceProfile.EXPANDED)
    }
}
