package com.supernova.launcher.ui.settings

import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.view.LayoutInflater
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.databinding.SheetPictureChoiceBinding
import com.supernova.launcher.ui.AppTraySheet
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.PaneTitles
import com.supernova.launcher.ui.PickerLook
import com.supernova.launcher.ui.SettingsContext
import com.supernova.launcher.ui.Sheets

// Nebula: a choice picked by its looks (Choice.picture), as a page of tiles
// with a large picture each: how the apps in a folder's icon are arranged
// (#13). It lies over the page or the sheet it was opened from, Settings' or
// the launcher's, so a tap on a tile and Back both lead back to it.
internal object PictureChoicePage {

    // An open page, for what opens it again after a turn (PictureReturn).
    class Open(private val dialog: Dialog, private val list: RecyclerView) {

        // The first tile in view; null once the page is closed.
        fun firstTile(): Int? = (list.layoutManager as? GridLayoutManager)
            ?.findFirstVisibleItemPosition()?.takeIf { dialog.isShowing }?.coerceAtLeast(0)
    }

    // from: the first tile to have in view, for a page that was open a moment
    // ago and is there again at once; null for the one in force in view.
    fun show(context: Context, viewModel: LauncherViewModel, choice: Choice, from: Int? = null): Open? {
        val draw = choice.picture ?: return null
        val prefs = viewModel.state.value.prefs
        val colors = SettingsContext.of(context, prefs)
        val look = PickerLook.of(context, prefs)
        val binding = SheetPictureChoiceBinding.inflate(LayoutInflater.from(colors))
        binding.sheetBack.imageTintList = ColorStateList.valueOf(look.ink)
        binding.pictureChoiceTitle.setTextColor(look.ink)
        binding.pictureChoiceTitle.setText(choice.title)
        PaneTitles.name(binding.root, colors.getString(choice.title))

        val dialog = Sheets.open(colors)
        val tiles = PictureTiles(look, choice, PicturePainter(colors, dialog.lifecycleScope, draw)) { index ->
            dialog.dismiss()
            choice.onPick(index)
        }
        layOut(binding, tiles, choice.selected, from)
        dialog.setContentView(binding.root)
        look.sheet(dialog)
        Sheets.fullPage(dialog)
        AppTraySheet.fillBars(dialog, look)
        if (from != null) dialog.window?.setWindowAnimations(0)
        dialog.show()
        return Open(dialog, binding.pictureChoiceList)
    }

    // As many tiles across as there is room for, a turned phone's too: the
    // launcher keeps the page open as it turns.
    private fun layOut(binding: SheetPictureChoiceBinding, tiles: PictureTiles, selected: Int, from: Int?) {
        val list = binding.pictureChoiceList
        val density = list.resources.displayMetrics.density
        val grid = GridLayoutManager(list.context, PictureTiles.MIN_COLUMNS)
        list.layoutManager = grid
        list.adapter = tiles
        // A tile's picture coming in is no change to fade.
        list.itemAnimator = null
        var opening = true
        list.addOnLayoutChangeListener { _, left, _, right, _, _, _, _, _ ->
            val columns = PictureTiles.columns(((right - left) / density).toInt())
            if (!opening && columns == grid.spanCount) return@addOnLayoutChangeListener
            val first = opening
            opening = false
            list.post {
                grid.spanCount = columns
                // The one in force in view; the first ones stay where it is among them.
                if (first && from != null) {
                    grid.scrollToPositionWithOffset(from, 0)
                } else if (first && selected >= 0) {
                    list.scrollToPosition(selected)
                }
            }
        }
    }
}
