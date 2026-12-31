package com.jwlei.nebula.ui

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import android.os.UserManager
import com.jwlei.nebula.R
import com.jwlei.nebula.appGraph
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.WorkProfiles
import com.jwlei.nebula.gesture.ActionShortcut
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.search.SearchResult
import com.jwlei.nebula.ui.settings.EnumLabels
import com.jwlei.nebula.widget.WidgetFeatures
import com.jwlei.nebula.widget.WidgetSizing

// One app's worth of addable things: its widgets and its
// CREATE_SHORTCUT shortcuts together under one collapsible row. The row
// itself is cheap; its contents read every widget's and shortcut's name,
// icon and size out of the app's own files, so they are only worked out
// (off the main thread) once the app is opened or searched.
class WidgetPickerGroup(
    // The app's package; "serial/package" for a work profile's copy.
    val key: String,
    val label: String,
    val icon: Drawable?,
    val widgetCount: Int,
    val shortcutCount: Int,
    // Works the contents out; slow, never call it on the main thread.
    val load: () -> WidgetPickerContents
)

class WidgetPickerContents(
    val widgets: List<WidgetPickerEntry.Widget>,
    val shortcuts: List<WidgetPickerEntry.Shortcut>
)

// The add sheet's tabs: widgets, and shortcuts (apps' own and the
// launcher's actions). Each lists only the apps that have its kind.
enum class WidgetPickerTab {
    WIDGETS, SHORTCUTS;

    // How many of this tab's kind an app has.
    fun countIn(widgetCount: Int, shortcutCount: Int): Int =
        if (this == WIDGETS) widgetCount else shortcutCount

    companion object {
        // The tabs with anything in them, given each app's (widgets,
        // shortcuts). One tab or none: the sheet shows no tab row.
        fun offered(counts: List<Pair<Int, Int>>): List<WidgetPickerTab> =
            entries.filter { tab -> counts.any { (widgets, shortcuts) -> tab.countIn(widgets, shortcuts) > 0 } }
    }
}

// What tapping a shortcut row does.
sealed interface ShortcutTarget {
    // An app's CREATE_SHORTCUT activity (direct dial, a settings page, ...).
    data class Create(val packageName: String, val activityName: String) : ShortcutTarget

    // Nebula: one an app's long-press menu has (PublishedShortcuts).
    data class Published(val shortcut: DragPayload.DrawerShortcut) : ShortcutTarget

    // One of the launcher's own actions placed as a home icon.
    data class Action(val action: GestureAction) : ShortcutTarget

    // A contact picked up from search, already resolved.
    data class Contact(val contact: SearchResult.Contact) : ShortcutTarget

    // Opens the any-activity picker.
    object Activities : ShortcutTarget
}

sealed interface WidgetPickerEntry {
    // A collapsible app row: icon, name, "N widgets, M shortcuts".
    data class Header(
        val key: String,
        val label: String,
        val icon: Drawable?,
        val widgetCount: Int,
        val shortcutCount: Int,
        val expanded: Boolean
    ) : WidgetPickerEntry

    data class Widget(
        val info: AppWidgetProviderInfo,
        val label: String,
        val appLabel: String,
        val spanX: Int,
        val spanY: Int,
        // Its app's icon, standing in for a preview the provider has none of.
        val appIcon: Drawable? = null,
        // Its size on the home grid at these spans, which a preview drawn
        // from the provider's own layout is laid out at before it is shrunk.
        val widthPx: Int = 0,
        val heightPx: Int = 0
    ) : WidgetPickerEntry

    // Two widgets side by side - a two-column preview grid.
    data class WidgetRow(val first: Widget, val second: Widget?) : WidgetPickerEntry

    data class Shortcut(
        val packageName: String,
        val label: String,
        val icon: Drawable?,
        val target: ShortcutTarget
    ) : WidgetPickerEntry
}

