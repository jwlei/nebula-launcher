package com.jwlei.nebula.ui

import android.content.Context
import android.graphics.drawable.Drawable
import android.os.Process
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.drawable.toDrawable
import com.jwlei.nebula.data.AllTab
import com.jwlei.nebula.data.AppOverride
import com.jwlei.nebula.data.IconThread
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.FolderLook
import com.jwlei.nebula.data.GalleryIconCodec
import com.jwlei.nebula.data.isLargeIcon
import com.jwlei.nebula.data.GroupPick
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SwipeIcon
import com.jwlei.nebula.gesture.ActionShortcut
import com.jwlei.nebula.notification.BadgeTarget
import com.jwlei.nebula.notification.NebulaNotificationListener
import com.jwlei.nebula.ui.theme.Styles
import com.jwlei.nebula.ui.theme.SurfaceId

// The icons the launcher draws beyond an app's own: a folder's preview (or
// the picture or pack icon picked for it), a shortcut's stored picture, and
// the notification badge over any of them. One place for the home screen,
// the dock, the drawer and the folders opened from them, so the appearance
// settings (shape, outline, badge style) apply the same everywhere. Reads
// the settings as they stand at each call.
class ItemIcons(private val context: Context, private val viewModel: LauncherViewModel) {

    // Dynamic badges' pictures, rendered once per notification.
    private val badgeFaces by lazy { BadgeFaces(context.applicationContext) }

    // A home, dock or folder item's: an app shortcut's counts only the
    // notifications about it (#388).
    fun withBadge(icon: Drawable?, item: LauncherItem): Drawable? =
        withBadge(icon, item.packageName, item.className, item.userSerial, item.shortcutId)

    // The badge, over the icon greyed first when the app is paused
    // (PausedIcon): every caller (home, dock, drawer, folders) gets both.
    fun withBadge(
        icon: Drawable?,
        packageName: String?,
        className: String?,
        userSerial: Long,
        shortcutId: String? = null
    ): Drawable? {
        val prefs = viewModel.state.value.prefs
        val paused = PausedIcon.of(icon, viewModel.state.value, userSerial, packageName)
        val shown = if (shortcutId == null) withLock(paused, prefs, "$userSerial/$packageName/$className") else paused
        val target = packageName
            ?.takeIf { prefs.badge.badges && badgeAllowed(prefs, it, className, userSerial) }
            ?.let { badgeTarget(it, userSerial, shortcutId, className) }
        // Nebula: one just gone is still drawn, on its way out (BadgePops).
        val held = BadgePops.shown(listOfNotNull(target), NebulaNotificationListener.badgeState.value)
        if (shown == null || packageName == null || held.count <= 0) {
            return if (shortcutId == null) withNewDot(shown, packageName, className, userSerial) else shown
        }
        // The icon's dominant color, computed and cached at render time: what
        // Dots are colored with and what a picture-less Dynamic badge falls
        // back to. Before the first render the badge color stands in.
        val iconColor = viewModel.appCatalog().dominantColorFor(userSerial, packageName, className)
        // A private app's badge is a plain dot until the unlock: its picture
        // can be a sender's face.
        val locked = PackageLock.hides(prefs, userSerial, packageName)
        val badge = BadgeLook(prefs, context.resources.displayMetrics.density).wrap(shown, held.count, iconColor)
        badge.pop = held.pop
        if (BadgeStyle.effective(prefs) == BadgeStyle.DYNAMIC && !locked) {
            target?.let(held.among::face)?.let {
                val color = iconColor ?: BadgeDrawable.DEFAULT_BADGE_COLOR
                badge.face = badgeFaces.bitmapFor(it, color) { late -> badge.face = late }
            }
        }
        return badge
    }

    // Nebula: an app not opened since it was installed has a dot where nothing
    // counts on it. With Notification badges off too (#57), and whichever Badged
    // apps are picked: it is no notification, and it came after them. Its own
    // switch and time are in the state already (NewApps.dotted).
    fun isNew(packageName: String?, className: String?, userSerial: Long): Boolean =
        "$userSerial/$packageName/${className.orEmpty()}" in viewModel.state.value.unopened

