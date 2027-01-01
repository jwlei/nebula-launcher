package com.jwlei.nebula.ui.settings.preview

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.LayerDrawable
import android.view.View
import androidx.activity.ComponentDialog
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.onboarding.HomeGaps
import com.jwlei.nebula.onboarding.HomePreviewView
import com.jwlei.nebula.onboarding.OnboardingColumns
import com.jwlei.nebula.ui.Animations
import com.jwlei.nebula.ui.GridRoom
import com.jwlei.nebula.ui.LauncherUiState
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.Motion
import com.jwlei.nebula.ui.OpenDialogs
import com.jwlei.nebula.ui.SearchBarGap
import com.jwlei.nebula.ui.backdrop.BackdropDrawable
import com.jwlei.nebula.ui.dp
import com.jwlei.nebula.ui.settings.Measure
import com.jwlei.nebula.ui.settings.PreviewBehind
import com.jwlei.nebula.ui.settings.PreviewKind
import com.jwlei.nebula.ui.settings.StyleStage
import com.jwlei.nebula.ui.theme.Styles
import com.jwlei.nebula.ui.theme.SurfaceId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Nebula: a whole screen in small on its wallpaper (ScreenMiniature), top to
// bottom, for its order and its distances (ScreenPage): the home screen or the app drawer, where
// a page's preview shows only a strip of it.
internal abstract class ScreenSample(context: Context, content: View, window: Window) : LivePreview {

    // The screen it stands for, in px, and the system bars over it.
    class Window(val width: Int, val height: Int, val top: Int, val bottom: Int)

    val view = ScreenMiniature(context, window.width, window.height, content)
    protected val behind = BackdropDrawable(SurfaceId.HOME, clearToo = true, unblurred = true).apply {
        setColor(Color.TRANSPARENT)
        strength = 0
        stage = view
    }

    abstract fun show(prefs: LauncherPrefs)

    // The prefs the marked stretch is of.
    protected var marked = LauncherPrefs()
        private set

    override val isThere: Boolean get() = view.isAttachedToWindow

    override fun measuring(measure: Measure, prefs: LauncherPrefs) {
        marked = prefs
        view.mark(measure)
    }

    override fun measured(prefs: LauncherPrefs) = view.unmark(Animations.duration(prefs, Motion.MEDIUM_MS))

    // Its icons and names are read once, off the main thread.
    private class Home(
        private val context: Context,
        private val home: HomePreviewView,
        window: Window,
        viewModel: LauncherViewModel,
        dialog: ComponentDialog
    ) : ScreenSample(context, home, window) {
        private var latest: LauncherPrefs? = null
        private var page: HomePageSample? = null
        private val redraw = Runnable { latest?.let(::show) }

        init {
            home.standFor(window.width to window.height)
            home.topInset = window.top
            home.bottomInset = window.bottom
            home.stage = view
            view.background = LayerDrawable(arrayOf(StyleStage.wallpaperColors(context), behind))
            view.stretch = ::bands
            dialog.lifecycleScope.launch {
                // Opened by a link, the page can be up before the layout is read.
                viewModel.state.first { it.loaded }
                page = withContext(Dispatchers.Default) { HomePageSample.of(context, viewModel) }
                latest?.let(::show)
            }
        }

        override fun show(prefs: LauncherPrefs) {
            view.removeCallbacks(redraw)
            latest = prefs
            behind.setColor(Styles.resolve(context, prefs).of(SurfaceId.HOME).surface)
            home.gaps = HomeGaps.of(context, prefs)
            page?.let { home.bind(prefs, it.model, it.icons) }
        }

        // Drawn anew, once a frame however fast a drag sends changes.
        override fun tick(prefs: LauncherPrefs) {
            latest = prefs
            view.removeCallbacks(redraw)
            view.postOnAnimation(redraw)
        }

        private fun bands(measure: Measure): List<Band> = home.stands?.let { stands ->
            val rooms = HomeBands.Rooms(
                under = context.dp(GridRoom.bottom(marked)), dockToBar = context.dp(SearchBarGap.dock(marked))
            )
            HomeBands.of(
                measure, stands, rooms, seenDock = SeenEdges.shows(context, marked, SurfaceId.DOCK),
                seenBar = SeenEdges.shows(context, marked, SurfaceId.SEARCH_BAR)
            )
        }.orEmpty()
    }

    private class Drawer(
        context: Context,
        private val drawer: SettingsPreviewView,
        window: Window,
        private val viewModel: LauncherViewModel,
        dialog: ComponentDialog
    ) : ScreenSample(context, drawer, window) {
        private val dim = Color.TRANSPARENT.toDrawable()
        private var latest: LauncherPrefs? = null

        init {
            drawer.framed = true
            drawer.whole = window
            view.background = LayerDrawable(arrayOf(StyleStage.wallpaperColors(context), behind, dim))
            view.stretch = { drawer.bandsOf(it, marked) }
            view.tappable = { drawer.tabBar }
            drawer.onTabs = view::offer
            // As the home screen's, for the apps.
            if (!viewModel.state.value.listsApps) {
                dialog.lifecycleScope.launch {
                    viewModel.state.first { it.listsApps }
                    latest?.let(::show)
                }
            }
        }

        private val LauncherUiState.listsApps: Boolean get() = loaded && apps.isNotEmpty()

        override fun show(prefs: LauncherPrefs) {
            latest = prefs
            behind.strength = PreviewBehind.strength(PreviewKind.DRAWER, prefs)
            dim.color = PreviewBehind.scrim(PreviewKind.DRAWER, prefs)
            drawer.bind(PreviewKind.DRAWER, prefs, viewModel)
        }

        override fun tick(prefs: LauncherPrefs) {
            latest = prefs
            drawer.tick(prefs)
        }
    }

    companion object {
        fun of(
            context: Context, kind: PreviewKind, viewModel: LauncherViewModel, dialog: ComponentDialog
        ): ScreenSample {
            val window = window(context)
            return if (kind == PreviewKind.DRAWER) {
                Drawer(context, SettingsPreviewView(context), window, viewModel, dialog)
            } else {
                Home(context, HomePreviewView(context), window, viewModel, dialog)
            }
        }

        // The settings' own window, which is as large as the launcher's.
        private fun window(context: Context): Window {
            val decor = OpenDialogs.ownerOf(context)?.window?.decorView
            val metrics = context.resources.displayMetrics
            val (width, height) = OnboardingColumns.homeSize(
                context, decor?.width?.takeIf { it > 0 } ?: metrics.widthPixels,
                decor?.height?.takeIf { it > 0 } ?: metrics.heightPixels
            )
            val bars = decor?.let(ViewCompat::getRootWindowInsets)?.getInsets(WindowInsetsCompat.Type.systemBars())
            return Window(width, height, bars?.top ?: 0, bars?.bottom ?: 0)
        }
    }
}
