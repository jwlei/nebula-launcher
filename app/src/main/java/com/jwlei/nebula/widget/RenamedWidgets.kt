package com.jwlei.nebula.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.core.content.edit
import com.jwlei.nebula.data.DrawerDock
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.LauncherRepository
import com.jwlei.nebula.data.LostWidgets
import com.jwlei.nebula.data.WidgetIdSources
import com.jwlei.nebula.runLogged
import com.jwlei.nebula.widget.own.OwnWidget
import com.jwlei.nebula.widget.own.OwnWidgets
import com.jwlei.nebula.widget.own.PhotoStore

// Nebula: its own widgets on its own home screen, after the update that
// renamed its classes: Android keeps a widget by its provider's class, and
// dropped every one of them. Each gets a new id, bound to the provider's new
// name, before the home screen is first drawn; where Android won't without
// asking, it waits as a placeholder and one tap brings them all back
// (WidgetController.rebindRestoredWidgets).
//
// The process can end anywhere in this, so nothing old goes before the new is
// on disk: the ids bound are written down first, looks and pictures are
// copied, the layout and settings change in one write, which also ends this
// for good, and only then are the old looks deleted. A start that finds it
// unfinished does all of it again with the ids written down.
internal class RenamedWidgets(private val context: Context, private val repository: LauncherRepository) {

    private val manager = AppWidgetManager.getInstance(context)
    private val host = NebulaWidgetHost(context, NebulaWidgetHost.HOST_ID, live = false)
    private val journal = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    suspend fun putBack() {
        // A layout this build can't read is left alone, and looked at again.
        val (model, prefs) = repository.layoutAndSettings() ?: return
        MovedLooks.renameClasses(context)
        val held = host.appWidgetIds.toSet()
        val lost = LostWidgets.find(model, prefs, dockProviders(prefs, held)::get) { id, provider ->
            isOwn(provider) && !isBound(id, provider, held)
        }
        host.heldIds = { WidgetIdSources.referenced(model, prefs) }
        val begun = WidgetIdPairs.decode(journal.getString(KEY, null))
        val back = lost.mapNotNull { (old, provider) ->
            val new = begun[old]?.takeIf { isBound(it, provider, held) } ?: bound(provider)
            new?.let { old to it }
        }.toMap()
        journal.edit(commit = true) { putString(KEY, WidgetIdPairs.encode(back)) }
        MovedLooks.copy(context, back)
        MovedLooks.wait(context, LostWidgets.places(model, prefs, lost.keys - back.keys))
        repository.putWidgetsBack(lost, back)
        KeptLooks.forget(context, lost.keys - held)
        journal.edit(commit = true) { clear() }
        ClockWidgetProvider.updateAll(context)
        OwnWidgets.redrawAll(context)
    }

    private fun isOwn(provider: String) = provider.startsWith("${context.packageName}/")

    private fun isBound(id: Int, provider: String, held: Set<Int>): Boolean =
        id in held && providerOf(id) == provider

    private fun providerOf(id: Int): String? =
        runCatching { manager.getAppWidgetInfo(id) }.getOrNull()?.provider?.flattenToString()

    // Null where Android wants to ask first.
    private fun bound(provider: String): Int? {
        val id = host.allocateAppWidgetId()
        val allowed = runLogged("bind a widget again") {
            manager.bindAppWidgetIdIfAllowed(id, ComponentName.unflattenFromString(provider))
        }.getOrDefault(false)
        if (!allowed) host.deleteAppWidgetId(id)
        return id.takeIf { allowed }
    }

    // The drawer dock's dead widgets, told by the newest automatic backup
    // that names them, else by what is kept under their ids: a photo frame has
    // pictures and a changed Clock a style. Another stays unknown, its cell empty.
    private fun dockProviders(prefs: LauncherPrefs, held: Set<Int>): Map<Int, String> {
        val dead = DrawerExtras.of(prefs).dock.widgetIds() - held
        if (dead.isEmpty()) return emptyMap()
        val named = HashMap<Int, String>()
        repository.dockProvidersInBackups().forEach { providers ->
            providers.forEach { (key, provider) -> DrawerDock.widgetOf(key)?.let { named.putIfAbsent(it, provider) } }
        }
        val clocks = ClockStyles.stored(context)
        return dead.mapNotNull { id ->
            val provider = named[id]
                ?: OwnWidget.PHOTO.component(context).takeIf { PhotoStore.files(context, id).isNotEmpty() }
                ?: clocks[id]?.let(::clockOf)
            provider?.let { id to it }
        }.toMap()
    }

    // A Clock line has its date beside the time from the start (ClockStyle.LINE).
    private fun clockOf(style: ClockStyle): String {
        val kind = if (style.date == ClockStyle.DatePlace.BESIDE) {
            ClockLineWidgetProvider::class.java
        } else {
            ClockWidgetProvider::class.java
        }
        return ComponentName(context, kind).flattenToString()
    }

    private companion object {
        const val FILE = "nebula_renamed_widgets"
        const val KEY = "old_to_new"
    }
}
