package com.supernova.launcher.ui

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.GalleryIconCodec
import com.supernova.launcher.data.IconGesture
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.gestureLabel
import com.supernova.launcher.data.gestureTarget
import com.supernova.launcher.databinding.SheetAppEditBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// A placed folder's Edit sheet (a launcher action's too): name, Hide label
// (folders only), icon (and Reshape, for a custom one), its Style (a Folders
// page of its own, F1), then past a line Swipe to open folder and the swipe
// and double tap actions. It is the app Edit sheet's layout with
// the app-only rows (style, shape) hidden, and its preview: the icon as it
// will look on the wallpaper, redrawn with every change (FolderEditPreview).
// Name, label, icon and Reshape commit with Save, like the app sheet's
// fields; the swipe switch and actions commit at once, as the app sheet's
// swipe rows do.
object FolderEditSheet {

    // Nebula (F1): the Style row: the Folder settings' or its own, and a tap
    // to this folder's Folders page. What the sheet holds is saved first, as
    // Save would, and the sheet closes: the page is where it goes next.
    private fun styleRow(
        binding: SheetAppEditBinding,
        target: com.supernova.launcher.ui.settings.FolderTarget,
        look: () -> com.supernova.launcher.data.FolderLook,
        saveAndClose: () -> Unit
    ) {
        val context = binding.root.context
        binding.folderStyleRow.visibility = View.VISIBLE
        binding.folderStyleValue.setText(
            if (look().isDefault) R.string.folder_look_follow else R.string.folder_style_custom
        )
        binding.folderStyleRow.setOnClickListener {
            saveAndClose()
            context.startActivity(
                android.content.Intent(context, com.supernova.launcher.SettingsActivity::class.java)
                    .putExtra(com.supernova.launcher.SettingsActivity.EXTRA_FOLDER, target.key())
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    // Its swipe rows, an app's icon beside its name, read live.
    private fun gestureRows(
        binding: SheetAppEditBinding,
        viewModel: LauncherViewModel,
        live: () -> LauncherItem?,
        onEditSwipe: (IconGesture, onPicked: (String?, String?) -> Unit) -> Unit
    ) = GestureRows(binding, { live()?.gestureLabel(it) }, onEditSwipe, { live()?.gestureTarget(it) }) {
        TargetIcon.of(viewModel, it)
    }

    fun show(
        context: Context,
        scope: CoroutineScope,
        viewModel: LauncherViewModel,
        folder: LauncherItem,
        // Host-provided photo picker (the ActivityResult launcher is
        // registered on the activity).
        pickPhoto: PhotoPicker,
        // Opens the host's swipe action picker, calling back with the chosen
        // label (null = cleared) so the row can refresh without racing the
        // async model write.
        onEditSwipe: (com.supernova.launcher.data.IconGesture, onPicked: (String?, String?) -> Unit) -> Unit
    ) {
        val colors = SettingsContext.of(context, viewModel.state.value.prefs)
        val binding = SheetAppEditBinding.inflate(LayoutInflater.from(colors))
        val dialog = Sheets.open(colors)
        dialog.setContentView(binding.root)

        val originalName = folder.label
        val originalPack = folder.customIconPack
        val originalIcon = folder.customIconName
        val originalPhoto = folder.iconBase64
        val originalRaw = folder.iconRaw
        val icon = IconChoice(originalPack, originalIcon, originalPhoto, originalRaw)

        binding.editLabel.setText(originalName)
        // The preview names it, as an app's does: no title.
        AppEditSheet.dressForPreview(context, viewModel, dialog, binding)
        hideAppRows(binding)
        val isFolder = folder.itemType == ItemType.FOLDER
        if (isFolder) bindHideLabel(binding, folder.hideLabel)

        // Read live, so a re-open shows what a just-committed pick left.
        fun live(): LauncherItem? = viewModel.state.value.model.items.firstOrNull { it.id == folder.id }
        var swipeToOpen = live()?.swipeToOpen ?: folder.swipeToOpen
        val preview = preview(scope, viewModel, binding, folder, icon) { swipeToOpen }
        bindIconRows(scope, viewModel, binding, icon, pickPhoto, folderApps(viewModel, folder), preview::render)
        binding.editLabel.doAfterTextChanged { preview.render() }
        binding.hideLabelSwitch.setOnCheckedChangeListener { _, _ -> preview.render() }
        val gestures = gestureRows(binding, viewModel, ::live, onEditSwipe)
        // While the switch is on the swipe up is the folder's own; the
        // action it held is kept and comes back when the switch goes off.
        gestures.override = { gesture ->
            context.getString(R.string.open_folder).takeIf { swipeToOpen && gesture == IconGesture.UP }
        }
        // A locked desktop keeps the name and icon editable but hides the
        // swipe rows, as an app's Edit does.
        val locked = viewModel.state.value.prefs.desktopLocked
        binding.swipeToOpenRow.visibility = if (isFolder && !locked) View.VISIBLE else View.GONE
        binding.swipeToOpenSwitch.isChecked = swipeToOpen
        gestures.show(!locked)
        binding.swipeToOpenRow.setOnClickListener { binding.swipeToOpenSwitch.toggle() }
        binding.swipeToOpenSwitch.setOnCheckedChangeListener { _, checked ->
            swipeToOpen = checked
            viewModel.setFolderSwipeToOpen(folder.id, checked)
            gestures.render()
            // With no icon of its own it takes its first item's look.
            preview.render()
        }
        if (folder.container == com.supernova.launcher.data.ContainerType.DOCK) inDock(viewModel, binding)
        preview.render()

        fun save() {
            val typed = binding.editLabel.text?.toString().orEmpty().trim()
            if (typed != originalName) {
                // A folder's name may be cleared; a shortcut keeps the one it
                // has (renameShortcut).
                if (isFolder) viewModel.renameFolder(folder.id, typed) else viewModel.renameShortcut(folder.id, typed)
            }
            val hideLabel = binding.hideLabelSwitch.isChecked
            if (isFolder && hideLabel != folder.hideLabel) viewModel.setFolderHideLabel(folder.id, hideLabel)
            if (icon.pack != originalPack || icon.name != originalIcon || icon.photo != originalPhoto) {
                if (icon.photo != null) {
                    viewModel.setFolderIcon(folder.id, null, null, icon.photo)
                } else {
                    viewModel.setFolderIcon(folder.id, icon.pack, icon.name)
                }
            }
            if (icon.savedRaw != originalRaw) viewModel.setFolderIconRaw(folder.id, icon.savedRaw)
            dialog.dismiss()
        }
        binding.saveButton.setOnClickListener { save() }
        if (isFolder) {
            styleRow(
                binding, com.supernova.launcher.ui.settings.FolderTarget.Placed(folder.id),
                { com.supernova.launcher.data.FolderLook.of(live()?.folderLook) }, ::save
            )
        }

        dialog.show()
    }

    // A drawer folder's name and icon, opened from its Drawer groups page,
    // which has its Hide label. The same rows as a placed folder's. Its apps
    // have no home screen icon to swipe.
    fun showDrawerFolder(
        context: Context,
        scope: CoroutineScope,
        viewModel: LauncherViewModel,
        group: DrawerGroup,
        pickPhoto: PhotoPicker
    ) {
        val colors = SettingsContext.of(context, viewModel.state.value.prefs)
        val binding = SheetAppEditBinding.inflate(LayoutInflater.from(colors))
        val dialog = Sheets.open(colors)
        dialog.setContentView(binding.root)

        val icon = IconChoice(group.iconPack, group.iconName, group.iconBase64, group.iconRaw)
        val original = icon.copy()
        binding.editTitle.text = group.name
        binding.editLabel.setText(group.name)
        hideAppRows(binding)
        // Opened from Settings, with no wallpaper behind to preview it on:
        // the Icon row shows the icon.
        binding.previewCard.visibility = View.GONE
        binding.swipeToOpenRow.visibility = View.GONE
        binding.swipeUpRow.visibility = View.GONE
        binding.swipeDownRow.visibility = View.GONE
        val apps = viewModel.appsInGroup(group)
        val icons = ItemIcons(context, viewModel)
        val drawing = FolderEditPreview.IconDrawing(scope, listOf(binding.iconValueImage)) {
            icons.drawerFolderIcon(
                group.copy(
                    iconPack = icon.pack, iconName = icon.name, iconBase64 = icon.photo, iconRaw = icon.savedRaw
                ),
                apps
            )
        }
        bindIconRows(scope, viewModel, binding, icon, pickPhoto, apps, drawing::redraw)

        binding.cancelButton.setOnClickListener { dialog.dismiss() }
        fun save() {
            val typed = binding.editLabel.text?.toString().orEmpty().trim()
            if (typed.isNotEmpty()) viewModel.renameGroup(group, typed)
            if (icon.copy(raw = icon.savedRaw) != original) {
                viewModel.setGroupIcon(
                    group.id,
                    group.copy(
                        iconPack = icon.pack, iconName = icon.name, iconBase64 = icon.photo, iconRaw = icon.savedRaw
                    )
                )
            }
            dialog.dismiss()
        }
        binding.saveButton.setOnClickListener { save() }
        styleRow(
            binding, com.supernova.launcher.ui.settings.FolderTarget.Group(group.id),
            { viewModel.groupFolderLook(group.id) }, ::save
        )

        dialog.show()
    }

    // Nebula: one in the dock previews as it sits there: on the dock's
    // panel, in the dock's colour and corners, and with a label only when
    // the dock shows them.
    private fun inDock(viewModel: LauncherViewModel, binding: SheetAppEditBinding) {
        val context = binding.root.context
        val prefs = viewModel.state.value.prefs
        val dock = com.supernova.launcher.ui.theme.Styles.resolve(context, prefs)
            .of(com.supernova.launcher.ui.theme.SurfaceId.DOCK)
        val slot = binding.previewIcon.parent as? View ?: return
        val density = context.resources.displayMetrics.density
        val radius = dock.cornerRadiiDp?.let { dp -> FloatArray(dp.size) { dp[it] * density } }
        slot.background = com.supernova.launcher.ui.theme.SurfaceShapes.background(
            dock.surface, radius, context.dp(DOCK_RADIUS_DP).toFloat(), com.supernova.launcher.ui.theme.SurfaceId.DOCK
        )
        com.supernova.launcher.ui.theme.SurfaceBorder.apply(slot, dock.outline, density)
        val pad = context.dp(DOCK_PAD_DP)
        slot.setPadding(pad, pad, pad, pad)
        binding.previewLabel.setTextColor(dock.text)
        if (!prefs.dockLabels) binding.previewLabel.visibility = View.GONE
    }

    private const val DOCK_RADIUS_DP = 20
    private const val DOCK_PAD_DP = 10

    // A placed folder's or launcher action's preview: drawn as on home, with
    // the sheet's icon and, for a folder with none of its own, its Swipe to
    // open folder (which shows its first item), read from the switch since
    // its write to the folder lands later.
    @Suppress("LongParameterList")
    private fun preview(
        scope: CoroutineScope,
        viewModel: LauncherViewModel,
        binding: SheetAppEditBinding,
        item: LauncherItem,
        icon: IconChoice,
        swipeToOpen: () -> Boolean
    ): FolderEditPreview {
        val context = binding.root.context
        val isFolder = item.itemType == ItemType.FOLDER
        val icons = ItemIcons(context, viewModel)
        fun state(name: String, hidden: Boolean) =
            FolderEditPreview.State(name, isFolder && hidden, icon.copy(raw = icon.savedRaw))
        return FolderEditPreview(
            binding, scope,
            opened = state(item.label, item.hideLabel),
            now = { state(binding.editLabel.text?.toString().orEmpty().trim(), binding.hideLabelSwitch.isChecked) },
            shownName = { if (isFolder) context.shownFolderName(it) else it.ifEmpty { item.label } }
        ) {
            val drawn = item.copy(
                customIconPack = icon.pack, customIconName = icon.name, iconBase64 = icon.photo,
                iconRaw = icon.savedRaw, swipeToOpen = swipeToOpen()
            )
            if (isFolder) icons.folderPreviewDrawable(drawn) else icons.intentItemIcon(drawn)
        }
    }

    // What the icon rows hold until Save.
    internal data class IconChoice(var pack: String?, var name: String?, var photo: String?, var raw: Boolean) {
        val isCustom: Boolean get() = photo != null || name != null

        // Back on the default icon, a later custom one starts reshaped.
        val savedRaw: Boolean get() = raw && isCustom
    }

    // A placed folder's; the whole row toggles it, as in the app sheet.
    private fun bindHideLabel(binding: SheetAppEditBinding, hidden: Boolean) {
        binding.hideLabelRow.visibility = View.VISIBLE
        binding.hideLabelSwitch.isChecked = hidden
        binding.hideLabelRow.setOnClickListener { binding.hideLabelSwitch.toggle() }
    }

    // A folder's sheet keeps its name, icon and swipe rows, and a placed one
    // gets Hide label back (bindHideLabel); the style and shape are an app's.
    private fun hideAppRows(binding: SheetAppEditBinding) {
        binding.hideLabelRow.visibility = View.GONE
        binding.shapeRow.visibility = View.GONE
        binding.variantRow.visibility = View.GONE
        binding.resetButton.visibility = View.GONE
    }

    // The sheet's parts plus the folder's apps; the apps lead the picker.
    @Suppress("LongParameterList")
    private fun bindIconRows(
        scope: CoroutineScope,
        viewModel: LauncherViewModel,
        binding: SheetAppEditBinding,
        icon: IconChoice,
        pickPhoto: PhotoPicker,
        // The folder's apps, whose icons lead the picker's grids (#255).
        apps: List<LaunchableApp>,
        // A pick or Reshape changed what the icon looks like.
        onChanged: () -> Unit
    ) {
        val context = binding.root.context
        fun renderIcon() {
            binding.iconValue.text = icon.photo?.let { context.getString(R.string.icon_photo) }
                ?: icon.name?.let { IconPickerSheet.pickLabel(viewModel, icon.pack, it) }
                ?: context.getString(R.string.option_default)
            // The default icon is the folder's own preview: nothing to fit.
            binding.reshapeRow.visibility = if (icon.isCustom) View.VISIBLE else View.GONE
            onChanged()
        }
        renderIcon()
        binding.reshapeSwitch.isChecked = !icon.raw
        binding.reshapeRow.setOnClickListener { binding.reshapeSwitch.toggle() }
        binding.reshapeSwitch.setOnCheckedChangeListener { _, checked ->
            icon.raw = !checked
            onChanged()
        }

        // One row for the icon: Default, an app's icon, a photo or an icon pack.
        val onPhoto = { fromFiles: Boolean ->
            pickPhoto(fromFiles) { uri ->
                if (uri == null) return@pickPhoto
                scope.launch {
                    val encoded = withContext(Dispatchers.IO) {
                        GalleryIconCodec.encode(context.applicationContext, uri)
                    }
                    if (encoded == null) {
                        Toast.makeText(context, R.string.photo_load_failed, Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                    icon.photo = encoded
                    icon.pack = null
                    icon.name = null
                    renderIcon()
                }
            }
        }
        // Nebula: the pick sheet opens once its sources are read, and a second
        // tap in that time opened a second one (as AppEditSheet's row did).
        var opening: Job? = null
        binding.iconRow.setOnClickListener {
            if (opening?.isActive == true) return@setOnClickListener
            opening = IconPickerSheet.show(
                context, scope, viewModel, onPickPhoto = onPhoto, folderApps = apps
            ) { pack, name ->
                icon.pack = pack
                icon.name = name
                // A pack icon (or a reset to default) replaces any photo.
                icon.photo = null
                renderIcon()
            }
        }
    }

    // A home or dock folder's apps in its own order; shortcuts and a
    // launcher action have no app icon to offer.
    private fun folderApps(viewModel: LauncherViewModel, folder: LauncherItem): List<LaunchableApp> {
        if (folder.itemType != ItemType.FOLDER) return emptyList()
        val apps = viewModel.state.value.apps
        return viewModel.folderMembers(folder.id)
            .filter { it.itemType == ItemType.APP }
            .mapNotNull { item ->
                apps.firstOrNull {
                    it.packageName == item.packageName && it.className == item.className &&
                        it.userSerial == item.userSerial
                }
            }
    }
}
