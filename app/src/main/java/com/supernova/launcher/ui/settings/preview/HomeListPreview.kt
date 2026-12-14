package com.supernova.launcher.ui.settings.preview

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.Drawable
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.modes.AppKeys
import com.supernova.launcher.modes.Favorite
import com.supernova.launcher.modes.HomeListAdapter
import com.supernova.launcher.modes.LettersPiece
import com.supernova.launcher.modes.ListLook
import com.supernova.launcher.modes.ListPiece
import com.supernova.launcher.modes.ListRow
import com.supernova.launcher.modes.ListRows
import com.supernova.launcher.modes.SearchPiece
import com.supernova.launcher.ui.LabelSections
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.dp

// Nebula: the A-Z list's own pieces with the phone's own apps, side by side
// as they first are, at the screen's width and shrunk into the settings
// page's card. A picture: it takes no touch.
@SuppressLint("ViewConstructor") // Only ever made here, never from a layout.
class HomeListPreview(context: Context, private val viewModel: LauncherViewModel) : FrameLayout(context) {

    private val list = ListPiece(context)
    private val letters = LettersPiece(context)
    private val search = SearchPiece(context)
    private val screen = LinearLayout(context)
    private val side = LinearLayout(context)
    private val apps = viewModel.visibleApps()
    private val rows = ListRows(apps, LabelSections::of)
    private val adapter = HomeListAdapter(object : HomeListAdapter.Host {
        override fun icon(app: LaunchableApp, onLate: () -> Unit): Drawable? = viewModel.appCatalog().iconFor(app)
        override fun folderIcon(folder: ListRow.Folder, onLate: () -> Unit): Drawable? =
            folder.apps.firstOrNull()?.let(viewModel.appCatalog()::iconFor)
        override fun onTap(view: View, row: ListRow) = Unit
        override fun onHold(view: View, row: ListRow) = Unit
    })

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        list.recycler.adapter = adapter
        list.backgrounds.spreadBehind(listOf(letters, search))
        side.orientation = LinearLayout.VERTICAL
        side.clipChildren = false
        side.addView(letters, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
        side.addView(search, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(SEARCH_DP)))
        screen.clipChildren = false
        screen.addView(list, LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, LIST_SHARE))
        screen.addView(side, LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        addView(screen)
    }

    fun show(prefs: LauncherPrefs) {
        val look = ListLook(context, prefs)
        // Not filled until the list is first turned on.
        val shown = if (look.list.favorites == null) look.list.copy(favorites = sample()) else look.list
        adapter.show(rows.home(shown, openFolder = null), look, restyled = true)
        list.wear(look)
        placeLetters(look.list.letters.onLeft)
        letters.wear(prefs, look, rows.letters)
        search.wear(prefs)
    }

    private fun placeLetters(onLeft: Boolean) {
        val at = if (onLeft) 0 else 1
        if (screen.indexOfChild(side) == at) return
        screen.removeView(side)
        screen.addView(side, at)
    }

    private fun sample(): List<Favorite> = apps.take(SAMPLE_FAVORITES).map { Favorite(app = AppKeys.of(it)) }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val height = dp(HEIGHT_DP)
        screen.measure(
            MeasureSpec.makeMeasureSpec(resources.displayMetrics.widthPixels, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec((height / SCALE).toInt(), MeasureSpec.EXACTLY)
        )
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), height)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        screen.pivotX = 0f
        screen.pivotY = 0f
        screen.scaleX = SCALE
        screen.scaleY = SCALE
        val x = ((width - screen.measuredWidth * SCALE) / 2).toInt()
        screen.layout(x, 0, x + screen.measuredWidth, screen.measuredHeight)
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean = true

    private companion object {
        const val HEIGHT_DP = 300
        const val SCALE = 0.55f
        const val SAMPLE_FAVORITES = 4
        const val LIST_SHARE = 4f
        const val SEARCH_DP = 72
    }
}
