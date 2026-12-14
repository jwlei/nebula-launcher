package com.supernova.launcher.ui.settings.preview

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.Drawable
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.view.Gravity
import androidx.core.view.descendants
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.modes.AppKeys
import com.supernova.launcher.modes.Favorite
import com.supernova.launcher.modes.FavoriteWidget
import com.supernova.launcher.modes.HomeListAdapter
import com.supernova.launcher.modes.LettersPiece
import com.supernova.launcher.modes.ListLook
import com.supernova.launcher.modes.ListPiece
import com.supernova.launcher.modes.ListRow
import com.supernova.launcher.modes.ListRows
import com.supernova.launcher.modes.SearchPiece
import com.supernova.launcher.modes.WidgetStandIn
import com.supernova.launcher.ui.LabelSections
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.dp

// Nebula: the A-Z list's own pieces with the phone's own apps, side by side
// as they first are, at the screen's width and shrunk into the settings
// page's card. A picture: it takes no touch.
@SuppressLint("ViewConstructor") // Only ever made here, never from a layout.
class HomeListPreview(context: Context, private val viewModel: LauncherViewModel) : FrameLayout(context) {

    private val list = ListPiece(context)
    private val letters = LettersPiece(context)
    private val search = SearchPiece(context)
    private val screen = FrameLayout(context)
    private val apps = viewModel.visibleApps()
    private val rows = ListRows(apps, LabelSections::of)
    private val adapter = HomeListAdapter(object : HomeListAdapter.Host {
        override fun icon(app: LaunchableApp, onLate: () -> Unit): Drawable? = viewModel.appCatalog().iconFor(app)
        override fun folderIcon(folder: ListRow.Folder, onLate: () -> Unit): Drawable? =
            folder.apps.firstOrNull()?.let(viewModel.appCatalog()::iconFor)
        override fun onTap(view: View, row: ListRow) = Unit
        override fun onHold(view: View, row: ListRow) = Unit
        override fun widget(widget: FavoriteWidget): View = WidgetStandIn.of(context, widget)
        override fun onMissing(widget: FavoriteWidget) = Unit
    })

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        list.recycler.adapter = adapter
        list.backgrounds.spreadBehind(listOf(letters, search))
        list.favoritesShare = FAVORITES_SHARE
        screen.clipChildren = false
        // The list first, whichever side the letters are on: the background of
        // all of it is the list's, and would cover what is under it.
        for (piece in listOf(list, letters, search)) screen.addView(piece)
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

    // Its backgrounds' blur is of the picture the preview stands on, which
    // scrolls away with it. Left to find the real wallpaper, they each drew the
    // part behind their place on the screen, and slid over the picture. Each
    // time: show() gives them new ones.
    fun standOn(stage: View, map: BackdropDrawable.StageMap) = screen.descendants.forEach {
        (it.background as? BackdropDrawable)?.let { blur ->
            blur.stage = stage
            blur.stageMap = map
        }
    }

    private fun placeLetters(onLeft: Boolean) {
        val lettersAt = if (onLeft) Gravity.START else Gravity.END
        val listAt = if (onLeft) Gravity.END else Gravity.START
        val wide = (resources.displayMetrics.widthPixels * LIST_SHARE).toInt()
        val narrow = resources.displayMetrics.widthPixels - wide
        list.layoutParams = LayoutParams(wide, LayoutParams.MATCH_PARENT, listAt)
        letters.layoutParams = LayoutParams(narrow, LayoutParams.MATCH_PARENT, lettersAt)
            .apply { bottomMargin = dp(SEARCH_DP) }
        search.layoutParams = LayoutParams(narrow, dp(SEARCH_DP), lettersAt or Gravity.BOTTOM)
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
        // The list's part of the width, and the favorites' of its height.
        const val LIST_SHARE = 0.8f
        const val FAVORITES_SHARE = 0.6f
        const val SEARCH_DP = 72
    }
}