// How the sheet's icons are drawn. The launcher's own: every app icon as it
// shows on the home screen and in the drawer (pack, shape, glass, Edit), and
// any other icon through the same shape and glass. The default leaves them
// as the system hands them over.
class WidgetPickerIcons(
    // An app's icon, by package and profile serial, badged for its profile.
    val app: (packageName: String, userSerial: Long) -> Drawable? = { _, _ -> null },
    // Anything else: a shortcut's own icon, a launcher action tile.
    val render: (Drawable) -> Drawable = { it },
    // Nebula: an app shortcut's, as the app's menu shows it.
    val shortcut: (ShortcutInfo) -> Drawable? = { null }
) {
    companion object {
        fun of(catalog: com.jwlei.nebula.data.AppCatalog) =
            WidgetPickerIcons(catalog::appIconFor, catalog::renderActionTile) { catalog.shortcutIcon(it) }
    }
}

object WidgetPickerGroups {

    // Whether an app has anything for the picker: a listable widget in any
    // profile, or a shortcut activity. The long-press "Widgets" row shows
    // only then, where it opened a blank sheet before.
    fun offersAny(context: Context, packageName: String): Boolean {
        val widgets = runCatching {
            AppWidgetManager.getInstance(context).getInstalledProvidersForPackage(packageName, null)
        }.getOrDefault(emptyList())
        if (widgets.any(WidgetFeatures::listable)) return true
        // The launcher's own shortcut screen is for other apps (#591).
        return packageName != context.packageName && runCatching {
            context.packageManager.queryIntentActivities(
                Intent(Intent.ACTION_CREATE_SHORTCUT).setPackage(packageName), 0
            ).isNotEmpty()
        }.getOrDefault(false)
    }

    // Every installed app that offers widgets and/or shortcuts, grouped by
    // package and sorted by label. Runs off the main thread (binder + icons).
    fun build(
        context: Context,
        cellWidthPx: Int,
        cellHeightPx: Int,
        cols: Int,
        rows: Int,
        filterPackage: String? = null,
        filter: ((android.appwidget.AppWidgetProviderInfo) -> Boolean)? = null,
        icons: WidgetPickerIcons = WidgetPickerIcons()
    ): List<WidgetPickerGroup> {
        val pm = context.packageManager
        val me = Process.myUserHandle()
        val mySerial = runCatching {
            context.getSystemService(UserManager::class.java)?.getSerialNumberForUser(me)
        }.getOrNull() ?: 0L
        val grid = CellGrid(cellWidthPx, cellHeightPx, cols, rows)
        val providers = AppWidgetManager.getInstance(context)
            .getInstalledProvidersForProfile(me)
            .filter(WidgetFeatures::listable)
            .filter { filterPackage == null || it.provider.packageName == filterPackage }
            .filter { filter == null || filter(it) }

        // Nebula's own are in the launcher's row instead.
        val widgetsByPackage = providers.filter { it.provider.packageName != context.packageName }
            .groupBy { it.provider.packageName }

        val shortcutsByPackage = runCatching {
            pm.queryIntentActivities(Intent(Intent.ACTION_CREATE_SHORTCUT), 0)
        }.getOrDefault(emptyList())
            .filter { filterPackage == null || it.activityInfo.packageName == filterPackage }
            .filter { filter == null }
            // Its own "Nebula action" screen is for other apps (#591): the
            // launcher's row lists every action itself.
            .filter { it.activityInfo.packageName != context.packageName }
            .groupBy { it.activityInfo.packageName }

        // Nebula: and those of the apps' long-press menus. Not in one app's
        // own picker, opened from the menu that has them.
        val general = filterPackage == null && filter == null
        val published = if (general) PublishedShortcuts.byPackage(context, me) else emptyMap()

        val packages = (widgetsByPackage.keys + shortcutsByPackage.keys + published.keys).distinct()
        val personal = packages.mapNotNull { packageName ->
            val appLabel = runCatching {
                pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
            }.getOrNull() ?: return@mapNotNull null
            val icon = icons.app(packageName, mySerial)
                ?: runCatching { pm.getApplicationIcon(packageName) }.getOrNull()
            val infos = widgetsByPackage[packageName].orEmpty()
            val resolves = shortcutsByPackage[packageName].orEmpty()
            val menu = published[packageName].orEmpty()
            WidgetPickerGroup(packageName, appLabel, icon, infos.size, menu.size + resolves.size) {
                WidgetPickerContents(
                    widgetEntries(context, infos, appLabel, icon, grid),
                    PublishedShortcuts.entries(menu, mySerial, icon, icons) +
                        shortcutEntries(pm, appLabel, icon, resolves, icons)
                )
            }
        }
        val all = personal + workGroups(context, filterPackage, filter, grid, icons)
        // Nebula: one app's own picker was opened past its lock already.
        val shown = if (filterPackage == null) {
            withoutLocked(all, context.appGraph.preferences.latest, mySerial)
        } else {
            all
        }
        return shown.sortedWith(com.jwlei.nebula.data.LabelOrder.by { it.label })
    }

