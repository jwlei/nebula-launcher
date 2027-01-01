package com.jwlei.nebula.data

import com.jwlei.nebula.widget.BlurPanels

// Nebula: a placed Background panel widget, which lies under the other items.
// Not one that comes first in a stack: the stack is a widget like any other.
val LauncherItem.isBlurPanel: Boolean
    get() = itemType == ItemType.WIDGET && stacked.isEmpty() && BlurPanels.isPanel(widgetProvider)
