package com.jwlei.nebula.data

// "App icons" in the icon picker: any installed app's own icon, picked for
// an app, a folder or a launcher action. A pick
// is kept the way a pack icon is, in the pack and drawable-name fields, under
// a pack name no installed package can have, so backups, drawer groups and
// Reset custom icons carry it as they carry a pack icon. The name is the
// source app's "userSerial/pkg/cls". An app that has gone falls back to the
// default icon, as a vanished pack's icon does.
object AppIconSource {

    // A package name holds no ':'.
    const val PACK = "nebula:app"

    // Nebula: its name before Nebula's code was renamed (RenamedClasses).
    private const val OLD_PACK = "supernova:app"

    fun isAppIcon(pack: String?): Boolean = pack == PACK || pack == OLD_PACK

    fun nameFor(app: LaunchableApp): String = "${app.userSerial}/${app.packageName}/${app.className}"

    // The source app of a picked name (label left empty); null for a
    // malformed one.
    fun appOf(name: String): LaunchableApp? {
        val parts = name.split('/', limit = 3)
        val serial = parts.getOrNull(0)?.toLongOrNull()
        val pkg = parts.getOrNull(1).orEmpty()
        val cls = parts.getOrNull(2).orEmpty()
        return if (serial == null || pkg.isEmpty() || cls.isEmpty()) {
            null
        } else {
            LaunchableApp(pkg, cls, label = "", userSerial = serial)
        }
    }

    // Nebula: the app whose icon an edit picked; null for a pack's or none.
    fun sourceOf(edit: AppOverride?): LaunchableApp? =
        edit?.iconDrawableName?.takeIf { isAppIcon(edit.iconPackPackage) }?.let(::appOf)

    // Nebula: what a picked icon was drawn from, for its copy on disk: the
    // source app as `app` stamps it, or the pack as `pack` does; "" with no
    // pick. PACK is no package: stamped as one, it never changed.
    fun stamp(edit: AppOverride?, app: (LaunchableApp) -> String?, pack: (String) -> Long): String {
        val picked = edit?.iconPackPackage ?: return ""
        return "|" + if (isAppIcon(picked)) sourceOf(edit)?.let(app) else pack(picked)
    }

    // Nebula: whether a pick is from an icon pack that is not the applied one.
    // Such a pack is read in the launcher's dark or light as well, and nothing
    // tells whether it has icons for both.
    fun isBeside(pack: String?, applied: String?): Boolean =
        pack != null && !isAppIcon(pack) && !BlankIcon.isBlank(pack) && pack != applied

    // Nebula: the apps wearing an icon of such a pack.
    fun pickedBeside(edits: Map<String, AppOverride>, applied: String?): Set<String> =
        edits.filterValues { isBeside(it.iconPackPackage, applied) }.keys

    // Nebula: the apps wearing an icon of this package, another app's own or
    // one of a pack's, whichever pack is applied: its update is theirs too.
    fun wearers(edits: Map<String, AppOverride>, packageName: String): Set<String> =
        edits.filterValues { isOf(packageName, it.iconPackPackage, it.iconDrawableName) }.keys

    // Nebula: whether an icon picked as pack and name is one of this package's.
    private fun isOf(packageName: String, pack: String?, name: String?): Boolean =
        packageName == if (isAppIcon(pack)) name?.let(::appOf)?.packageName else pack

    // Nebula: whether anything but an app of the drawer wears one: a placed
    // copy, a shortcut or a folder with an icon of its own, or a drawer tab.
    fun isWornIn(items: List<LauncherItem>, groups: List<DrawerGroup>, all: AllTab, packageName: String): Boolean =
        items.any {
            isOf(packageName, it.customIconPack, it.customIconName) ||
                isOf(packageName, it.ownEdit?.iconPackPackage, it.ownEdit?.iconDrawableName)
        } || groups.any { isOf(packageName, it.iconPack, it.iconName) } || isOf(packageName, all.iconPack, all.iconName)
}
