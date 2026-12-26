package com.supernova.launcher.data

import com.supernova.launcher.data.PlacedIcons.Place
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlacedIconsTest {

    private fun app(id: String, place: ContainerType, edit: AppOverride? = null) = LauncherItem(
        id = id, itemType = ItemType.APP, container = place, packageName = "com.$id", className = "com.$id.Main",
        appEdit = edit
    )

    private val model = LauncherModel(
        version = CURRENT_MODEL_VERSION,
        items = listOf(
            app("home", ContainerType.WORKSPACE),
            app("named", ContainerType.WORKSPACE, AppOverride(customLabel = "Mine", iconBase64 = "PHOTO")),
            app("dock", ContainerType.DOCK),
            app("folder", ContainerType.FOLDER),
            LauncherItem(id = "group", itemType = ItemType.FOLDER, container = ContainerType.WORKSPACE, label = "Games")
        ),
        appOverrides = mapOf("0/com.dock/com.dock.Main" to AppOverride(customLabel = "Dialer"))
    )
    private val names = model.items.mapNotNull(AppItemEdits::appKey).associateWith { "icon" }

    private fun LauncherModel.edit(id: String) = items.first { it.id == id }.appEdit
    private fun LauncherModel.withIcons() = items.filter { it.appEdit?.iconDrawableName != null }.map { it.id }

    @Test
    fun onlyTheAppsInThePickedPlacesGetThePacksIcon() {
        fun put(vararg places: Place) = PlacedIcons.applied(model, places.toSet(), "com.pack", names).withIcons()
        assertEquals(listOf("home", "named"), put(Place.HOME))
        assertEquals(listOf("dock"), put(Place.DOCK))
        assertEquals(listOf("folder"), put(Place.FOLDERS))
        assertEquals(listOf("dock", "folder"), put(Place.DOCK, Place.FOLDERS))
    }

    // As one picked in Edit: the photo goes, the app's own name stays, and the
    // drawer's apps are not touched.
    @Test
    fun theNameStaysAndThePhotoGoes() {
        val after = PlacedIcons.applied(model, Place.entries.toSet(), "com.pack", names)
        assertEquals(
            AppOverride(iconPackPackage = "com.pack", iconDrawableName = "icon", customLabel = "Mine"),
            after.edit("named")
        )
        assertEquals(model.appOverrides, after.appOverrides)
    }

    @Test
    fun anAppThePackHasNoIconForKeepsTheOneItHas() {
        val after = PlacedIcons.applied(model, setOf(Place.HOME), "com.pack", names - "0/com.named/com.named.Main")
        assertEquals(model.edit("named"), after.edit("named"))
    }

    // What a pack's row counts and shows: by app, though two share an icon.
    @Test
    fun aPackCoversEachAppItHasAnIconFor() {
        val apps = PlacedIcons.apps(model, setOf(Place.HOME, Place.FOLDERS))
        assertEquals(listOf("icon", "icon", "icon"), PlacedIcons.covered(apps, names))
        assertEquals(listOf("icon", "icon"), PlacedIcons.covered(apps, names - "0/com.named/com.named.Main"))
        assertEquals(emptyList<String>(), PlacedIcons.covered(apps, emptyMap()))
    }

    @Test
    fun resetTakesOffTheIconsInThePickedPlacesOnly() {
        val worn = PlacedIcons.applied(model, Place.entries.toSet(), "com.pack", names)
        assertEquals(2, PlacedIcons.changed(worn, setOf(Place.HOME)))
        val after = PlacedIcons.reset(worn, setOf(Place.HOME))
        assertEquals(listOf("dock", "folder"), after.withIcons())
        assertNull(after.edit("home"))
        assertEquals(AppOverride(customLabel = "Mine"), after.edit("named"))
    }

    @Test
    fun undoPutsBackWhatWasThere() {
        val after = PlacedIcons.applied(model, setOf(Place.HOME), "com.pack", names)
        val replaced = PlacedIcons.replaced(model, after)
        assertEquals(setOf("home", "named"), replaced.keys)
        assertEquals(model, PlacedIcons.restored(after, replaced))
    }
}
