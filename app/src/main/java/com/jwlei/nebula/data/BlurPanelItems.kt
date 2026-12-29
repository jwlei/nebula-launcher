package com.jwlei.nebula.data

import com.jwlei.nebula.widget.BlurPanels

// Nebula: a placed Blur panel widget, which lies under the other items.
val LauncherItem.isBlurPanel: Boolean
    get() = itemType == ItemType.WIDGET && BlurPanels.isPanel(widgetProvider)
