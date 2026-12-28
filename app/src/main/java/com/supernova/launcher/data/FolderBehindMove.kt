package com.supernova.launcher.data

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import com.supernova.launcher.ui.FolderBehindEffect
import com.supernova.launcher.ui.FolderBehindParts
import com.supernova.launcher.ui.FolderOver
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject

// Nebula: test builds had one amount for both places, a mark that turned it
// off and a choice of the home screen, the drawer or both. Carried into an
// amount for each place as the store opens and as a backup is read, once:
// DrawerExtras no longer has the fields, so what is written is without them.
object FolderBehindMove {

    // The mark and the choice each effect had.
    private val fields = mapOf(
        FolderBehindEffect.DARKEN to ("folderDimOff" to "folderDimIn"),
        FolderBehindEffect.BLUR to ("folderBlurOff" to "folderBlurIn")
    )

    // Null with nothing to carry.
    private fun moved(prefs: LauncherPrefs): LauncherPrefs? {
        val old = prefs.drawerExtras.takeIf { it.isNotEmpty() }
            ?.let { runCatching { Json.parseToJsonElement(it).jsonObject }.getOrNull() }
        if (old == null || fields.values.none { (off, on) -> off in old || on in old }) return null
        val bare = DrawerExtras.with(prefs) { this }
        return fields.entries.fold(bare) { out, (effect, names) ->
            val off = (old[names.first] as? JsonPrimitive)?.booleanOrNull == true
            val on = (old[names.second] as? JsonPrimitive)?.content.orEmpty()
            effect.write(out, amounts(effect.read(out).home.now, off, on))
        }
    }

    // One left out by the choice had none there; the mark kept the amount.
    private fun amounts(shared: Int, off: Boolean, on: String): FolderBehindEffect.Amounts {
        fun at(over: FolderOver): FolderBehindEffect.Amount {
            val leftOut = FolderOver.entries.any { it != over && it.name.equals(on, ignoreCase = true) }
            return when {
                leftOut -> FolderBehindEffect.Amount(0)
                off -> FolderBehindEffect.Amount(shared).to(0)
                else -> FolderBehindEffect.Amount(shared)
            }
        }
        return FolderBehindEffect.Amounts(at(FolderOver.HOME), at(FolderOver.DRAWER))
    }

    fun carried(prefs: LauncherPrefs): LauncherPrefs = moved(prefs) ?: prefs

    object Migration : DataMigration<Preferences> {
        private fun of(values: Preferences) =
            if (Pref.drawerExtras.key in values) moved(LauncherPreferences.decode(values)) else null

        override suspend fun shouldMigrate(currentData: Preferences): Boolean = of(currentData) != null

        override suspend fun migrate(currentData: Preferences): Preferences {
            val moved = of(currentData) ?: return currentData
            return currentData.toMutablePreferences().also { target ->
                FolderBehindParts.writes(moved).forEach { it.into(target) }
            }
        }

        override suspend fun cleanUp() = Unit
    }
}
