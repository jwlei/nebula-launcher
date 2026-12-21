package com.supernova.launcher.widget

import android.widget.RemoteViews
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.CopyOnWriteArrayList

// Nebula: the launcher's widget views, for a widget's page in Settings
// (WidgetPagePreview), which reads the size the home screen gives the
// widget and follows its updates while the launcher listens for them.
// Weak: a view the launcher lets go of drops out by itself.
object LiveWidgets {

    private val views: MutableMap<SupernovaWidgetHostView, Boolean> = Collections.synchronizedMap(WeakHashMap())
    private val listeners = CopyOnWriteArrayList<Listener>()

    // Whoever wants a widget's new content, by its id.
    class Listener(val id: Int, val onUpdate: (RemoteViews?) -> Unit)

    fun add(view: SupernovaWidgetHostView) {
        views[view] = true
    }

    // The widget's view as laid out, one on a window first: a stack's
    // hidden ones and a view replaced by a new one are not.
    fun find(id: Int): SupernovaWidgetHostView? {
        val laidOut = synchronized(views) {
            views.keys.filter { it.appWidgetId == id && it.width > 0 && it.height > 0 }
        }
        return laidOut.firstOrNull { it.isAttachedToWindow } ?: laidOut.firstOrNull()
    }

    fun listen(listener: Listener) {
        listeners += listener
    }

    fun stop(listener: Listener) {
        listeners -= listener
    }

    // From a launcher view's update; another view (a preview's) tells no one.
    internal fun updated(view: SupernovaWidgetHostView, content: RemoteViews?) {
        if (listeners.isEmpty() || !views.containsKey(view)) return
        listeners.filter { it.id == view.appWidgetId }.forEach { it.onUpdate(content) }
    }
}
