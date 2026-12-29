package com.supernova.launcher.data

import com.supernova.launcher.feed.CardAction
import com.supernova.launcher.feed.FeedCard
import com.supernova.launcher.search.CustomSearchChip
import com.supernova.launcher.modes.AppRowLook
import com.supernova.launcher.modes.EditBar
import com.supernova.launcher.modes.Favorite
import com.supernova.launcher.modes.FavoriteWidget
import com.supernova.launcher.modes.HomeList
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.LettersLook
import com.supernova.launcher.modes.ModeGestures
import com.supernova.launcher.modes.ScreenGrid
import com.supernova.launcher.modes.ScreenSettings
import com.supernova.launcher.modes.SearchLook
import com.supernova.launcher.ui.DesktopSearchBarConfig
import com.supernova.launcher.ui.DrawerLetters
import com.supernova.launcher.ui.DrawerSearchBarConfig
import com.supernova.launcher.ui.DrawerTabOrder
import com.supernova.launcher.ui.IndexApps
import com.supernova.launcher.ui.LabelConfig
import com.supernova.launcher.ui.LabelOverride
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.ui.SearchFinds
import com.supernova.launcher.ui.theme.BarGlass
import com.supernova.launcher.ui.theme.ColorSpec
import com.supernova.launcher.ui.theme.Corners
import com.supernova.launcher.ui.theme.GradientPick
import com.supernova.launcher.ui.theme.IconColors
import com.supernova.launcher.ui.theme.ListColors
import com.supernova.launcher.ui.theme.ModeColors
import com.supernova.launcher.ui.theme.OwnBorder
import com.supernova.launcher.ui.theme.Spacing
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceShadow
import com.supernova.launcher.ui.theme.SurfaceStyle
import com.supernova.launcher.ui.theme.ThemeFile
import com.supernova.launcher.widget.BlurPanelConfig
import com.supernova.launcher.widget.ClockStyle
import com.supernova.launcher.widget.FolderWidgetSettings
import com.supernova.launcher.widget.KeptLook
import com.supernova.launcher.widget.WidgetShadow
import com.supernova.launcher.widget.own.BatterySettings
import com.supernova.launcher.widget.own.GlanceSettings
import com.supernova.launcher.widget.own.MediaSettings
import com.supernova.launcher.widget.own.PhotoSettings
import com.supernova.launcher.widget.own.ScreenTimeSettings
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.SerialKind
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.descriptors.elementDescriptors
import kotlinx.serialization.descriptors.elementNames
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.serializer
import org.junit.Assert.assertEquals
import org.junit.Test

// Nebula: what is kept as JSON (the layout, DrawerExtras and the other
// settings that share one text, a widget's own settings, themes, backups) is
// stored by its Kotlin names, and a value equal to its default isn't stored at
// all. So a renamed field loses what everyone stored in it, a changed default
// changes the setup of everyone who never touched it, and neither fails
// anywhere else. test/resources/stored-fields.txt has every such field with
// its type and default, a line each: "FolderLook.showName Boolean? = null".
//
// LauncherPrefs' own fields are PrefRegistryTest's, the names of enum values
// StoredEnumNamesTest's. LaunchableApp and MaterialSurfaces.WidgetColors are
// caches, worked out again.
class StoredFieldsTest {

    private val listed: Map<String, String> = checkNotNull(javaClass.getResource("/stored-fields.txt")).readText()
        .lines().filter { it.isNotBlank() && !it.startsWith("#") }.associateBy { it.substringBefore(' ') }

    private val now: Map<String, String> by lazy { holders.flatMap(::fields).associateBy { it.substringBefore(' ') } }

    @Test
    fun `every field stored is still there under its name`() {
        assertEquals(
            "Renamed or removed, and with it what everyone has stored in it. Give it its old name in the store " +
                "(@SerialName), or carry what it held into what replaces it, with a test, and take its line out of " +
                "stored-fields.txt",
            emptySet<String>(), listed.keys - now.keys
        )
    }

    @Test
    fun `every field keeps its type and its default`() {
        val both = listed.keys intersect now.keys
        assertEquals(
            "Another type can't read what is stored. Another default changes the setup of everyone who never chose, " +
                "and of those who chose the old one, which is not stored: keep it, and give the new one to new " +
                "installs (onboarding/NewInstallDefaults). If every user is to get it, change the line in " +
                "stored-fields.txt",
            both.map { listed[it] }.joinToString("\n"), both.map { now[it] }.joinToString("\n")
        )
    }

    @Test
    fun `every field is in the list`() {
        val added = (now - listed.keys).values
        assertEquals("New: add these lines to stored-fields.txt", "", added.joinToString("\n"))
    }

    // A class kept inside one of these must be one of them, or its fields go unwatched.
    @Test
    fun `every class stored inside another is watched too`() {
        val watched = holders.map { nameOf(it.serializer.descriptor) }.toSet()
        val inside = holders.flatMap { it.serializer.descriptor.elementDescriptors.flatMap(::classesIn) }.toSet()
        assertEquals("add to holders", emptySet<String>(), inside - watched - "LauncherPrefs")
    }

    // One stored class. required: what it can't be read without.
    private class Holder<T>(val serializer: KSerializer<T>, private val required: String = "{}") {
        fun defaults() = json.encodeToJsonElement(serializer, json.decodeFromString(serializer, required)).jsonObject
    }