    private fun withNewDot(icon: Drawable?, packageName: String?, className: String?, userSerial: Long): Drawable? {
        if (icon == null || !isNew(packageName, className, userSerial)) return icon
        val color = viewModel.appCatalog().dominantColorFor(userSerial, packageName, className)
        return BadgeLook(viewModel.state.value.prefs, context.resources.displayMetrics.density).newDot(icon, color)
    }

    // Nebula: a private app's padlock (LockBadge) while the lock is open, so
    // in the Private apps card and Search by index it shows what it is.
    private fun withLock(icon: Drawable?, prefs: LauncherPrefs, key: String): Drawable? =
        if (AppLock.isLocked(prefs, key) && AppLock.unlocked()) LockBadge.of(context, icon) else icon

    // Per-app badge filter: an empty set badges everything.
    private fun badgeAllowed(
        prefs: LauncherPrefs,
        packageName: String,
        className: String?,
        userSerial: Long
    ): Boolean = BadgedApps.shows(prefs.badge.badgeApps, "$userSerial/$packageName/${className.orEmpty()}")

    // className: a drawer shortcut's names it (DrawerShortcuts).
    private fun badgeTarget(
        packageName: String, userSerial: Long, ownId: String?, className: String? = null
    ): BadgeTarget {
        val shortcutId = ownId ?: com.jwlei.nebula.data.DrawerShortcuts.idOf(className)
        val user = viewModel.appCatalog().userForSerial(userSerial) ?: Process.myUserHandle()
        return BadgeTarget("${user.hashCode()}/$packageName", shortcutId)
    }

    // What a folder's badge sums the count of: its members, honoring the
    // badge allowlist; none unless folder badges are on.
    private fun folderTargets(folder: LauncherItem): List<BadgeTarget> {
        val prefs = viewModel.state.value.prefs
        if (!prefs.badge.badges || !prefs.folders.folderBadges) return emptyList()
        return viewModel.folderLeaves(folder.id).mapNotNull { member ->
            member.packageName
                ?.takeIf { badgeAllowed(prefs, it, member.className, member.userSerial) }
                ?.let { badgeTarget(it, member.userSerial, member.shortcutId) }
        }
    }

    // Nebula: a home folder's icon with that sum on it.
    fun withFolderBadge(icon: Drawable, folder: LauncherItem): Drawable = withSum(icon, folderTargets(folder))

    // Nebula: an app's count where it is no home item, the drawer's tiles:
    // what withBadge draws on them, for a screen reader to say.
    fun badgeCount(packageName: String, className: String?, userSerial: Long): Int {
        val prefs = viewModel.state.value.prefs
        if (!prefs.badge.badges || !badgeAllowed(prefs, packageName, className, userSerial)) return 0
        val target = badgeTarget(packageName, userSerial, null, className)
        return NebulaNotificationListener.badgeState.value.count(target)
    }

    // Wraps an icon in a badge with these apps' count, or not at all. Folders
    // have no single app, so a Dynamic badge is a dot in the badge color there.
    private fun withSum(icon: Drawable, targets: List<BadgeTarget>): Drawable {
        val held = BadgePops.shown(targets, NebulaNotificationListener.badgeState.value)
        if (held.count <= 0) return icon
        return BadgeLook(viewModel.state.value.prefs, context.resources.displayMetrics.density)
            .wrap(icon, held.count).also { it.pop = held.pop }
    }

    // A drawer folder's icon with its members' summed count, when folder
    // badges are on.
    fun withFolderBadge(
        icon: Drawable,
        members: List<LaunchableApp>
    ): Drawable = withSum(icon, folderTargets(members))

    // Nebula: that count alone, for a screen reader to say.
    fun folderBadgeCount(members: List<LaunchableApp>): Int =
        NebulaNotificationListener.badgeState.value.sum(folderTargets(members))

    private fun folderTargets(members: List<LaunchableApp>): List<BadgeTarget> {
        val prefs = viewModel.state.value.prefs
        if (!prefs.badge.badges || !prefs.folders.folderBadges) return emptyList()
        return members.mapNotNull { app ->
            if (badgeAllowed(prefs, app.packageName, app.className, app.userSerial)) {
                badgeTarget(app.packageName, app.userSerial, null, app.className)
            } else {
                null
            }
        }
    }

