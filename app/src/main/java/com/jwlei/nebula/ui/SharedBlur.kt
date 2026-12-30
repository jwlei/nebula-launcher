package com.jwlei.nebula.ui

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.View

// Nebula: a blur on views that more than one thing asks for: the expanded
// dock and the search window both blur the home screen's (DockFoldMotion,
// SearchBackdrop). A view has one effect, so each has a Source, and a view
// gets the widest radius asked for it: opening search folds the dock, whose
// end took the search window's blur off with its own.
//
// draw: puts a radius in px on one, 0 for none. Called only for a change.
class SharedBlur<V : Any>(private val draw: (V, Int) -> Unit) {

    private val sources = mutableListOf<Source>()
    private val drawn = mutableMapOf<V, Int>()

    fun source(views: List<V>): Source = Source(views).also(sources::add)

    inner class Source internal constructor(internal val views: List<V>) {
        var radius: Int = 0
            set(value) {
                if (value == field) return
                field = value
                views.forEach(::redraw)
            }
    }

    private fun redraw(view: V) {
        val wanted = sources.filter { view in it.views }.maxOf { it.radius }
        if ((drawn.put(view, wanted) ?: 0) != wanted) draw(view, wanted)
    }

    companion object {
        // On the views themselves, from Android 12 (HomeBehind.canBlur).
        fun ofViews() = SharedBlur<View> { view, radius ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val px = radius.toFloat()
                view.setRenderEffect(
                    if (radius <= 0) null else RenderEffect.createBlurEffect(px, px, Shader.TileMode.CLAMP)
                )
            }
        }
    }
}
