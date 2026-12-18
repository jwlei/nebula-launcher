package com.supernova.launcher.ui.theme

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.drawable.InsetDrawable
import android.view.View
import android.view.ViewGroup
import com.google.android.material.shape.MaterialShapeDrawable
import com.supernova.launcher.R
import com.supernova.launcher.ui.OpenDialogs
import java.util.Collections
import java.util.WeakHashMap

// Nebula: Android 11 and newer lay the Settings colours on its dialogs and
// sheets too (SettingsColors.resources: their plate, raised, and their text,
// dialogText), so a page dark in light mode (Graphite glass, Black and
// graphite) has dark dialogs with light text. Before Android 11 nothing can
// rewrite those resources, and the dialogs stayed white with dark text over
// the dark page. There, each dialog or sheet that opens over Settings takes
// the colours by hand, its plate and its text, whenever it is laid out
// (SettingsInk.follow says which). A dialog is a window of its own, which
// the page's own pass never reaches: it is found through its buttons, which
// every dialog has and PressViewInflater reports as they are made.
object DialogInk {

    // What a Settings activity's dialogs take: text colours swapped, and the
    // plate's colour (null to keep it) in place of base.
    private class Ink(val text: Map<Int, Int>, val plate: Int?, val base: Int)

    private val inks = WeakHashMap<Activity, Ink>()

    // The dialog windows already followed, by their root.
    private val followed = Collections.newSetFromMap(WeakHashMap<View, Boolean>())

    private val DIALOG_TEXT = listOf(R.color.dialogText, R.color.dialogTextSecondary)

    // Called with the page's text pairs (base colour to the one wanted) where
    // the colours could not be laid on.
    fun follow(activity: Activity, colors: Map<Int, Int>, text: List<Pair<Int, Int?>>) {
        val swaps = SettingsInk.swapsFor(text + DIALOG_TEXT.map { activity.getColor(it) to colors[it] })
        val base = activity.getColor(R.color.raised)
        val plate = colors[R.color.raised]?.takeIf { it != base }
        if (swaps.isEmpty() && plate == null) inks.remove(activity) else inks[activity] = Ink(swaps, plate, base)
    }

    // A button just made from a layout: once it is in its window, a dialog
    // over a followed activity takes the colours.
    fun watch(view: View) {
        if (inks.isEmpty()) return
        view.post { adopt(view) }
    }

    private fun adopt(view: View) {
        val activity = OpenDialogs.ownerOf(view.context)
        val ink = activity?.let { inks[it] }
        val root = view.rootView
        // The page itself is SettingsInk's.
        if (ink == null || root === activity?.window?.decorView || !followed.add(root)) return
        val paint = {
            SettingsInk.recolor(root, ink.text)
            ink.plate?.let { plate(root, ink.base, it) }
        }
        paint()
        root.viewTreeObserver.addOnGlobalLayoutListener { paint() }
    }

    // A dialog's plate (Material's shape, inset in the window) or a sheet's
    // (its shape tinted raised) still in the base colour takes the wanted one.
    private fun plate(view: View, base: Int, wanted: Int) {
        val background = view.background
        val shape = (if (background is InsetDrawable) background.drawable else background) as? MaterialShapeDrawable
        if (shape?.fillColor?.defaultColor == base) shape.fillColor = ColorStateList.valueOf(wanted)
        if (view.backgroundTintList?.defaultColor == base) view.backgroundTintList = ColorStateList.valueOf(wanted)
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) plate(view.getChildAt(index), base, wanted)
        }
    }
}