    // An app's icon for a bind on the main thread: from the cache, or null
    // with its render queued on the icon thread. Folder previews, drawer
    // folders and the drawer's top row rendered their misses right on the
    // main thread - after a restart, or once the cache had dropped them.
    // large: its Large icon's copy.
    fun cachedOrLater(
        app: LaunchableApp,
        edit: AppOverride? = null,
        late: LateIcons,
        large: Boolean = false
    ): Drawable? =
        viewModel.appCatalog().cachedIcon(app, edit, large) ?: run {
            late.add(app, edit, large)
            null
        }

    // The icons a bind found missing; start() renders them on the icon
    // thread and runs onReady (main thread) once they are in the cache, for
    // the caller to draw again.
    class LateIcons {
        private class Wanted(val app: LaunchableApp, val edit: AppOverride?, val large: Boolean)

        private val wanted = mutableListOf<Wanted>()

        fun add(app: LaunchableApp, edit: AppOverride?, large: Boolean = false) {
            wanted += Wanted(app, edit, large)
        }

        // True when there was anything to render.
        fun start(catalog: com.jwlei.nebula.data.AppCatalog, onReady: () -> Unit): Boolean {
            IconThread.renderAll(wanted.map { { catalog.iconFor(it.app, it.edit, it.large) } }, onReady)
            return wanted.isNotEmpty()
        }
    }

    // A custom icon is fitted to the icon shape like any other, unless its
    // Edit has Reshape off: then it is drawn as it is. With `onLate`, member
    // icons not yet rendered leave their place empty and render off the main
    // thread; onLate runs once they are in, for the caller to draw it again.
    // pendingAsNull: null instead of a preview with gaps while members are
    // still to come, for a caller with an older picture to show meanwhile.
    fun folderPreviewDrawable(
        folder: LauncherItem,
        onLate: (() -> Unit)? = null,
        pendingAsNull: Boolean = false
    ): Drawable? {
        // A Large folder's own icon at the Large icons' resolution. Only one
        // that has an icon of its own: this waits for the render lock, on
        // the main thread, and a folder drawn from its members needs none.
        val picked = !folder.iconBase64.isNullOrEmpty() || folder.customIconName != null
        ownFolderIcon(folder, large = picked && folder.isLargeIcon)?.let { return it }
        val late = onLate?.let { LateIcons() }
        val prefs = viewModel.state.value.prefs
        val covered = folder.swipeToOpen && FolderLooks.swipeIcon(prefs, folder.folderLook) == SwipeIcon.FIRST_APP
        val first = if (covered) viewModel.folderFirstMember(folder.id) else null
        val icon = if (first != null) {
            firstItemCover(first, onLate, late, folder.isLargeIcon)
        } else {
            val drawnAs = FolderLooks.iconPrefs(prefs, folder.folderLook)
            val largeFirst = folder.isLargeIcon &&
                FolderPreviewPick.firstIsBig(drawnAs.folders.folderPreviewStyle, drawnAs.folders.folderPrioritizeFirst)
            val members = previewMembers(viewModel.folderMembers(folder.id), folder.folderLook)
            composedFolderIcon(
                members.mapIndexedNotNull { index, member ->
                    if (member.itemType == ItemType.FOLDER) {
                        innerFolderIcon(member, onLate, late, folder.isLargeIcon)
                    } else {
                        pausedMember(member, previewMemberIcon(member, onLate, late, largeFirst && index == 0))
                    }
                },
                folder.folderLook,
                folder.isLargeIcon
            )
        }
        val pending = onLate != null && late?.start(viewModel.appCatalog(), onLate) == true
        return if (pending && pendingAsNull) null else icon
    }

