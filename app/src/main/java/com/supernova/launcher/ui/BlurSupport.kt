package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import androidx.annotation.StringRes
import com.supernova.launcher.R

// Nebula: whether the phone can blur behind a window, for the settings that
// offer it. Drawing asks WindowBlur.isSupported, which is only whether blur is
// on right now: Android turns it off in battery saver, and the settings went
// with it (Supernova #715).
//
// Android's answer is one of the phone (BLUR_PROPERTY) and several of the
// moment (battery saver, a developer option, heat, tunnelled video) in one, so
// the phone's is read by itself. One UI keeps Android's blur off whatever the
// property says and has its own, by model (SamsungBlur): there that decides.
enum class BlurSupport(@StringRes val note: Int? = null) {
    ON,
    BATTERY_SAVER(R.string.blur_off_battery_saver),
    DEVELOPER_OPTION(R.string.blur_off_developer_option),
    // Off for another reason: heat, or One UI's Reduce transparency and blur.
    OFF_FOR_NOW(R.string.blur_off_for_now),
    NEVER;

    // Whether to offer blur; note says why it doesn't show meanwhile.
    val canBlur: Boolean get() = this != NEVER

    // A strength as a preview draws it: none while blur is off.
    fun drawn(strength: Int): Int = if (this == ON) strength else 0

    // What the phone says. android and oneUi: whether it can blur in that
    // way, on or off; the switches turn off Android's alone.
    data class Phone(
        val blursNow: Boolean,
        val android: Boolean = false,
        val oneUi: Boolean = false,
        val batterySaver: Boolean = false,
        val developerOption: Boolean = false
    )

    companion object {
        private const val TAG = "BlurSupport"
        // What Android's own check starts from (CrossWindowBlurListeners).
        private const val BLUR_PROPERTY = "ro.surface_flinger.supports_background_blur"
        // Settings.Global.DISABLE_WINDOW_BLURS, hidden but readable.
        private const val DISABLE_WINDOW_BLURS = "disable_window_blurs"

        fun decide(phone: Phone): BlurSupport = when {
            phone.blursNow -> ON
            phone.android && phone.batterySaver -> BATTERY_SAVER
            phone.android && phone.developerOption -> DEVELOPER_OPTION
            phone.android || phone.oneUi -> OFF_FOR_NOW
            else -> NEVER
        }

        fun of(context: Context): BlurSupport = decide(
            Phone(
                blursNow = WindowBlur.isSupported(context),
                android = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !SamsungBlur.isOneUi && hasProperty,
                oneUi = SamsungBlur.modelCanBlur,
                batterySaver = context.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true,
                developerOption = runCatching {
                    Settings.Global.getInt(context.contentResolver, DISABLE_WINDOW_BLURS, 0) == 1
                }.getOrDefault(false)
            )
        )

        // Fixed for the phone, so read once.
        private val hasProperty: Boolean by lazy(::readProperty)

        // Android has no public way to ask this apart from whether blur is
        // on now, so the property is read as Android reads it. False where
        // that fails: blur is then offered only while it is on, as before.
        @SuppressLint("PrivateApi")
        private fun readProperty(): Boolean = runCatching {
            Class.forName("android.os.SystemProperties")
                .getMethod("getBoolean", String::class.java, Boolean::class.javaPrimitiveType)
                .invoke(null, BLUR_PROPERTY, false) as Boolean
        }.onFailure { Log.i(TAG, "Can't read $BLUR_PROPERTY: $it") }.getOrDefault(false)
    }
}