    private fun fields(holder: Holder<*>): List<String> {
        val descriptor = holder.serializer.descriptor
        val defaults = holder.defaults()
        return descriptor.elementNames.mapIndexed { index, name ->
            val type = typeOf(descriptor.getElementDescriptor(index))
            val default = if (descriptor.isElementOptional(index)) "= ${short(defaults[name], type)}" else "required"
            "${nameOf(descriptor)}.$name $type $default"
        }
    }

    // A stored class as a default: only what is not that class' own default,
    // so a default changed there is one line and not one for each use.
    private fun short(value: JsonElement?, type: String): JsonElement? {
        val own = holders.firstOrNull { nameOf(it.serializer.descriptor) == type }?.defaults()
        return if (own == null || value !is JsonObject) value else JsonObject(value.filter { (k, v) -> own[k] != v })
    }

    private fun typeOf(type: SerialDescriptor): String {
        val inside = type.elementDescriptors.map(::typeOf)
        val name = when (type.kind) {
            StructureKind.LIST -> "List<${inside.single()}>"
            StructureKind.MAP -> "Map<${inside.joinToString(",")}>"
            is PrimitiveKind -> type.kind.toString().lowercase().replaceFirstChar(Char::uppercase)
            else -> nameOf(type)
        }
        return if (type.isNullable) "$name?" else name
    }

    private fun classesIn(type: SerialDescriptor): List<String> = when (type.kind) {
        StructureKind.CLASS -> listOf(nameOf(type))
        SerialKind.ENUM -> emptyList()
        else -> type.elementDescriptors.flatMap(::classesIn)
    }

    // The class' own name, with the one it stands in.
    private fun nameOf(type: SerialDescriptor) =
        type.serialName.removeSuffix("?").split('.').dropWhile { it.first().isLowerCase() }.joinToString(".")

    private companion object {
        val json = Json { encodeDefaults = true }

        val holders: List<Holder<*>> = listOf(
            // The layout.
            Holder(LauncherModel.serializer()),
            Holder(HomeLayout.serializer()),
            Holder(ScreenLayout.serializer()),
            Holder(LauncherItem.serializer(), """{"id":"a","itemType":"APP"}"""),
            Holder(AppOverride.serializer()),
            Holder(FolderLook.serializer()),
            Holder(FolderArrangement.serializer()),
            Holder(StackedWidget.serializer()),
            Holder(StackStyle.serializer()),
            Holder(OwnRoom.serializer()),
            Holder(FeedCard.serializer(), """{"id":"a"}"""),
            Holder(CardAction.serializer()),
            // The settings that share one text.
            Holder(DrawerExtras.serializer()),
            Holder(DrawerDock.serializer()),
            Holder(DrawerShortcut.serializer()),
            Holder(DockGesture.serializer(), """{"target":"a"}"""),
            Holder(TopRowPins.serializer()),
            Holder(AllTab.serializer()),
            Holder(FolderBehindBeside.serializer()),
            Holder(DrawerLetters.serializer()),
            Holder(DrawerTabOrder.serializer()),
            Holder(HomeScreens.serializer()),
            Holder(HomeList.serializer()),
            Holder(AppRowLook.serializer()),
            Holder(LettersLook.serializer()),
            Holder(SearchLook.serializer()),
            Holder(Favorite.serializer()),
            Holder(FavoriteWidget.serializer(), """{"id":1,"provider":"a"}"""),
            Holder(EditBar.serializer()),
            Holder(ModeGestures.serializer()),
            Holder(ScreenSettings.serializer()),
            Holder(ScreenGrid.serializer()),
            Holder(LabelConfig.serializer()),
            Holder(LabelOverride.serializer()),
            Holder(SearchBarConfig.serializer()),
            Holder(DesktopSearchBarConfig.serializer()),
            Holder(DrawerSearchBarConfig.serializer()),
            Holder(SearchFinds.serializer()),
            Holder(CustomSearchChip.serializer(), """{"name":"a","template":"https://a/%s"}"""),
            Holder(ThemedIconLook.serializer()),
            Holder(CustomShapeSpec.serializer()),
            // The surfaces' styles.
            Holder(StyleConfig.serializer()),
            Holder(SurfaceStyle.serializer()),
            Holder(ColorSpec.serializer()),
            Holder(ModeColors.serializer()),
            Holder(serializer<GradientPick>(), """{"index":0}"""),
            Holder(OwnBorder.serializer()),
            Holder(SurfaceShadow.serializer()),
            Holder(Spacing.serializer()),
            Holder(IndexApps.serializer()),
            // The widgets' own settings.
            Holder(BlurPanelConfig.serializer()),
            Holder(WidgetShadow.serializer()),
            Holder(ClockStyle.serializer()),
            Holder(FolderWidgetSettings.serializer()),
            Holder(FolderWidgetSettings.Source.serializer(), """{"kind":"HOME"}"""),
            Holder(MediaSettings.serializer()),
            Holder(BatterySettings.serializer()),
            Holder(GlanceSettings.serializer()),
            Holder(PhotoSettings.serializer()),
            Holder(ScreenTimeSettings.serializer()),
            // Files: backups and themes.
            Holder(BackupPayload.serializer(), """{"exportedAtEpochMs":0,"model":{},"prefs":{}}"""),
            Holder(BackupCopies.serializer(), """{"folder":"a"}"""),
            Holder(KeptLook.serializer()),
            Holder(ThemeFile.serializer()),
            Holder(Corners.serializer()),
            Holder(BarGlass.serializer()),
            Holder(ListColors.serializer()),
            Holder(IconColors.serializer())
        )
    }
}
