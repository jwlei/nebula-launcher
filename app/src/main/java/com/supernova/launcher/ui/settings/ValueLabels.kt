package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R

// Nebula: a strength or blur bar's value: Off at 0, as every such bar
// reads (the widget's blur and shadows), else its percent.
internal fun offOrPercent(context: Context, value: Int): String =
    if (value == 0) context.getString(R.string.mode_off) else context.getString(R.string.opacity_percent, value)
