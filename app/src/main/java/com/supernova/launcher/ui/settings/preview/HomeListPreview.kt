package com.supernova.launcher.ui.settings.preview

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.Drawable
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import androidx.core.view.descendants
import androidx.core.view.doOnNextLayout
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.modes.AppKeys
import com.supernova.launcher.modes.Favorite
import com.supernova.launcher.modes.FavoriteWidget
import com.supernova.launcher.modes.HomeList
import com.supernova.launcher.modes.HomeListAdapter
import com.supernova.launcher.modes.LetterScroll
import com.supernova.launcher.modes.LetterStand
import com.supernova.launcher.modes.LettersPiece
import com.supernova.launcher.modes.ListIcons
import com.supernova.launcher.modes.ListFrame
import com.supernova.launcher.modes.ListLook
import com.supernova.launcher.modes.ListOrder
import com.supernova.launcher.modes.ListPiece
import com.supernova.launcher.modes.ListRow
import com.supernova.launcher.modes.SearchPiece
import com.supernova.launcher.modes.WidgetStandIn
import com.supernova.launcher.ui.ItemIcons
import com.supernova.launcher.ui.LabelSections
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.dp

// Nebula: the List launcher's frame with the phone's own apps, at the
// screen's width and shrunk into the settings page's card. A picture: it
// takes no touch. page: whether it shows the favorites or a picked letter.
@SuppressLint("ViewConstructor") // Only ever made here, never from a layout.
class HomeListPreview(
    context: Context,
    private val viewModel: LauncherViewModel,
    private val page: ListPreviewPage
) : FrameLayout(context) {

    private val list = ListPiece(context)
    private val letters = LettersPiece(context)
    private val search = SearchPiece(context)
    private val screen = ListFrame(context, list, letters, search)
    private val apps = viewModel.visibleApps()
    private val order = ListOrder(LabelSections::of, viewModel::sortedApps)
    private var drawn = HomeList()
    private val stand = LetterStand(list, { order.rows }, { drawn })

    // The letter shown as picked, null for the favorites.
    private var letter: String? = null
    private val smooth: Boolean get() = drawn.letterScroll == LetterScroll.SMOOTH && !drawn.scrollLock
    // Nebula: the icons as the list draws them (ListIcons): badged, and a
    // folder's made of its apps.
    private val icons = ListIcons(viewModel, ItemIcons(context, viewModel))
    private val adapter = HomeListAdapter(object : HomeListAdapter.Host {
        override fun icon(app: LaunchableApp, onLate: () -> Unit): Drawable? = icons.of(app, onLate)
        override fun folderIcon(folder: ListRow.Folder, onLate: () -> Unit): Drawable? = icons.of(folder, onLate)
        override fun onTap(view: View, row: ListRow) = Unit
        override fun onHold(view: View, row: ListRow) = Unit
        override fun widget(widget: FavoriteWidget): View = WidgetStandIn.of(context, widget)
        override fun onMissing(widget: FavoriteWidget) = Unit
    })

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        list.recycler.adapter = adapter
        list.backgrounds.spreadBehind(listOf(letters, search))
        addView(screen)
    }

    fun show(prefs: LauncherPrefs) {
        val look = ListLook(context, prefs)
        order.follow(apps, look.list)
        // Not filled until the list is first turned on.
        val shown = if (look.list.favorites == null) look.list.copy(favorites = sample()) else look.list
        drawn = look.list
        page.follow(drawn)
        val sections = order.rows.letters
        letter = if (page.onLetter) sections.getOrNull(sections.size / 2) else null
        // A locked list never gets to the apps under them.
        list.favoritesShare = if (drawn.scrollLock) 1f else FAVORITES_SHARE
        adapter.show(rows(shown), look, restyled = true)
        screen.arrange(look.list)
        list.wear(look)
        letters.wear(prefs, look, sections)
        letters.letters.marked = letter
        search.wear(prefs, look.list.search)
        // A letter's place goes by the list's height: out of sight until then.
        list.recycler.alpha = if (letter == null) 1f else 0f
        if (letter == null) list.rest(0)
        list.recycler.scrollToPosition(0)
        if (letter != null) list.recycler.doOnNextLayout { post(::standAtLetter) }
    }

    private fun rows(shown: HomeList): List<ListRow> =
        letter?.let { if (smooth) order.rows.allLetters else order.rows.letter(it) }
            ?: order.rows.home(shown, openFolder = null)

    // As the list does with a finger halfway down the letters (ListScreen.show).
    private fun standAtLetter() {
        val label = letter ?: return
        if (smooth) {
            stand.goTo(label, smooth = false)
        } else {
            list.rest(list.lowered(adapter.itemCount, list.recycler.height / 2f))
        }
        list.recycler.alpha = 1f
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
        // The favorites' part of the shelf's height.
        const val FAVORITES_SHARE = 0.6f
    }
}
