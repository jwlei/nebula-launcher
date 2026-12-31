package com.jwlei.nebula.widget

import android.content.SharedPreferences
import com.jwlei.nebula.data.BackupPayload
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherModel
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.LostWidgets
import com.jwlei.nebula.data.RenamedClasses
import com.jwlei.nebula.data.RestoredLayout
import com.jwlei.nebula.data.StackedWidget
import com.jwlei.nebula.data.WaitingWidget
import com.jwlei.nebula.data.WaitingWidgets
import com.jwlei.nebula.data.WidgetIdSources
import com.jwlei.nebula.data.WidgetPlace
import com.jwlei.nebula.data.WidgetStacks
import com.jwlei.nebula.feed.FeedCard
import com.jwlei.nebula.modes.Favorite
import com.jwlei.nebula.modes.FavoriteWidget
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.widget.own.PhotoSettings
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val NEW = "com.jwlei.nebula/com.jwlei.nebula.widget."

// Nebula's own widgets through a backup and back, with all but Android itself:
// what is exported and imported, and a home screen that binds the widgets a
// second time before the first ids are written, as one made again by the
// restored accent or dark mode does. The first ids then stayed in the layout
// for a moment only, and the looks went with them.
class RestoredLooksTest {

    private val clock = KeptLook(clock = ClockStyle(gradient = true, align = ClockStyle.Align.START, size = 110))
    private val line = KeptLook(clock = ClockStyle.LINE)
    private val folder = KeptLook(settings = """{"source":{"kind":"DRAWER","id":"#a0cd3c1161e4"}}""")
    private val photo = KeptLook(
        settings = Json.encodeToString(PhotoSettings.serializer(), PhotoSettings(shape = PhotoSettings.Shape.CIRCLE))
    )

    private val byPlace = mapOf("clock#0" to clock, "folder#0" to folder, "stack#0" to photo, "stack#1" to line)

    private fun widget(id: String, widgetId: Int, provider: String, vararg stacked: StackedWidget) = LauncherItem(
        id = id, itemType = ItemType.WIDGET, appWidgetId = widgetId, widgetProvider = provider,
        stacked = stacked.toList()
    )

    private fun layout(names: String) = LauncherModel(
        items = listOf(
            widget("clock", 25, "${names}ClockWidgetProvider"),
            widget("folder", 30, "${names}FolderWidgetProvider"),
            widget(
                "stack", 31, "${names}own.PhotoWidgetProvider",
                StackedWidget(32, "${names}ClockLineWidgetProvider")
            )
        )
    )

    private val looks = mapOf(25 to clock, 30 to folder, 31 to photo, 32 to line)

