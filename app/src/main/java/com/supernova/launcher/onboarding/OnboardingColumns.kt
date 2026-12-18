package com.supernova.launcher.onboarding

import android.content.Context
import android.view.View
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
import com.supernova.launcher.databinding.ActivityOnboardingBinding

// Nebula (decision of 18 December): the first run on a screen wider than it
// is tall (a phone turned sideways, a tablet in landscape) lays the live
// preview beside the step's choices, two columns, so the preview stays in
// view while the tiles are tapped. Stacked, the preview took what was left
// above the choices, which in landscape was next to nothing, and at a large
// font the tiles sat cut under Next. Only where the views go changes, from
// the one layout (activity_onboarding.xml): no step works differently. The
// activity is made again on a turn, so this is set once, in onCreate.
internal object OnboardingColumns {

    // Wide enough for two columns: the choices still get a phone's width.
    const val MIN_WIDTH_DP = 560

    // The preview's share of the width.
    private const val PREVIEW_SHARE = 0.42f
    private const val GAP_DP = 8

    fun twoColumns(widthDp: Int, heightDp: Int): Boolean = widthDp > heightDp && widthDp >= MIN_WIDTH_DP

    fun of(context: Context): Boolean = context.resources.configuration.let {
        twoColumns(it.screenWidthDp, it.screenHeightDp)
    }

    // The home screen the preview stands for, from the window's size. A
    // phone's home stays upright when the phone is turned (LauncherActivity's
    // homeOrientationRequest), so a sideways window stands for the upright
    // home: drawn at the window's own shape, its grid got a third of the
    // height and the page's icons came out as dots. A wide screen's home
    // turns with it, so it keeps the window's shape.
    fun homeSize(width: Int, height: Int, wide: Boolean): Pair<Int, Int> =
        if (wide || width <= height) width to height else height to width

    fun homeSize(context: Context, width: Int, height: Int): Pair<Int, Int> =
        homeSize(width, height, com.supernova.launcher.data.DeviceProfile.isWide(context))

    // The side padding of the steps: none in two columns, which use the
    // whole width, else the reading column's (WideScreen), as the welcome
    // page keeps.
    fun gutter(context: Context, column: Int): Int = if (of(context)) 0 else column

    // The preview on the left, from the top bar to the foot; the choices and
    // Next on the right. The top bar stays across the top.
    fun apply(binding: ActivityOnboardingBinding) {
        val flow: ConstraintLayout = binding.onboardingFlow
        if (!of(flow.context)) return
        val split = View.generateViewId()
        val gap = (GAP_DP * flow.resources.displayMetrics.density).toInt()
        val pane = binding.onboardingPreviewPane.id
        val panel = binding.onboardingPanelScroll.id
        val next = binding.onboardingNext.id
        ConstraintSet().apply {
            clone(flow)
            create(split, ConstraintSet.VERTICAL_GUIDELINE)
            setGuidelinePercent(split, PREVIEW_SHARE)
            connect(pane, ConstraintSet.END, split, ConstraintSet.START, gap)
            connect(pane, ConstraintSet.BOTTOM, ConstraintSet.PARENT_ID, ConstraintSet.BOTTOM, gap)
            connect(panel, ConstraintSet.START, split, ConstraintSet.END)
            setVerticalBias(panel, 0f)
            connect(next, ConstraintSet.START, split, ConstraintSet.END, gap)
            applyTo(flow)
        }
    }
}