    // Nebula: the rows without the private apps' while those are locked, as
    // the activities picker leaves them out: a row names its app, and shows
    // its widgets. By profile, as the row's key has it: an app private at
    // work leaves the personal copy's row, and the other way round.
    fun withoutLocked(
        groups: List<WidgetPickerGroup>,
        prefs: LauncherPrefs?,
        ownSerial: Long
    ): List<WidgetPickerGroup> = groups.filterNot { group ->
        val serial = group.key.substringBefore('/', "").toLongOrNull() ?: ownSerial
        prefs != null && PackageLock.hides(prefs, serial, group.key.substringAfter('/'))
    }

    private fun shortcutEntries(
        pm: android.content.pm.PackageManager,
        appLabel: String,
        icon: Drawable?,
        resolves: List<android.content.pm.ResolveInfo>,
        icons: WidgetPickerIcons
    ): List<WidgetPickerEntry.Shortcut> = resolves.map { resolve ->
        val activity = resolve.activityInfo
        // A shortcut with no icon of its own wears its app's, as the
        // app's row does; one with its own gets the same shape and
        // glass.
        val own = if (activity.icon != 0) {
            runCatching { resolve.loadIcon(pm) }.getOrNull()?.let(icons.render)
        } else {
            null
        }
        WidgetPickerEntry.Shortcut(
            packageName = activity.packageName,
            label = runCatching { resolve.loadLabel(pm).toString() }.getOrNull().orEmpty().ifBlank { appLabel },
            icon = own ?: icon,
            target = ShortcutTarget.Create(activity.packageName, activity.name)
        )
    }.sortedWith(com.jwlei.nebula.data.LabelOrder.by { it.label })

    // Widgets (Nebula: and the apps' shortcuts) from work profiles, with the work badge on the app's name and
    // icon. Paused profiles offer none, and the private space stays out.
    private fun workGroups(
        context: Context,
        filterPackage: String?,
        filter: ((AppWidgetProviderInfo) -> Boolean)?,
        grid: CellGrid,
        icons: WidgetPickerIcons
    ): List<WidgetPickerGroup> {
        val pm = context.packageManager
        val userManager = context.getSystemService(UserManager::class.java)
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        if (userManager == null || launcherApps == null) return emptyList()
        val me = Process.myUserHandle()
        val profiles = runCatching { userManager.userProfiles }.getOrDefault(emptyList()).filter { user ->
            user != me && !isPrivateSpace(launcherApps, user) &&
                !runCatching { userManager.isQuietModeEnabled(user) }.getOrDefault(true)
        }
        return profiles.flatMap { user ->
            val serial = userManager.getSerialNumberForUser(user)
            val published = if (filterPackage == null && filter == null) {
                PublishedShortcuts.byPackage(context, user)
            } else {
                emptyMap()
            }
            val widgets = runCatching { AppWidgetManager.getInstance(context).getInstalledProvidersForProfile(user) }
                .getOrDefault(emptyList())
                .filter(WidgetFeatures::listable)
                .filter { filterPackage == null || it.provider.packageName == filterPackage }
                .filter { filter == null || filter(it) }
                .groupBy { it.provider.packageName }
            (widgets.keys + published.keys).mapNotNull { packageName ->
                val app = runCatching { launcherApps.getApplicationInfo(packageName, 0, user) }.getOrNull()
                    ?: return@mapNotNull null
                val infos = widgets[packageName].orEmpty()
                val menu = published[packageName].orEmpty()
                val appLabel = pm.getUserBadgedLabel(app.loadLabel(pm), user).toString()
                val icon = icons.app(packageName, serial)
                    ?: runCatching { pm.getUserBadgedIcon(app.loadUnbadgedIcon(pm), user) }.getOrNull()
                WidgetPickerGroup("$serial/$packageName", appLabel, icon, infos.size, menu.size) {
                    WidgetPickerContents(
                        widgetEntries(context, infos, appLabel, icon, grid),
                        PublishedShortcuts.entries(menu, serial, icon, icons)
                    )
                }
            }
        }
    }

