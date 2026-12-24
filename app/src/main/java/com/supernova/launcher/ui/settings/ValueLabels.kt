package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R

// Nebula: a strength or blur bar's value: Off at 0, as every such bar
// reads (the widget's blur and shadows), else its percent.
internal fun offOrPercent(context: Context, value: Int): String =
    if (value == 0) context.getString(R.string.mode_off) else context.getString(R.string.opacity_percent, value)

// A corner bar's value: Full at its end, the pill (rounder than half the
// bar's height is the same), else its radius.
internal fun fullOrDp(context: Context, dp: Int, full: Int): String =
    if (dp >= full) context.getString(R.string.dock_corner_full) else context.getString(R.string.padding_dp_value, dp)