    // Nebula: the picture or pack icon picked for a home or dock folder, null
    // for none. A picture is kept with the shortcuts' icons: each bind of its
    // page decoded and drew it again on the main thread. Handed out as a
    // copy, since a caller may size it.
    private fun ownFolderIcon(folder: LauncherItem, large: Boolean): Drawable? {
        val draw = {
            customFolderIcon(
                folder.iconBase64, folder.customIconPack, folder.customIconName, folder.iconRaw, isFolder = true
            )
        }
        val render = { if (large) viewModel.appCatalog().atLargeResolution(draw) else draw() }
        if (folder.iconBase64.isNullOrEmpty()) return render()
        val key = "${folder.id}|${viewModel.state.value.iconGeneration}|$large|" +
            FolderIconDrawable.customIconKey(folder)
        val icon = shortcutLooks.get(key)?.icon ?: render()?.also { shortcutLooks.put(key, ShortcutLook(it)) }
        return icon?.let { it.constantState?.newDrawable(context.resources)?.mutate() ?: it }
    }

    // A folder inside the previewed one (#369) takes its place as its own
    // icon, drawn from its apps alone: its own folders leave empty places,
    // so a preview never goes more than a level deeper. large: in a Large
    // folder's.
    private fun innerFolderIcon(
        folder: LauncherItem,
        onLate: (() -> Unit)?,
        late: LateIcons?,
        large: Boolean
    ): Drawable =
        ownFolderIcon(folder, large = false) ?: composedFolderIcon(
            previewMembers(viewModel.folderMembers(folder.id), folder.folderLook).mapNotNull { member ->
                if (member.itemType == ItemType.FOLDER) {
                    emptySlot()
                } else {
                    pausedMember(member, previewMemberIcon(member, onLate, late))
                }
            },
            folder.folderLook,
            large
        )

    // A swipe-to-open folder's tap opens its first item, so with no icon of
    // its own it looks like that item: its icon as it would show on home
    // (pack, mask and its own Edit), with no folder plate (#474), unless it
    // is set to show its preview (FolderLooks.swipeIcon). A copy,
    // since a caller may size it and the cache's instance is shared.
    private fun firstItemCover(
        first: LauncherItem,
        onLate: (() -> Unit)?,
        late: LateIcons?,
        large: Boolean
    ): Drawable? {
        val icon = if (first.itemType == ItemType.FOLDER) {
            innerFolderIcon(first, onLate, late, large)
        } else {
            pausedMember(first, previewMemberIcon(first, onLate, late, large))
        }
        return icon?.let { it.constantState?.newDrawable(context.resources)?.mutate() ?: it }
    }

    private fun pausedMember(member: LauncherItem, icon: Drawable?): Drawable? =
        PausedIcon.of(icon, viewModel.state.value, member.userSerial, member.packageName)

    // One member's place in a folder preview: rendered now without `late`,
    // else from the cache or an empty place while it renders. large: an
    // app's Large copy.
    private fun previewMemberIcon(
        member: LauncherItem,
        onLate: (() -> Unit)?,
        late: LateIcons?,
        large: Boolean = false
    ): Drawable? {
        val shortcut = member.itemType == ItemType.SHORTCUT
        val look = when {
            !shortcut -> null
            onLate == null -> ShortcutLook(intentItemIcon(member))
            else -> shortcutLook(member, onLate)
        }
        return when {
            shortcut && look == null -> emptySlot()
            look?.icon != null -> look.icon
            else -> appMemberIcon(member, late, large)
        }
    }

    // A member's app icon (a shortcut's app, for one with no icon of its own).
    private fun appMemberIcon(member: LauncherItem, late: LateIcons?, large: Boolean): Drawable? {
        val app = member.packageName?.let { pkg ->
            member.className?.let { LaunchableApp(pkg, it, member.label, member.userSerial) }
        } ?: return null
        return if (late == null) {
            viewModel.appCatalog().iconFor(app, member.appEdit, large)
        } else {
            cachedOrLater(app, member.appEdit, late, large) ?: emptySlot()
        }
    }

