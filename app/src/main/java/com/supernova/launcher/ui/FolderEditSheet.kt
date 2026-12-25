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
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.databinding.SheetAppEditBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// A placed folder's Edit sheet (a launcher action's too): name, Hide label
// (folders only), icon (and Reshape, for a custom one), its Style (a Folders
// page of its own, F1), then past a line Swipe to open folder, what its icon
// shows while that is on, and the swipe and double tap actions. It is the app
// Edit sheet's layout with the app-only rows (style, shape) hidden, and its
// preview: the icon as it will look on the wallpaper, redrawn with every
// change (FolderEditPreview).
// Name, label, icon and Reshape commit with Save, like the app sheet's
// fields; the swipe switch and actions commit at once, where the app
// sheet's wait for Save.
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
        sayStyle(binding, look())
        binding.folderStyleRow.setOnClickListener {
            saveAndClose()
            context.startActivity(
                android.content.Intent(context, com.supernova.launcher.SettingsActivity::class.java)
                    .putExtra(com.supernova.launcher.SettingsActivity.EXTRA_FOLDER, target.key())
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    private fun sayStyle(binding: SheetAppEditBinding, look: com.supernova.launcher.data.FolderLook) =
        binding.folderStyleValue.setText(
            if (look.isDefault) R.string.folder_look_follow else R.string.folder_style_custom
        )

    // Nebula: a drawer folder's icon in the drawer's dock: its entry there
    // (DrawerDock), where it sits for the preview (EditPreviewLook), and its
    // own swipes and double tap (DrawerDock.gestures): what each is called
    // and runs, read live, and the host's picker for one.
    class Docked(
        val key: String,
        val place: EditPreviewLook.Place,
        val label: (IconGesture) -> String?,
        val target: (IconGesture) -> String?,
        val onEdit: (IconGesture, onPicked: (String?, String?) -> Unit) -> Unit
    )

    @Suppress("LongParameterList")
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
        onEditSwipe: (IconGesture, onPicked: (String?, String?) -> Unit) -> Unit
    ) = open(context, scope, viewModel, PlacedFolder(context, viewModel, folder, onEditSwipe), pickPhoto)

    // A drawer folder's, opened from the drawer's list or its Drawer groups
    // page, or from its icon in the drawer's dock (docked): then with the
    // placed folder's rows (GroupFolder).
    @Suppress("LongParameterList")
    fun showDrawerFolder(
        context: Context,
        scope: CoroutineScope,
        viewModel: LauncherViewModel,
        group: DrawerGroup,
        pickPhoto: PhotoPicker,
        docked: Docked? = null
    ) = open(context, scope, viewModel, GroupFolder(context, viewModel, group, docked), pickPhoto)

    // The one sheet, for a folder of either kind (EditableFolder): what the
    // folder has none of stays hidden.
    private fun open(
        context: Context,
        scope: CoroutineScope,
        viewModel: LauncherViewModel,
        folder: EditableFolder,
        pickPhoto: PhotoPicker
    ) {
        val colors = SettingsContext.of(context, viewModel.state.value.prefs)
        val binding = SheetAppEditBinding.inflate(LayoutInflater.from(colors))
        val dialog = Sheets.open(colors)
        dialog.setContentView(binding.root)
        // The sheet's frame in the page colour by value: its strip behind
        // the gesture bar is the frame's, not the page's.
        PickerLook.of(context, viewModel.state.value.prefs).sheet(dialog)
        Sheets.guardEdits(dialog)

        val icon = folder.icon
        binding.editTitle.text = folder.name
        binding.editLabel.setText(folder.name)
        hideAppRows(binding)
        binding.cancelButton.setOnClickListener { dialog.dismiss() }
        folder.hideLabel?.let { bindHideLabel(binding, it) }
        fun edit() = EditableFolder.Edit(
            folder.named(binding.editLabel.text?.toString().orEmpty().trim()),
            folder.hideLabel != null && binding.hideLabelSwitch.isChecked,
            icon
        )
        var swipeToOpen = folder.swipeToOpen
        var swipeIcon = folder.swipeIcon
        val draw = { folder.drawn(icon, swipeToOpen, swipeIcon) }
        val place = folder.place
        val render: () -> Unit = if (place == null) {
            // No wallpaper behind to preview it on (Settings), or no place
            // of its own to show it in: the Icon row shows the icon.
            binding.previewCard.visibility = View.GONE
            FolderEditPreview.IconDrawing(scope, listOf(binding.iconValueImage), draw)::redraw
        } else {
            // The preview names it, as an app's does: no title.
            AppEditSheet.dressForPreview(context, viewModel, dialog, binding)
            fun state(edit: EditableFolder.Edit) =
                FolderEditPreview.State(edit.name, edit.hideLabel, icon.copy(raw = icon.savedRaw))
            val preview = FolderEditPreview(
                binding, scope,
                opened = state(EditableFolder.Edit(folder.name, folder.hideLabel == true, icon)),
                now = { state(edit()) }, shownName = folder::shown, draw = draw
            )
            binding.editLabel.doAfterTextChanged { preview.render() }
            binding.hideLabelSwitch.setOnCheckedChangeListener { _, _ -> preview.render() }
            preview::render
        }
        val toOpen = folder.swipes?.toOpen
        val iconChoice = SwipeIconChoice(binding, swipeIcon) { picked ->
            swipeIcon = picked
            toOpen?.let { sayStyle(binding, it.setIcon(picked)) }
            render()
        }
        val refresh = {
            iconChoice.show(toOpen?.opens?.invoke(swipeToOpen) == true && !icon.isCustom)
            render()
        }
        bindIconRows(scope, viewModel, binding, icon, pickPhoto, folder.pickerApps, refresh)
        bindSwipes(binding, viewModel, folder.swipes, swipeToOpen) {
            swipeToOpen = it
            // With no icon of its own it can take its first item's look.
            refresh()
        }
        // Nebula: as it sits, on its dock's panel or not (EditPreviewLook).
        place?.let { EditPreviewLook.dress(binding, viewModel, it) }
        render()

        val save = {
            folder.save(edit())
            dialog.dismiss()
        }
        binding.saveButton.setOnClickListener { save() }
        folder.style?.let { styleRow(binding, it.target, it.look, save) }
        dialog.show()
    }

    // Its swipes and double tap, an app's icon beside its name, and Swipe
    // to open folder, which commits at once. While that is on the swipe up
    // is the folder's own; the action it held is kept and comes back when
    // the switch goes off.
    private fun bindSwipes(
        binding: SheetAppEditBinding,
        viewModel: LauncherViewModel,
        swipes: EditableFolder.Swipes?,
        swipeToOpen: Boolean,
        onSwipeToOpen: (Boolean) -> Unit
    ) {
        val context = binding.root.context
        val gestures = GestureRows(
            binding, { swipes?.label?.invoke(it) }, { gesture, picked -> swipes?.onEdit?.invoke(gesture, picked) },
            { swipes?.target?.invoke(it) }
        ) { TargetIcon.of(viewModel, it) }
        val toOpen = swipes?.toOpen
        var on = swipeToOpen
        gestures.override = { gesture ->
            context.getString(R.string.open_folder)
                .takeIf { gesture == IconGesture.UP && toOpen?.opens?.invoke(on) == true }
        }
        gestures.show(swipes != null)
        binding.swipeToOpenRow.visibility = if (toOpen != null) View.VISIBLE else View.GONE
        if (toOpen == null) return
        binding.swipeToOpenSwitch.isChecked = on
        binding.swipeToOpenRow.setOnClickListener { binding.swipeToOpenSwitch.toggle() }
        binding.swipeToOpenSwitch.setOnCheckedChangeListener { _, checked ->
            on = checked
            toOpen.set(checked)
            gestures.render()
            onSwipeToOpen(checked)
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
}
