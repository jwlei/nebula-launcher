package com.supernova.launcher.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

// How a setting's enum is written and read, in the store and in a backup
// alike: as its name. Reading is lenient, as each enum's fromName always
// was: any case, and a name this build doesn't know (a backup from a newer
// version, a look since removed) is the fallback instead of an error. So a
// LauncherPrefs field can be the enum itself without a backup ever failing
// to restore over one value.
open class SettingEnumSerializer<E : Enum<E>>(
    serialName: String,
    private val values: List<E>,
    private val fallback: E,
    // Names of values since removed, read back as the one standing in.
    private val aliases: Map<String, E> = emptyMap()
) : KSerializer<E> {

    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor(serialName, PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: E) = encoder.encodeString(value.name)

    override fun deserialize(decoder: Decoder): E = parse(decoder.decodeString())

    fun parse(name: String): E = values.firstOrNull { it.name.equals(name, ignoreCase = true) }
        ?: aliases.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value
        ?: fallback
}

// Nebula: how long the phone's lock, passed for the private apps, holds
// (AppLock). Leaving the home screen ends it whichever is picked; Ask every
// time ends it too as soon as what it opened closes.
@kotlinx.serialization.Serializable(with = UnlockLasts.Names::class)
enum class UnlockLasts(val holdsMs: Long) {
    LEAVE_HOME(Long.MAX_VALUE),
    MINUTE(MINUTE_MS),
    FIVE_MINUTES(FIVE_MINUTES_MS),
    EVERY_TIME(Long.MAX_VALUE);

    object Names : SettingEnumSerializer<UnlockLasts>("UnlockLasts", entries, MINUTE)
}

private const val MINUTE_MS = 60_000L
private const val FIVE_MINUTES_MS = 300_000L

// How the device is locked by the Lock screen action.
@kotlinx.serialization.Serializable(with = LockMethod.Names::class)
enum class LockMethod {
    ACCESSIBILITY,
    DEVICE_ADMIN,
    ROOT;

    object Names : SettingEnumSerializer<LockMethod>("LockMethod", entries, ACCESSIBILITY)
}

// Whether search opens over the whole screen or in a window. Nebula: the
// window at the top, growing down as its list fills (WINDOW), or standing
// on the keyboard and growing up (WINDOW_LOW).
@kotlinx.serialization.Serializable(with = SearchWindowMode.Names::class)
enum class SearchWindowMode {
    IMMERSIVE,
    WINDOW,
    WINDOW_LOW;

    // A card over the home screen, not the full-screen sheet.
    val floats: Boolean get() = this != IMMERSIVE

    object Names : SettingEnumSerializer<SearchWindowMode>("SearchWindowMode", entries, IMMERSIVE)
}
