package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.ui.theme.WidgetRoom

// Nebula: the widget a widget's page shows in its preview
// (WidgetPagePreview): its id, its margins as kept now (dp) and its
// content's zoom (1 for none).
class ShownWidget(val id: Int, val margins: () -> WidgetRoom, val scale: () -> Float)
