package com.supernova.launcher.data

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

// Decodes canned persisted-JSON fixtures the way LauncherRepository does and
// runs them through the migration chain, so old installs keep decoding as the
// model grows.
class ModelMigrationsTest {

    // Mirrors LauncherRepository's configuration.
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun versionlessJsonDecodesAsV1AndMigratesToCurrent() {
        val raw = """
            {"items":[
              {"id":"a","itemType":"APP","page":2,"cellX":1,"cellY":1,
               "label":"A","packageName":"com.example","className":"com.example.Main"}
            ]}
        """.trimIndent()

        val decoded = json.decodeFromString<LauncherModel>(raw)
        assertEquals(1, decoded.version)

        val migrated = ModelMigrations.migrate(decoded)
        assertEquals(CURRENT_MODEL_VERSION, migrated.version)
        // v1 predates userSerial; decode must stamp the primary user.
        assertEquals(0L, migrated.items.single().userSerial)
        // v3 derives page count from the pages workspace items occupy.
        assertEquals(3, migrated.pageCount)
        assertEquals(0, migrated.defaultPage)
    }

    @Test
    fun dockItemsDoNotInflateDerivedPageCount() {
        val raw = """
            {"version":2,"items":[
              {"id":"a","itemType":"APP","container":"DOCK","page":5,
               "label":"A","packageName":"p","className":"c"},
              {"id":"b","itemType":"APP","container":"WORKSPACE","page":1,
               "label":"B","packageName":"p","className":"c"}
            ]}
        """.trimIndent()

        val migrated = ModelMigrations.migrate(json.decodeFromString<LauncherModel>(raw))
        assertEquals(2, migrated.pageCount)
    }

    @Test
    fun explicitPageCountSurvivesWhenLargerThanDerived() {
        val model = LauncherModel(version = 2, items = emptyList(), pageCount = 4)
        assertEquals(4, ModelMigrations.migrate(model).pageCount)
    }

    // A canned v4 document (as a phase-6 build persisted it: no feedCards
    // key at all) must decode with the default-supplied empty list and
    // migrate to v5 with only the version stamped.
    @Test
    fun v4FixtureMigratesToV5WithEmptyFeedCards() {
        val raw = """
            {"version":4,"items":[
              {"id":"a","itemType":"APP","container":"WORKSPACE","page":0,"cellX":1,"cellY":2,
               "label":"A","packageName":"com.example","className":"com.example.Main","userSerial":0}
            ],"pageCount":2,"defaultPage":1,
             "appOverrides":{"0/com.example/com.example.Main":{"customLabel":"Renamed"}}}
        """.trimIndent()

        val decoded = json.decodeFromString<LauncherModel>(raw)
        assertEquals(4, decoded.version)
        val migrated = ModelMigrations.migrate(decoded)
        assertEquals(CURRENT_MODEL_VERSION, migrated.version)
        // Layout and overrides are untouched and feedCards arrives as the
        // default empty list; v6 gives the placed copy the shared name.
        assertEquals(
            decoded.items.map { it.copy(appEdit = AppOverride(customLabel = "Renamed")) },
            migrated.items
        )
        assertEquals(2, migrated.pageCount)
        assertEquals(1, migrated.defaultPage)
        assertEquals("Renamed", migrated.appOverrides["0/com.example/com.example.Main"]?.customLabel)
        assertEquals(emptyList<com.supernova.launcher.feed.FeedCard>(), migrated.feedCards)
    }

    // A v5 document written before intentUri/iconBase64 existed must decode
    // with both null (they are default-supplied), so no migration is needed.
    @Test
    fun v5FixtureWithoutIntentFieldsDecodesWithNulls() {
        val raw = """
            {"version":5,"items":[
              {"id":"s","itemType":"SHORTCUT","container":"WORKSPACE","page":0,
               "label":"S","packageName":"com.x","shortcutId":"sc1","userSerial":0}
            ],"pageCount":1,"defaultPage":0}
        """.trimIndent()
        val migrated = ModelMigrations.migrate(json.decodeFromString<LauncherModel>(raw))
        assertEquals(CURRENT_MODEL_VERSION, migrated.version)
        val item = migrated.items.single()
        assertEquals(null, item.intentUri)
        assertEquals(null, item.iconBase64)
        assertEquals("sc1", item.shortcutId)
    }

    @Test
    fun currentVersionModelPassesThroughUnchanged() {
        val model = LauncherModel(
            version = CURRENT_MODEL_VERSION,
            items = listOf(LauncherItem(id = "x", itemType = ItemType.FOLDER, label = "F")),
            pageCount = 2,
            defaultPage = 1
        )
        assertEquals(model, ModelMigrations.migrate(model))
    }

    // v7 counts a widget's cells in steps per axis: a v6 widget on half
    // cells is on halves both ways, and still writes halfCells for older
    // builds.
    @Test
    fun v6HalfCellWidgetsMigrateToHalfSteps() {
        val raw = """
            {"version":6,"items":[
              {"id":"w","itemType":"WIDGET","cellX":1,"cellY":2,"spanX":5,"spanY":4,"halfCells":true},
              {"id":"v","itemType":"WIDGET","cellX":1,"cellY":2,"spanX":2,"spanY":2}
            ]}
        """.trimIndent()

        val migrated = ModelMigrations.migrate(json.decodeFromString<LauncherModel>(raw))

        assertEquals(CURRENT_MODEL_VERSION, migrated.version)
        val (half, whole) = migrated.items
        assertEquals(listOf(2, 2, true), listOf(half.unitsX, half.unitsY, half.halfCells))
        assertEquals(listOf(1, 1, false), listOf(whole.unitsX, whole.unitsY, whole.halfCells))
        assertEquals(WorkspaceGeometry.CellRect(0.5f, 1f, 3f, 3f), WorkspaceGeometry.itemRect(half, 5, 6))
    }

    // A v7 store an older build wrote back keeps its version but loses the
    // steps: halfCells alone still reads as halves.
    @Test
    fun halfCellsWithoutStepsReadAsHalvesAtAnyVersion() {
        val raw = """
            {"version":7,"items":[
              {"id":"w","itemType":"WIDGET","cellX":1,"cellY":2,"spanX":5,"spanY":4,"halfCells":true}
            ]}
        """.trimIndent()

        val item = ModelMigrations.migrate(json.decodeFromString<LauncherModel>(raw)).items.single()

        assertEquals(WidgetUnits.Steps(2, 2), WidgetUnits.of(item))
    }

    // Only one card is fullscreen: a store written before that rule is
    // put right on decode.
    @Test
    fun decodeKeepsOneFullscreenCard() {
        val raw = """
            {"version":6,"items":[],"feedCards":[
              {"id":"a","fillPage":true},
              {"id":"b","fillPage":true},
              {"id":"c"}
            ]}
        """.trimIndent()

        val cards = ModelMigrations.migrate(json.decodeFromString<LauncherModel>(raw)).feedCards

        assertEquals(listOf(true, false, false), cards.map { it.fillPage })
    }
}