    // One phone, by what Android and the app's own files hold.
    private inner class Phone(var model: LauncherModel, var looks: Map<Int, KeptLook>) {
        val host = WidgetIdSources.referenced(model, LauncherPrefs()).toMutableSet()
        private var next = 100
        private val waiting = WaitingLooks(MapPreferences())

        fun export(): String = Json.encodeToString(
            BackupPayload.serializer(),
            BackupPayload(
                exportedAtEpochMs = 0, model = model, prefs = LauncherPrefs(),
                widgetLooks = KeptLooks.collect(WidgetPlace.all(model, LauncherPrefs()), waiting.all()) {
                    looks[it] ?: KeptLook()
                }
            )
        )

        // Clear data leaves the host's ids; the next start takes them.
        fun cleared(swept: Boolean = true) {
            model = LauncherModel()
            looks = emptyMap()
            waiting.keepOnly(emptySet())
            if (swept) host.clear()
        }

        fun import(written: String) {
            val payload = Json.decodeFromString(BackupPayload.serializer(), RenamedClasses.text(written))
            val bound = WidgetStacks.run { payload.model.items.flatMap(::of) }
                .filter { it.appWidgetId in host }.associate { it.appWidgetId to it.provider }
            val restored = RestoredLayout.of(payload.model, { _, _ -> true }, { id, by -> bound[id] == by }).model
            val sorted = KeptLooks.sorted(WidgetPlace.all(restored, LauncherPrefs()), payload.widgetLooks)
            waiting.add(sorted.waiting)
            model = restored
            waiting.keepOnly(sorted.waiting.keys)
            looks = looks + sorted.bound
        }

        // What a home screen binds of the layout as it sees it now.
        fun binds(): List<Triple<WaitingWidget, String, Int>> = model.items.flatMap { item ->
            WidgetStacks.of(item).mapIndexedNotNull { index, widget ->
                widget.provider?.takeIf { widget.appWidgetId == null }?.let {
                    host += ++next
                    Triple(WaitingWidget.OnPage(item.id, index), it, next)
                }
            }
        }

        // One of them is written, in its turn.
        fun write(bind: Triple<WaitingWidget, String, Int>) {
            val (place, provider, id) = bind
            val given = WaitingWidgets.layout(model, place, provider, id)
            if (given == null) {
                host -= id
            } else {
                model = given
                waiting.take(place.place)?.let { looks = looks + (id to it) }
            }
        }

        // Two home screens, both before a single id is written.
        fun boundTwice() = (binds() + binds()).forEach(::write)

        fun assertWhole() {
            val shown = WidgetPlace.all(model, LauncherPrefs()).associate { (place, id) -> place to looks[id] }
            assertEquals(byPlace, shown)
            assertEquals("ids no widget has", WidgetIdSources.referenced(model, LauncherPrefs()), host)
        }
    }

    // As RenamedWidgets leaves it: every widget under its new class and a new
    // id, its look with it.
    private fun upgraded(): Phone {
        val old = LauncherModel.serializer().let { Json.encodeToString(it, layout(NEW)) }
        val named = Json.decodeFromString(LauncherModel.serializer(), RenamedClasses.text(old))
        val back = looks.keys.associateWith { it + 20 }
        return Phone(LostWidgets.layout(named, back.keys, back), KeptLooks.moved(looks, back))
    }

    @Test
    fun anUpgradedPhonesBackupBringsEveryLookBack() {
        val phone = upgraded()
        phone.assertWhole()
        val written = phone.export()
        assertEquals(written, RenamedClasses.text(written))
        phone.cleared()
        phone.import(written)
        phone.boundTwice()
        phone.assertWhole()
    }

    @Test
    fun aFreshInstallsBackupBringsEveryLookBack() {
        val phone = Phone(layout(NEW), looks)
        val written = phone.export()
        phone.cleared()
        phone.import(written)
        phone.boundTwice()
        phone.assertWhole()
        // And once more, over the layout that is there now.
        phone.import(phone.export())
        phone.boundTwice()
        phone.assertWhole()
    }

    // Restored before the first start's sweep: its ids are still bound.
    @Test
    fun widgetsStillBoundKeepTheirIdsAndLooks() {
        val phone = Phone(layout(NEW), looks)
        val written = phone.export()
        phone.cleared(swept = false)
        phone.import(written)
        assertEquals(emptyList<Any>(), phone.binds())
        phone.assertWhole()
    }

    // Exported while they wait for a tap: the looks are in no widget's name.
    @Test
    fun aBackupOfWaitingWidgetsHasTheirLooks() {
        val phone = Phone(LauncherModel(), emptyMap())
        phone.import(Phone(layout(NEW), looks).export())
        val written = phone.export()
        phone.cleared()
        phone.import(written)
        phone.boundTwice()
        phone.assertWhole()
    }

    @Test
    fun anIdGoesOnlyToTheWidgetThatWaitsForIt() {
        val place = WaitingWidget.OnPage("clock", 0)
        val by = "${NEW}ClockWidgetProvider"
        assertNull(WaitingWidgets.layout(layout(NEW), place, by, 100))
        val waits = LauncherModel(items = listOf(widget("clock", 0, by).copy(appWidgetId = null)))
        assertNull(WaitingWidgets.layout(waits, place, "${NEW}FolderWidgetProvider", 100))
        assertEquals(100, WaitingWidgets.layout(waits, place, by, 100)?.items?.single()?.appWidgetId)
    }

