package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.ui.theme.WidgetRoom
import com.supernova.launcher.widget.HostedContent
import com.supernova.launcher.widget.SupernovaWidgetHostView

// Nebula: the widget a widget's page shows in its preview
// (WidgetPagePreview): its id, its margins as kept now (dp), its content's
// zoom (1 for none), what draws a Folder widget's content, which is the
// launcher's own view and not the system's (SupernovaWidgetHost), and the
// stack it is in, if it is in one.
class ShownWidget(
    val id: Int,
    val margins: () -> WidgetRoom,
    val scale: () -> Float,
    val folder: ((SupernovaWidgetHostView) -> HostedContent)? = null,
    val stack: () -> ShownStack? = { null }
)
