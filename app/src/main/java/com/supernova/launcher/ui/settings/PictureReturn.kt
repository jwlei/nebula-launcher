package com.supernova.launcher.ui.settings

import android.app.Activity
import android.os.Bundle
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: the page of pictures over a Settings page, kept across a turn of the
// phone, which makes Settings anew without its dialogs (the launcher stays, and
// its Edit sheet with the pictures over it). What is kept is the row that
// opened it and the first tile in view; the row opens it again, with the
// choice as it is now.
internal class PictureReturn(private val activity: Activity, private val viewModel: LauncherViewModel) {

    private var title = 0
    private var page: PictureChoicePage.Open? = null

    // The first tile of the page being opened again; null for a tap on the row.
    private var place: Int? = null

    fun show(choice: Choice) {
        title = choice.title
        page = PictureChoicePage.show(activity, viewModel, choice, from = place)
    }

    fun save(state: Bundle) {
        val first = page?.firstTile() ?: return
        state.putInt(TITLE, title)
        state.putInt(FIRST, first)
    }

    // items: the page showing, as it is made again. Not after Android ended the
    // app, when there are no apps to draw yet.
    fun restore(state: Bundle, items: List<SettingItem>) {
        val opener = state.getInt(TITLE, 0)
        val row = items.filterIsInstance<SettingItem.Row>().firstOrNull { it.title == opener } ?: return
        if (opener == 0 || viewModel.state.value.apps.isEmpty()) return
        activity.window.decorView.post {
            if (activity.isFinishing || activity.isDestroyed) return@post
            place = state.getInt(FIRST)
            row.onClick()
            place = null
        }
    }

    private companion object {
        const val TITLE = "settings_pictures"
        const val FIRST = "settings_pictures_first"
    }
}
