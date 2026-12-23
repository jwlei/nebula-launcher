package com.supernova.launcher.onboarding

import android.os.Bundle
import com.supernova.launcher.data.DeviceProfile
import com.supernova.launcher.data.IconShape
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PrefWrite

// Nebula: what Shuffle draws beyond its preset (a shape, a finish, a grid and
// a lettering), as they stood before the first Shuffle. A named preset picked
// after one puts them back first: a preset sets colours and materials alone,
// and the person who went back to "Nebula" got Shuffle's hexagons, its packed
// grid and its hidden names under it.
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

    // For the saved instance state: a rotation between Shuffle and the
    // preset keeps it.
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

// Nebula: the preset step's Shuffle as the activity holds it: whether it was
// the last pick there (so it, not a preset, shows as chosen), and what to put
// back when a named preset follows it.
internal class ShufflePick {

    var on = false
        private set

    private var before: BeforeShuffle? = null

    // A second Shuffle keeps what stood before the first.
    fun shuffled(prefs: LauncherPrefs, profile: DeviceProfile) {
        if (!on) before = BeforeShuffle.of(prefs, profile)
        on = true
    }

    // A choice made by hand after a Shuffle is the person's own, so a named
    // preset picked later leaves it, where it puts Shuffle's back.
    fun picked(was: LauncherPrefs, now: LauncherPrefs, profile: DeviceProfile) {
        before = before?.changed(BeforeShuffle.of(was, profile), BeforeShuffle.of(now, profile))
    }

    // A named preset was picked: the writes that go under its own, which are
    // none unless a Shuffle came before it.
    fun left(prefs: LauncherPrefs, profile: DeviceProfile, night: Boolean): List<PrefWrite<*>> {
        val back = before?.takeIf { on }?.writes(prefs, profile, night).orEmpty()
        on = false
        before = null
        return back
    }

    fun save(out: Bundle) {
        out.putBoolean(KEY_ON, on)
        before?.let { out.putStringArray(KEY_BEFORE, it.encode()) }
    }

    fun restore(saved: Bundle?) {
        on = saved?.getBoolean(KEY_ON, false) ?: false
        before = BeforeShuffle.decode(saved?.getStringArray(KEY_BEFORE))
    }

    private companion object {
        const val KEY_ON = "shuffled"
        const val KEY_BEFORE = "before_shuffle"
    }
}
