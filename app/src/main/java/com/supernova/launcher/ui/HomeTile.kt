package com.supernova.launcher.ui

import android.graphics.Rect
import android.view.View
import androidx.core.view.children
import androidx.core.view.descendants
import com.supernova.launcher.R
import com.supernova.launcher.databinding.ActivityLauncherBinding
import com.supernova.launcher.widget.WidgetResizeFrame

// Nebula: an icon, folder or widget on the page in view or in the dock, moved
// from where it was. at: its place on the screen's root, which its own
// movement doesn't change.
internal class HomeTile(private val view: View, val at: Rect, val inDock: Boolean) {
    private val x = view.translationX
    private val y = view.translationY
    private val scaleX = view.scaleX
    private val scaleY = view.scaleY
    private val alpha = view.alpha

    fun place(dx: Float = 0f, dy: Float = 0f, scale: Float = 1f, alpha: Float = 1f) {
        view.translationX = x + dx
        view.translationY = y + dy
        view.scaleX = scaleX * scale
        view.scaleY = scaleY * scale
        view.alpha = this.alpha * alpha
    }

    fun putBack() = place()

    companion object {
        fun all(binding: ActivityLauncherBinding): List<HomeTile> {
            val page = binding.workspacePager.currentWorkspaceCanvas()?.children ?: emptySequence()
            val tiles = page.map { it to false } + binding.dockBar.descendants.map { it to true }
            return tiles.filter { (view, _) ->
                view.getTag(R.id.tag_item_id) != null && view.isShown && view !is WidgetResizeFrame
            }.map { (view, inDock) ->
                val at = Rect(0, 0, view.width, view.height)
                binding.root.offsetDescendantRectToMyCoords(view, at)
                HomeTile(view, at, inDock)
            }.toList()
        }
    }
}
