package com.supernova.launcher.ui

import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.ActivityLauncherBinding

// Nebula: the switch Shrink home screen under App animation: as an app opens,
// the home screen and the dock shrink a little toward the screen's middle and a
// shade comes over the wallpaper behind them. The wallpaper itself stays:
// newer Android lets no app zoom it.
internal class HomeStepsBack private constructor(views: List<View>, root: View, private val shade: View) :
    BehindMove(Motion.MEDIUM_MS.toFloat()) {

    private val parts = views.map { Part(it, root) }

    override fun place(out: Float) {
        parts.forEach { it.scale(scale(out)) }
        shade.alpha = shade(out)
    }

    override fun putBack() {
        parts.forEach { it.putBack() }
        shade.alpha = 0f
    }

    // Scaled about the screen's middle, so all of them go as one. By its
    // pivot: where it stands is the drawer's to set (DrawerController).
    private class Part(private val view: View, root: View) {
        private val scaleX = view.scaleX
        private val scaleY = view.scaleY
        private val pivot = if (view.isPivotSet) view.pivotX to view.pivotY else null

        init {
            view.pivotX = root.width / 2f - view.left
            view.pivotY = root.height / 2f - view.top
        }

        fun scale(by: Float) {
            view.scaleX = scaleX * by
            view.scaleY = scaleY * by
        }

        fun putBack() {
            scale(1f)
            view.resetPivot()
            pivot?.let { (x, y) ->
                view.pivotX = x
                view.pivotY = y
            }
        }
    }

    companion object {
        private const val SMALLEST = 0.92f
        private const val DARKEST = 0.45f

        fun isOn(prefs: LauncherPrefs): Boolean = DrawerExtras.of(prefs).homeStepsBack

        fun scale(out: Float): Float = 1f - (1f - SMALLEST) * out

        fun shade(out: Float): Float = DARKEST * out

        fun of(binding: ActivityLauncherBinding): HomeStepsBack = HomeStepsBack(
            listOf(
                binding.workspacePager, binding.dockBar, binding.pageIndicator,
                binding.dockSwipeIndicator, binding.desktopSearchBar, binding.desktopSearchWidget
            ),
            binding.root, shadeIn(binding.root)
        )

        // Under everything on the home screen, made the first time and clear
        // but for this.
        private fun shadeIn(root: ViewGroup): View = root.findViewById(R.id.home_shade) ?: View(root.context).apply {
            id = R.id.home_shade
            alpha = 0f
            setBackgroundColor(Color.BLACK)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            val all = ViewGroup.LayoutParams.MATCH_PARENT
            root.addView(this, 0, ViewGroup.LayoutParams(all, all))
        }
    }
}