    fun isPrivateSpace(launcherApps: LauncherApps, user: android.os.UserHandle): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && runCatching {
            launcherApps.getLauncherUserInfo(user)?.userType == UserManager.USER_TYPE_PROFILE_PRIVATE
        }.getOrDefault(false)

    // The cell size and grid a widget's starting spans are worked out on.
    class CellGrid(val cellWidthPx: Int, val cellHeightPx: Int, val cols: Int, val rows: Int)

    private fun widgetEntries(
        context: Context,
        infos: List<AppWidgetProviderInfo>,
        appLabel: String,
        appIcon: Drawable?,
        grid: CellGrid
    ): List<WidgetPickerEntry.Widget> = infos.map { info ->
        val spans = WidgetSizing.defaultSpans(context, info, grid.cellWidthPx, grid.cellHeightPx, grid.cols, grid.rows)
        WidgetPickerEntry.Widget(
            info = info,
            label = runCatching { info.loadLabel(context.packageManager) }.getOrNull().orEmpty().ifBlank { appLabel },
            appLabel = appLabel,
            spanX = spans.first,
            spanY = spans.second,
            appIcon = appIcon,
            widthPx = spans.first * grid.cellWidthPx,
            heightPx = spans.second * grid.cellHeightPx
        )
    }.sortedWith(com.jwlei.nebula.data.LabelOrder.by { it.label })

    // The launcher's own row, listed first: every launcher action plus the Activities picker, as shortcuts.
    // With the grid, Nebula's own widgets head it.
    fun launcherGroup(
        context: Context,
        icons: WidgetPickerIcons,
        grid: CellGrid? = null,
        // Nebula: non-null for a place that holds one widget: only the own
        // widgets this lets through, and no shortcuts.
        widgetsOnly: ((AppWidgetProviderInfo) -> Boolean)? = null
    ): WidgetPickerGroup {
        val renderTile = icons.render
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        val hasPrivateSpace = launcherApps != null && runCatching {
            WorkProfiles.privateSpace(launcherApps.profiles, Process.myUserHandle()) {
                isPrivateSpace(launcherApps, it)
            } != null
        }.getOrDefault(false)
        val offered = ActionShortcut.offered(ActionShortcut.homeChoices, hasPrivateSpace)
        val own = grid?.let { cells ->
            runCatching {
                AppWidgetManager.getInstance(context).getInstalledProvidersForPackage(context.packageName, null)
            }.getOrDefault(emptyList()).filter(WidgetFeatures::listable).let { listed ->
                val infos = listed.filter { widgetsOnly?.invoke(it) != false }
                val icon = androidx.appcompat.content.res.AppCompatResources.getDrawable(context, R.mipmap.ic_nebula)
                    ?.let(renderTile)
                widgetEntries(context, infos, context.getString(R.string.app_name), icon, cells)
            }
        }.orEmpty()
        // Only the row's own icon is drawn up front, so this row is ready
        // to show the moment the sheet opens; the action tiles are drawn
        // when it is opened.
        return WidgetPickerGroup(
            key = context.packageName,
            label = context.getString(R.string.app_name),
            icon = context.getDrawable(R.mipmap.ic_nebula)?.let(renderTile),
            widgetCount = own.size,
            shortcutCount = if (widgetsOnly != null) 0 else offered.size + 1,
        ) {
            val actions = offered.map { action ->
                WidgetPickerEntry.Shortcut(
                    packageName = context.packageName,
                    label = context.getString(EnumLabels.of(action)),
                    icon = context.getDrawable(ActionIcons.of(action))?.let(renderTile),
                    target = ShortcutTarget.Action(action)
                )
            }
            val activities = WidgetPickerEntry.Shortcut(
                packageName = context.packageName,
                label = context.getString(R.string.app_screens),
                icon = context.getDrawable(R.drawable.ic_action_drawer)?.let(renderTile),
                target = ShortcutTarget.Activities
            )
            WidgetPickerContents(own, if (widgetsOnly != null) emptyList() else actions + activities)
        }
    }
}