    @Test
    fun aRestoreThatFailsLeavesTheLooksThatWaited() {
        val waiting = WaitingLooks(MapPreferences())
        waiting.add(mapOf("clock#0" to clock, "folder#0" to folder))
        val failed = runCatching {
            runBlocking { waiting.during(mapOf("clock#0" to line, "stack#0" to photo)) { error("disk full") } }
        }
        assertEquals("disk full", failed.exceptionOrNull()?.message)
        assertEquals(mapOf("clock#0" to clock, "folder#0" to folder), waiting.all())
        runBlocking { waiting.during(mapOf("clock#0" to line)) {} }
        assertEquals(mapOf("clock#0" to line, "folder#0" to folder), waiting.all())
    }

    // A feed card's and a favorite's widget: their places are the ones they
    // wait in, and the first id stays there too.
    @Test
    fun cardsAndFavoritesAreKeptAndBoundOnce() {
        val by = "${NEW}ClockWidgetProvider"
        val card = FeedCard(id = "card", appWidgetId = 3, widgetProvider = by)
        val prefs = HomeScreens.withList(LauncherPrefs()) {
            copy(favorites = listOf(Favorite(app = "0/a/b"), Favorite(widget = FavoriteWidget(9, by))))
        }
        assertEquals(
            listOf(WidgetPlace.Placed("card#0", 3), WidgetPlace.Placed(WidgetPlace.favorite(-2), 9)),
            WidgetPlace.all(LauncherModel(feedCards = listOf(card)), prefs)
        )

        val model = LauncherModel(feedCards = listOf(card.copy(appWidgetId = null)))
        val bound = checkNotNull(WaitingWidgets.layout(model, WaitingWidget.OnCard("card"), by, 50))
        assertEquals("50", bound.feedCards.single().featuredTarget)
        assertNull(WaitingWidgets.layout(bound, WaitingWidget.OnCard("card"), by, 51))

        val waits = com.jwlei.nebula.modes.FavoriteWidgets.withStaleCleared(prefs) { _, _ -> false }
        val place = WaitingWidget.InFavorites(-2)
        val given = checkNotNull(WaitingWidgets.settings(waits, place, by, 50))
        assertEquals(setOf(50), WidgetIdSources.referenced(LauncherModel(), given))
        assertNull(WaitingWidgets.settings(given, place, by, 51))
    }
}

// Shared preferences over a map.
private class MapPreferences : SharedPreferences {
    private val held = mutableMapOf<String, Any?>()

    override fun getAll(): Map<String, *> = held.toMap()
    override fun getString(key: String, default: String?) = held[key] as? String ?: default
    override fun contains(key: String) = key in held
    override fun edit(): SharedPreferences.Editor = Edits()
    override fun getStringSet(key: String, default: Set<String>?) = error("strings only")
    override fun getInt(key: String, default: Int) = error("strings only")
    override fun getLong(key: String, default: Long) = error("strings only")
    override fun getFloat(key: String, default: Float) = error("strings only")
    override fun getBoolean(key: String, default: Boolean) = error("strings only")
    override fun registerOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener
    ) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener
    ) = Unit

    private inner class Edits : SharedPreferences.Editor {
        override fun putString(key: String, value: String?) = apply { held[key] = value }
        override fun remove(key: String) = apply { held.remove(key) }
        override fun clear() = apply { held.clear() }
        override fun commit() = true
        override fun apply() = Unit
        override fun putStringSet(key: String, values: Set<String>?) = error("strings only")
        override fun putInt(key: String, value: Int) = error("strings only")
        override fun putLong(key: String, value: Long) = error("strings only")
        override fun putFloat(key: String, value: Float) = error("strings only")
        override fun putBoolean(key: String, value: Boolean) = error("strings only")
    }
}
