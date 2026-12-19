package com.supernova.launcher.ui

import android.view.View
import androidx.recyclerview.widget.RecyclerView

// Nebula: Move earlier and Move later on each row of a list whose order is
// otherwise changed only by a long-press and a drag (the drawer's own
// order, a folder's apps, the feed's cards), which a screen reader or a
// switch cannot do. Set as each row comes on screen; the row's key is read
// when the action runs, so a row bound to another item since moves that one.
object ListMoveActions {

    // key: the row's key, null for a row that doesn't move (a header, a
    // search's results); step: moves it by delta and says whether it could.
    fun attach(list: RecyclerView, key: (RecyclerView.ViewHolder) -> String?, step: (String, Int) -> Boolean) {
        list.addOnChildAttachStateChangeListener(object : RecyclerView.OnChildAttachStateChangeListener {
            override fun onChildViewAttachedToWindow(view: View) {
                val holder = list.getChildViewHolder(view) ?: return
                if (key(holder) == null) {
                    MoveActions.clear(view)
                    return
                }
                MoveActions.set(view, MoveActions.ORDER) { delta ->
                    list.findContainingViewHolder(view)?.let(key)?.let { step(it, delta) } ?: false
                }
            }

            override fun onChildViewDetachedFromWindow(view: View) = Unit
        })
    }

    // keys with key moved delta places, or null where it can't go.
    fun moved(keys: List<String>, key: String, delta: Int): List<String>? {
        val at = keys.indexOf(key)
        val to = at + delta
        if (at < 0 || delta == 0 || to !in keys.indices) return null
        return keys.toMutableList().apply { add(to, removeAt(at)) }
    }
}