    // A folder inside it (#229) takes its place in the preview as its own
    // icon, drawn from its apps alone (nested false): a preview never goes
    // deeper. `onLate` as for folderPreviewDrawable. look: its own, for a
    // caller with one not stored yet, or a folder that isn't the drawer's.
    fun drawerFolderIcon(
        group: DrawerGroup,
        members: List<LaunchableApp>,
        nested: Boolean = true,
        onLate: (() -> Unit)? = null,
        look: FolderLook = viewModel.groupFolderLook(group.id)
    ): Drawable {
        // A drawer folder's icon is built once for what it draws from: a tab
        // switch built every folder's icon again, its plate painted afresh.
        // Its plate and outline colors come from the resolved style, which
        // the dark or light theme and the wallpaper's palette move too.
        val state = viewModel.state.value
        val folderLook = Styles.resolve(context, state.prefs).of(SurfaceId.FOLDER)
        // And from the installed apps: a folder inside it that lost an app
        // to an uninstall is drawn without it, which nothing else here says.
        val key = "${group.hashCode()}|${look.hashCode()}|${members.hashCode()}|$nested|${state.iconGeneration}|" +
            "${System.identityHashCode(state.apps)}|" +
            "${state.prefs.hashCode()}|${state.pausedApps.hashCode()}|" +
            "${viewModel.drawerGroups().hashCode()}|${folderLook.surface}|${folderLook.accent}"
        drawerFolderIcons.get(key)?.let { return it }
        val late = onLate?.let { LateIcons() }
        val icon = drawerFolderIcon(group, members, nested, late, look)
        val pending = onLate != null && late?.start(viewModel.appCatalog(), onLate) == true
        // One with members still to come is built again when they are.
        if (!pending) drawerFolderIcons.put(key, icon)
        return icon
    }

    private val drawerFolderIcons = android.util.LruCache<String, Drawable>(DRAWER_FOLDER_ICONS)

    // A new day: a preview holding a date icon was kept with yesterday's.
    fun forgetDrawerFolderIcons() = drawerFolderIcons.evictAll()

    // Nebula: an app's icon changed: whatever is kept drawn from one is drawn
    // again as it is next shown. Its key can't see one app's icon change.
    fun forgetKept() {
        forgetDrawerFolderIcons()
        shortcutLooks.evictAll()
    }

    private fun drawerFolderIcon(
        group: DrawerGroup,
        members: List<LaunchableApp>,
        nested: Boolean,
        late: LateIcons?,
        look: FolderLook = viewModel.groupFolderLook(group.id)
    ): Drawable =
        customFolderIcon(group.iconBase64, group.iconPack, group.iconName, group.iconRaw, isFolder = true)
            ?: composedFolderIcon(
                previewMembers(viewModel.drawerFolderContents(group, members, nested), look).mapNotNull { pick ->
                    when (pick) {
                        is GroupPick.App -> PausedIcon.of(
                            if (late == null) {
                                viewModel.appCatalog().iconFor(pick.app)
                            } else {
                                cachedOrLater(pick.app, late = late) ?: emptySlot()
                            },
                            viewModel.state.value, pick.app.userSerial, pick.app.packageName
                        )
                        is GroupPick.Folder ->
                            drawerFolderIcon(pick.group, viewModel.drawerFolderApps(pick.group), false, late)
                    }
                },
                look
            )

    // A member's place in a preview while its icon renders.
    private fun emptySlot(): Drawable = android.graphics.Color.TRANSPARENT.toDrawable()

    // The members a folder's preview draws: the window's own order, picked
    // as the window lays them out (FolderPreviewPick), with the columns, way
    // of opening and icon size the folder's own settings (own) give its
    // window: the Folders page's alone picked other apps than it shows.
    private fun <T> previewMembers(members: List<T>, own: FolderLook?): List<T> {
        val prefs = FolderLooks.prefs(viewModel.state.value.prefs, own)
        return iconMembers(context, prefs, FolderLooks.opening(prefs, own), members)
    }

    // Nebula: of the items a folder's window shows, those its icon draws, in
    // the icon's order (FolderMotion). own: the folder's look.
    fun inFolderIcon(own: FolderLook?): (List<LauncherItem>) -> List<LauncherItem> = { previewMembers(it, own) }

    // None for a home folder whose icon is its first app's.
    fun inFolderIcon(folder: LauncherItem): (List<LauncherItem>) -> List<LauncherItem> {
        val shows = FolderLooks.swipeIcon(viewModel.state.value.prefs, folder.folderLook)
        val covered = folder.swipeToOpen && shows == SwipeIcon.FIRST_APP
        return if (covered) { _ -> emptyList() } else inFolderIcon(folder.folderLook)
    }

    fun customFolderIcon(
        photo: String?,
        pack: String?,
        name: String?,
        raw: Boolean,
        isFolder: Boolean = false
    ): Drawable? {
        val catalog = viewModel.appCatalog()
        val picture = photo?.takeIf { it.isNotEmpty() }
            ?.let(catalog::storedPicture) // Nebula: as large as it is drawn
        // Reshape off draws it as it is, with the icons' shadow all the same.
        return when {
            picture != null -> (
                when {
                    raw -> catalog.renderRawIcon(picture.toDrawable(context.resources))
                    isFolder -> catalog.renderFolderPicture(picture)
                    else -> catalog.renderPickedPicture(picture)
                }
                )
                ?: picture.toDrawable(context.resources)
            pack == null || name == null -> null
            raw -> catalog.packDrawable(pack, name)?.let(catalog::renderRawIcon)
            isFolder -> catalog.renderFolderPack(pack, name)
            else -> catalog.renderPackDrawable(pack, name)
        }
    }

    // Nebula: the All tab's icon as its tab shows it, a picked one drawn as a
    // group tab's is, else its glyph (tinted by the view showing it).
    fun allTabIcon(tab: AllTab): Drawable =
        customFolderIcon(tab.iconBase64, tab.iconPack, tab.iconName, tab.iconRaw)?.let { TabIcons.Untinted(it) }
            ?: TabIcons.glyph(context, TabIcons.ALL)

    // The one FolderIconDrawable factory: workspace/dock previews and drawer
    // folder entries all run through it so the folder-icon appearance prefs
    // (shape, outline, clip, window color) apply everywhere. Its plate is
    // painted at the resolution the icons are, a Large folder's at the Large
    // icons' (upstream #764).
    // own: the folder's own look, its icon's arrangement and size among it.
    fun composedFolderIcon(
        icons: List<Drawable>,
        own: FolderLook?,
        large: Boolean = false
    ): Drawable = FolderIconDrawable.composed(
        context, viewModel.state.value.prefs,
        // The preview draws members at mini-cell bounds. The cache hands
        // out shared instances, and a Drawable has exactly one bounds -
        // mutating the shared one shrinks the same icon in the drawer.
        icons.take(previewLimit(own)).map { icon ->
            icon.constantState?.newDrawable(context.resources)?.mutate() ?: icon
        },
        context.dp(ICON_DP),
        own
    ).apply { plateScale = plateResolution(large) }

    // Nebula: the most members a folder's icon draws, own its own look.
    fun previewLimit(own: FolderLook?): Int {
        val apps = FolderLooks.iconPrefs(viewModel.state.value.prefs, own)
        return FolderPreviewPick.limit(apps.folders.folderPreviewStyle, apps.folders.folderPrioritizeFirst)
    }

    private fun plateResolution(large: Boolean): Float {
        val prefs = viewModel.state.value.prefs
        val normal = viewModel.iconResolution(prefs)
        return if (large) viewModel.largeIconResolution(prefs, normal) else normal
    }

    // A shortcut's icon (intentItemIcon) for a bind on the main thread: from
    // a cache, or null while it renders on the icon thread, when `onLate`
    // runs. Decoding and drawing its stored picture on every page bind used
    // the main thread. `icon` null: the shortcut has none of its own, and
    // the app's stands in.
    class ShortcutLook(val icon: Drawable?)

    private val shortcutLooks = android.util.LruCache<String, ShortcutLook>(SHORTCUT_LOOKS)

    fun shortcutLook(item: LauncherItem, onLate: () -> Unit): ShortcutLook? {
        val key = listOf(
            item.id, viewModel.state.value.iconGeneration, item.iconBase64?.hashCode(), item.shortcutEdit,
            item.customIconPack, item.customIconName, item.iconRaw, item.intentUri
        ).joinToString("|")
        shortcutLooks.get(key)?.let { return it }
        IconThread.renderAll(
            listOf {
                val look = ShortcutLook(intentItemIcon(item))
                shortcutLooks.put(key, look)
                // Non-null, so onLate runs for a shortcut with no icon too.
                look.icon ?: emptySlot()
            },
            onLate
        )
        return null
    }

    // Icon for a SHORTCUT item carrying an intentUri: a launcher-action tile by
    // action, or the snapshot icon activities/legacy shortcuts stored. Null for
    // a plain app shortcut, which falls back to the app's own icon. An icon
    // picked in the shortcut's Edit, or its picture in the shape and style
    // picked there, outranks both, drawn as an app's is.
    fun intentItemIcon(item: LauncherItem): Drawable? {
        val catalog = viewModel.appCatalog()
        if (item.shortcutEdit != null) {
            val own = item.iconBase64?.takeIf { it.isNotEmpty() }?.let { GalleryIconCodec.decode(it) }
            catalog.renderShortcutIcon(item, own)?.let { return it }
        }
        item.intentUri?.let { uri ->
            ActionShortcut.decode(uri)?.let { binding ->
                customFolderIcon(item.iconBase64, item.customIconPack, item.customIconName, item.iconRaw)
                    ?.let { return it }
                AppCompatResources.getDrawable(context, ActionIcons.of(binding.action))?.let {
                    return catalog.renderActionTile(it)
                }
            }
        }
        val stored = item.iconBase64?.takeIf { it.isNotEmpty() }
            ?.let { GalleryIconCodec.decode(it) } ?: return null
        return if (item.shortcutId != null) {
            catalog.renderShortcutItem(item, stored)
        } else {
            catalog.renderThemedDrawable(stored.toDrawable(context.resources))
        }
    }

    companion object {
        // Nebula: the members a folder's icon draws, for a folder drawn with
        // prefs (its own look laid over them, FolderLooks.prefs) opening as
        // look: as its window lays them out (FolderPreviewPick). Shared with
        // the Folders page's preview.
        fun <T> iconMembers(
            context: Context,
            prefs: LauncherPrefs,
            look: FolderLook,
            members: List<T>
        ): List<T> {
            val columns = FolderPopup.columnsFor(
                context, members.size, look.columns ?: prefs.folders.folderColumns,
                look.mode(prefs.folders.folderMode) == FolderMode.IMMERSIVE,
                if (prefs.folders.folderMatchDesktop) prefs.icons.iconScale else prefs.folders.folderIconScale
            )
            return FolderPreviewPick.shown(
                members, columns, prefs.folders.folderPreviewStyle, prefs.folders.folderPrioritizeFirst,
                FolderPreviewPick.limit(prefs.folders.folderPreviewStyle, prefs.folders.folderPrioritizeFirst)
            )
        }

        // Nebula: what a drawer folder's icon draws, as its window shows them
        // first (iconMembers). Shared with the drawer dock, which waits for
        // these apps and no others before it builds its row again.
        fun drawerPreviewPicks(
            context: Context,
            viewModel: LauncherViewModel,
            group: DrawerGroup,
            members: List<LaunchableApp>,
            nested: Boolean
        ): List<GroupPick> {
            val own = viewModel.groupFolderLook(group.id)
            val prefs = FolderLooks.prefs(viewModel.state.value.prefs, own)
            return iconMembers(
                context, prefs, FolderLooks.opening(prefs, own), viewModel.drawerFolderContents(group, members, nested)
            )
        }

        // The apps among them, with those a folder inside draws on its own
        // small icon; one with a picked icon draws none.
        fun drawerPreviewApps(
            context: Context,
            viewModel: LauncherViewModel,
            group: DrawerGroup,
            members: List<LaunchableApp>,
            nested: Boolean = true
        ): List<LaunchableApp> = drawerPreviewPicks(context, viewModel, group, members, nested).flatMap { pick ->
            when (pick) {
                is GroupPick.App -> listOf(pick.app)
                is GroupPick.Folder -> pick.group.takeUnless { it.hasCustomIcon }?.let {
                    drawerPreviewApps(context, viewModel, it, viewModel.drawerFolderApps(it), nested = false)
                }.orEmpty()
            }
        }

        // A folder preview's box, the base icon size.
        private const val ICON_DP = 48

        // Drawer folder icons kept, across tabs.
        private const val DRAWER_FOLDER_ICONS = 32

        // Shortcut icons and folders' own pictures kept: a few home screens' worth.
        private const val SHORTCUT_LOOKS = 128
    }
}
