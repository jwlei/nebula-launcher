package com.supernova.launcher.ui

import android.animation.Animator
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.PopupWindow
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import androidx.core.view.doOnPreDraw
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.GridLayoutManager
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherItem
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.sqrt

// Launches, replacements and cleanup are not a manual return to the launcher.
internal fun PopupWindow.dismissForAction(animate: Boolean = true) {
    if (this is FolderWindow) dismissSilently(animate) else dismiss(animate)
}

// Opens a folder in place over the workspace instead of in a modal dialog.
// WINDOW mode is the classic anchored card; IMMERSIVE fills the screen over a
// dimmed scrim. Content lives in a RecyclerView grid that scrolls vertically
// or pages horizontally per FolderScroll. Reveal: the card expands
// out of the folder icon that was tapped and collapses back into it,
// whatever closes it.
class FolderPopup(private val context: Context) {

    private val parts = FolderParts(context)

    // Nebula's folder spacing: the padding around each member's icon and
    // the margin between the card's edge and its content. Set before
    // show(), whose signature stays upstream's.
    var spacing = FolderSpacing()

    // Nebula: the folder's own way of opening (FolderLook), its Edit's over
    // the settings, and where its name goes (nameAt). Set before show(), as
    // spacing is; open FULL_SCREEN comes in as mode. Taken by the next show().
    var look = com.supernova.launcher.data.FolderLook()

    // Nebula: Folder settings' Show arrow (FolderArrow), set and taken as look is.
    var arrow = false

    // Nebula: Folder settings' Large title (DrawerExtras.folderLargeTitle),
    // for an immersive card only; set before show() and taken by the next one.
    var largeTitle = false

    // Nebula: how a card of several pages shows which one is on
    // (FolderPageDots), set and taken as look is; null shows nothing.
    var pageDots: FolderPageDots.Look? = null

    // Nebula: what follows once Back has closed the card (FolderBack), for a
    // folder opened inside another; set before show() and taken by the next.
    var onBack: (() -> Unit)? = null

    // Nebula: where the card is scrolled to as it opens, for one Back opens
    // again; set before show() and taken by the next.
    var place: FolderPlace? = null

    // Nebula: how the card comes out of its icon (FolderAnimation), set and
    // taken as look is; the default grows the whole card out of it.
    var motion = FolderMotion()

    // Nebula: the shade and blur behind, from a card to the one in its place.
    private val behindCards = FolderBehindCards { FolderBehind(context, it) }

    // A folder of this many was touched, or let go of.
    fun onFolderTouched(count: Int, down: Boolean) = if (down) parts.prepare(count) else parts.stop()

    fun onScreenChanged() = parts.clear()

    fun show(
        anchor: View,
        title: String,
        members: List<LauncherItem>,
        adapter: FolderMemberAdapter,
        columnsOverride: Int = 0,
        mode: FolderMode = FolderMode.WINDOW,
        scroll: FolderScroll = FolderScroll.VERTICAL,
        // Resolved FOLDER surface; null keeps the drawable's default color.
        surfaceColor: Int? = null,
        // The resolved FOLDER text, for the name, its hint, the count and the
        // menu button; null keeps the theme's text color.
        textColor: Int? = null,
        // Style-engine radii/cuts for the card, in dp; null keeps bg_folder's
        // built-in 24dp round corners.
        cornerRadiiDp: FloatArray? = null,
        // Nebula: the resolved FOLDER outline (SurfaceBorder).
        outline: com.supernova.launcher.ui.theme.SurfaceBorder.Outline =
            com.supernova.launcher.ui.theme.SurfaceBorder.Outline.NONE,
        // folderShowName pref: hides the title row, its menu button too. The
        // folder's long-press menu still has what that menu held.
        showTitle: Boolean = true,
        // folderShowCount pref: the number of apps beside the name.
        showCount: Boolean = false,
        // folderShadow pref: the card's own elevation, not the window's - the
        // popup background is transparent, so the layout's 8dp is the shadow
        // anyone actually sees. Matches the menus; the window fills the screen,
        // so the only thing that could cut this shadow off is the card sitting
        // too close to the window's edge, which the margin below covers.
        shadow: Boolean = true,
        // The folder glass settings (GlassPrefs.folder): the card as a glass
        // pane in place of its colour, with no shadow, which would show
        // through it. Null keeps the colour.
        glass: com.supernova.launcher.data.PaneGlass? = null,
        // The glass's Background blur in percent (GlassPrefs.folderBlur): what
        // lies behind the card, blurred, where the phone blurs. 0 = none.
        blurPercent: Int = 0,
        // Nebula: what lies behind the folder (FolderBehind): its shade in
        // percent as stored (folderDim), and its blur in percent
        // (folderBehindBlur). The defaults leave both as they always were.
        behindDim: Int = FolderBehind.DIM_AUTO,
        behindBlur: Int = 0,
        // Animations.enabled: false skips the open/close transition.
        animate: Boolean = true,
        // Duration multiplier from the animation-speed pref.
        speed: Float = 1f,
        // False: the title is a name to read, not a field to rename in (the
        // private space card's).
        titleEditable: Boolean = true,
        // A text button on the title row, before the menu (the private space
        // card's Lock).
        actionLabel: CharSequence? = null,
        onAction: ((View) -> Unit)? = null,
        onRename: (String) -> Unit,
        // The title row's overflow button, handed over to anchor a menu on.
        onMenu: ((View) -> Unit)? = null,
        onDismiss: (() -> Unit)? = null,
        // The screen y the card stays above: the dock's top, so a folder
        // opened from the dock or the home grid never covers the dock's
        // icons. Null leaves the whole screen to it.
        keepAboveScreenY: Int? = null
    ): PopupWindow {
        // A drawer folder can be opened with the drawer's search keyboard up;
        // the card takes focus and would drop it a step late otherwise.
        anchor.hideKeyboardForWindow()
        // This show's only: the next folder sets its own, or follows the settings.
        val look = this.look.also { this.look = com.supernova.launcher.data.FolderLook() }
        val wantsArrow = this.arrow.also { this.arrow = false }
        // Immersive full screen: the card is the whole screen, square to its
        // edges, so its colour and opacity are the folder's background.
        val fill = look.fillsScreen
        val corners = if (fill) FloatArray(CORNERS) else cornerRadiiDp
        val namePlace = FolderNamePlace.of(look, this.largeTitle.also { this.largeTitle = false }, showTitle)

        parts.stop()
        val binding = parts.takeCard()
        val motion = this.motion.also { this.motion = FolderMotion() }
        val dots = FolderPageDots(binding.folderPageDots, binding.folderGrid, pageDots.also { pageDots = null })
        adapter.newTile = parts::takeTile
        binding.folderTitle.setText(title)
        val cardH = context.dp(spacing.cardPadH)
        // The top and side margins go on the grid's frame rather than the
        // card, so a corner badge can draw into them (#669, popup_folder);
        // the title row keeps the sides as its own. The card measures the same.
        binding.folderCard.setPadding(0, 0, 0, context.dp(spacing.cardPadBottom))
        binding.folderGridFrame.setPadding(cardH, context.dp(spacing.cardPadV), cardH, 0)
        (binding.folderTitleRow.layoutParams as ViewGroup.MarginLayoutParams).apply {
            marginStart = cardH
            marginEnd = cardH
        }
        val cellPadH = cellPadPx(context, spacing.paddingH)
        adapter.cellPaddingPx = cellPadH to cellPadPx(context, spacing.paddingV)

        if (corners != null) {
            // Style-engine corners replace the stock drawable outright.
            val density = context.resources.displayMetrics.density
            binding.folderCard.background = com.supernova.launcher.ui.theme.SurfaceShapes.background(
                surfaceColor ?: context.getColor(com.supernova.launcher.R.color.drawerBackground),
                FloatArray(CORNERS) { corners[it] * density },
                context.dp(DEFAULT_WINDOW_RADIUS_DP).toFloat(),
                com.supernova.launcher.ui.theme.SurfaceId.FOLDER
            )
        } else {
            surfaceColor?.let { color ->
                // The card shares bg_drawer's constant state with the drawer
                // sheet; mutate before recoloring so the sheet keeps its color.
                com.supernova.launcher.ui.theme.SurfaceGradients.fill(
                    binding.folderCard.background?.mutate() as? GradientDrawable,
                    com.supernova.launcher.ui.theme.SurfaceId.FOLDER, color
                )
            }
        }
        if (glass != null) {
            val density = context.resources.displayMetrics.density
            binding.folderCard.background = GlassPillDrawable(
                glass,
                context.dp(DEFAULT_WINDOW_RADIUS_DP).toFloat(),
                corners?.let { dp -> FloatArray(dp.size) { dp[it] * density } },
                edgePx = GLASS_EDGE_DP * density
            )
        }
        // Nebula: Show arrow, for a card on a row by its icon: not a static
        // one or a full-screen one. Its plate draws the arrow itself, as one
        // shape with the card (PointedDrawable; the glass does its own), so
        // the card's colour, blur, border and shadow run through it.
        FolderArrow.clear(binding.folderCard)
        val pointed = wantsArrow && mode != FolderMode.IMMERSIVE &&
            look.open != com.supernova.launcher.data.FolderOpen.STATIC
        if (pointed && glass == null) {
            (binding.folderCard.background?.mutate() as? GradientDrawable)?.let {
                binding.folderCard.background = com.supernova.launcher.ui.backdrop.PointedDrawable
                    .from(it, com.supernova.launcher.ui.theme.SurfaceId.FOLDER)
            }
        }
        // Nebula: Backdrop only wraps a plain shape, so it leaves Glass alone.
        com.supernova.launcher.ui.backdrop.Backdrop
            .apply(binding.folderCard, com.supernova.launcher.ui.theme.SurfaceId.FOLDER)
        // A folder's own blur (FolderOwnStyle); null puts the shared one back
        // on a card used before.
        (binding.folderCard.background as? com.supernova.launcher.ui.backdrop.BackdropDrawable)
            ?.strength = FolderOwnStyle.blur(look)
        com.supernova.launcher.ui.theme.SurfaceBorder.apply(
            binding.folderCard, outline, context.resources.displayMetrics.density
        )
        // The title row reads on the card's own color: a fixed hint was white
        // on the light theme's white card. The hint only shows while the name
        // is being edited, as a cleared name shows nothing (#426). It is
        // clear the rest of the time, not gone, so the row keeps its height
        // and a screen reader still has words for the field.
        val text = textColor ?: context.getColor(com.supernova.launcher.R.color.textPrimary)
        binding.folderTitle.setTextColor(text)
        binding.folderTitle.setHintTextColor(
            android.content.res.ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_focused), intArrayOf()),
                intArrayOf(
                    androidx.core.graphics.ColorUtils.setAlphaComponent(text, HINT_ALPHA),
                    android.graphics.Color.TRANSPARENT
                )
            )
        )
        binding.folderCount.setTextColor(androidx.core.graphics.ColorUtils.setAlphaComponent(text, COUNT_ALPHA))
        binding.folderEditButton.imageTintList = android.content.res.ColorStateList.valueOf(text)
        binding.folderAction.setTextColor(text)
        binding.folderTitle.visibility = if (showTitle) View.VISIBLE else View.GONE
        if (!titleEditable) {
            binding.folderTitle.apply {
                isFocusable = false
                isFocusableInTouchMode = false
                isLongClickable = false
                isCursorVisible = false
                keyListener = null
            }
        }

        // Nebula: the name row as it will be, before the grid is sized: it
        // takes its room from the apps (gridRoom).
        if (actionLabel != null && onAction != null && showTitle) {
            binding.folderAction.text = actionLabel
            binding.folderAction.visibility = View.VISIBLE
            binding.folderAction.setOnClickListener { onAction(it) }
        }

        if (onMenu != null && showTitle) {
            binding.folderEditButton.visibility = View.VISIBLE
            binding.folderEditButton.setOnClickListener { onMenu(it) }
        }
        placeName(binding, namePlace)

        val immersive = mode == FolderMode.IMMERSIVE
        val metrics = context.resources.displayMetrics
        // A folder's own columns over the setting's.
        val columns = columnsFor(context, members.size, look.columns ?: columnsOverride, immersive, adapter.iconScale)

        // Cells are wide enough for a typical label at 12sp, and the grid
        // width is fixed so GridLayoutManager centres each tile in its span
        // instead of packing wrap_content tiles against the left edge.
        val gridWidth = gridWidthPx(context, columns, adapter.iconScale, cellPadH, cardH)
        // Before any tile is measured: a tile sizes its icon to the cell, and
        // measured at another folder's width (or none) a row came out taller
        // than the card's, so a folder's own Rows showed a sliver of one more.
        adapter.cellWidthPx = gridWidth / columns
        // Window folders cap at ~60% of the screen so long folders scroll;
        // immersive gets most of the height. Over the dock, no more than
        // the room above it (less the title row and the card's padding,
        // estimated: the card isn't measured yet).
        val screenTop = IntArray(2).also(anchor.rootView::getLocationOnScreen)[1]
        // An immersive card covers the dock too, so it has none to keep above.
        val dockTop = keepAboveScreenY.takeUnless { fill }
        val roomAboveDock = dockTop?.let { y ->
            y - screenTop - context.dp(STATUS_ROOM_DP) - context.dp(DOCK_GAP_DP) - 2 * context.dp(CARD_MARGIN_DP) -
                context.dp(if (showTitle) CARD_CHROME_DP else CARD_PADDING_DP)
        }
        // A folder's own rows: no more shown than that, the rest scrolled to.
        // One row is less than the least grid, which is for want of room.
        val ownRows = look.rows?.let { it * measureCellHeight(adapter, members, gridWidth / columns) }
        // A full-screen card centres between the bars and, over the dock,
        // above it.
        val dockClearance = dockTop?.let { y ->
            screenTop + anchor.rootView.height - y + context.dp(DOCK_GAP_DP)
        } ?: 0
        // Nebula: the room measured: with 72% of the screen alone, a card that
        // fills one on its side cut off its last labels and the dots.
        val room = gridRoom(binding, anchor, immersive, fill, dockClearance)
        val upright = metrics.widthPixels <= metrics.heightPixels
        // Nebula: strip: what stands between the apps and the name (dots).
        fun maxGridHeight(strip: Int = 0) = gridHeight(
            (metrics.heightPixels * if (immersive) 0.72f else 0.6f).toInt(),
            room - strip, roomAboveDock?.minus(strip), upright
        ).coerceAtLeast(context.dp(MIN_GRID_DP)).coerceAtMost(ownRows ?: Int.MAX_VALUE)

        var closing = false
        // Nebula: what of the card follows how many apps it holds.
        var onCountChanged: (Int) -> Unit = {}
        when (scroll) {
            FolderScroll.VERTICAL -> {
                binding.folderGrid.layoutManager = GridLayoutManager(context, columns)
                // Content-sized up to the cap, scrolling beyond it.
                binding.folderGrid.maxHeight = maxGridHeight()
                binding.folderGrid.layoutParams = binding.folderGrid.layoutParams.apply {
                    width = gridWidth
                }
            }
            FolderScroll.HORIZONTAL -> {
                val cellHeight = measureCellHeight(adapter, members, gridWidth / columns)
                val most = maxGridHeight() / cellHeight
                val mostOverDots = maxGridHeight(dots.heightPx) / cellHeight
                // Pages filled row by row, the order the preview reads.
                val grid = PagedGridLayoutManager(columns, pagedRows(members.size, columns, most, mostOverDots))
                binding.folderGrid.layoutManager = grid
                // Fixed viewport so paging has a page to snap to.
                binding.folderGrid.layoutParams = binding.folderGrid.layoutParams.apply {
                    width = gridWidth
                    height = grid.rows * cellHeight
                }
                dots.show(pagesOf(members.size, grid.perPage))
                // Nebula: a height as fixed kept an empty row under the apps
                // once some were taken out; a grid that scrolls up and down
                // sizes itself.
                onCountChanged = { count ->
                    grid.rows = pagedRows(count, columns, most, mostOverDots)
                    binding.folderGrid.updateLayoutParams { height = grid.rows * cellHeight }
                    dots.show(pagesOf(count, grid.perPage))
                }
                attachColumnPaging(binding.folderGrid, gridWidth, smooth = animate) { page, pages ->
                    if (!closing && binding.root.hasWindowFocus()) {
                        val description = context.getString(R.string.page_desc, page + 1, pages)
                        binding.root.announceForAccessibility(description)
                    }
                }
            }
        }
        // A screen reader says it as the card shows, and its page as that
        // changes (#605). Set once its window has focus: set any sooner, the
        // window was not yet the screen reader's, the card never appeared to
        // it, and the window's own title ("Popup Window") was said instead.
        // A card used before still has its last one. The pages are counted
        // before the grid has laid out.
        // Nebula: said by the window's root, as the card is no stop for a
        // screen reader (below). One that Back opens again (place) can be on
        // another page than its first, so it says none.
        val perPage = (binding.folderGrid.layoutManager as? PagedGridLayoutManager)?.perPage ?: members.size
        val pages = if (place == null) pagesOf(members.size, perPage) else 1
        binding.root.accessibilityPaneTitle = null
        val nameOnFocus = object : ViewTreeObserver.OnWindowFocusChangeListener {
            override fun onWindowFocusChanged(hasFocus: Boolean) {
                if (!hasFocus) return
                binding.root.viewTreeObserver.removeOnWindowFocusChangeListener(this)
                binding.root.accessibilityPaneTitle = context.folderOpenedPaneTitle(title, pages)
            }
        }
        binding.root.viewTreeObserver.addOnWindowFocusChangeListener(nameOnFocus)

        if (!shadow || glass != null) binding.folderCard.elevation = 0f

        binding.folderGrid.adapter = adapter
        adapter.submit(members)
        place.also { place = null }?.putBack(binding.folderGrid.layoutManager)
        adapter.registerAdapterDataObserver(
            object : androidx.recyclerview.widget.RecyclerView.AdapterDataObserver() {
                override fun onChanged() = onCountChanged(adapter.itemCount)
            }
        )
        if (showTitle && showCount) {
            // Kept to the folder's contents as apps leave or are added.
            fun showCount() {
                binding.folderCount.text = com.supernova.launcher.AppFormat.number(context, adapter.itemCount)
            }
            binding.folderCount.visibility = View.VISIBLE
            showCount()
            adapter.registerAdapterDataObserver(
                object : androidx.recyclerview.widget.RecyclerView.AdapterDataObserver() {
                    override fun onChanged() = showCount()
                }
            )
        }

        val popup = FolderWindow(
            binding.root, onBack.also { onBack = null }, announceClose = titleEditable
        ).apply {
            setBackgroundDrawable(ColorDrawable(0))
            elevation = 16f
            isOutsideTouchable = true
            // Both ways are animated in-view below, the close as the
            // window's exit transition. 0, not the -1 default, keeps the
            // system's own popup animation out of it.
            animationStyle = 0
            // Below Android 11 a resizing window is what reports the keyboard
            // at all; the card is lifted clear of it below either way. From
            // 11 the keyboard arrives as an inset, so the window keeps its
            // size: resized, it squeezed a long full-screen card into the
            // space above the keyboard, centred on the middle of its grid.
            softInputMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
            } else {
                android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            }
        }

        // Under the glass, in a window of its own (FolderBlur); null where
        // there's no glass, no blur asked for, or the phone doesn't blur.
        val cornerPx = context.dp((corners?.min() ?: DEFAULT_WINDOW_RADIUS_DP.toFloat()).coerceAtLeast(0f))
        val pointer = if (pointed) FolderArrow.on(binding.folderCard, cornerPx.toInt()) else null
        val blurAsked = if (glass != null && WindowBlur.isSupported(context)) blurPercent else 0
        val blur = if (blurAsked > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            FolderBlur(context, blurPercent, cornerPx)
        } else {
            null
        }
        // The root always fills the window so the card can expand from the
        // icon underneath it; the scrim stays transparent and takes the taps
        // outside the card (a full-screen card's runs under the bars).
        // Nebula: the shade and blur behind are a window under it for a
        // window card and a full-screen one alike (FolderBehind), so both
        // look the same and fade the same; it fills the screen, bars too.
        // behindDim comes resolved (FolderBehind.dimOf); DIM_AUTO, the
        // default, reads as none.
        binding.folderScrim.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        val behind = behindCards.next(FolderBehind.strengthOf(context, behindDim, behindBlur))
        binding.folderCard.layoutParams = FrameLayout.LayoutParams(
            if (immersive) ViewGroup.LayoutParams.MATCH_PARENT else ViewGroup.LayoutParams.WRAP_CONTENT,
            if (fill) ViewGroup.LayoutParams.MATCH_PARENT else ViewGroup.LayoutParams.WRAP_CONTENT,
            if (immersive) Gravity.CENTER else Gravity.TOP or Gravity.START
        ).apply {
            if (immersive && !fill) context.dp(FULL_MARGIN_DP).let { setMargins(it, it, it, it) }
        }
        // A card as tall as the screen holds its grid and name together from
        // the edge it grows from (its middle unless set); the grid's weight
        // would stretch it and push the name to the foot. The card and frame
        // are reused, so both are set every time.
        binding.folderCard.gravity = if (fill) gravityOf(look.growEdge) else Gravity.NO_GRAVITY
        (binding.folderGridFrame.layoutParams as android.widget.LinearLayout.LayoutParams).weight = if (fill) 0f else 1f
        // The card swallows taps; only true outside taps reach the scrim.
        // Nebula: neither is a stop for a screen reader, which read both as
        // buttons with no name.
        binding.folderCard.isClickable = true
        binding.folderCard.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        SpokenRole.outside(binding.folderScrim)

        // Where the card rests once positioned: over its icon in WINDOW mode,
        // centred in IMMERSIVE.
        var restingY = 0f

        // Out of the folder icon and back into it, set once the card is laid
        // out. Closed before that, there is nothing to see go.
        var reveal: FolderOpening? = null

        // The blur onto the card as it is drawn now: its outline's box, through
        // its scale and move, on screen. Out of its icon and back into it,
        // the outline is the reveal's.
        val outline = android.graphics.Outline()
        val box = android.graphics.Rect()
        val onScreen = android.graphics.RectF()
        fun coverBlur() {
            val card = binding.folderCard
            if (blur == null || !card.isLaidOut) return
            outline.setEmpty()
            card.outlineProvider?.getOutline(card, outline)
            if (!outline.getRect(box)) box.set(0, 0, card.width, card.height)
            // Scale and move only, so the box maps to a box.
            onScreen.set(box)
            card.matrix.mapRect(onScreen)
            val rootAt = IntArray(2).also(binding.root::getLocationOnScreen)
            onScreen.offset(rootAt[0] + card.left.toFloat(), rootAt[1] + card.top.toFloat())
            blur.cover(onScreen)
        }
        fun closeMs() = (reveal?.closeMs ?: FolderReveal.CLOSE_MS) * speed
        fun collapse(): Animator {
            binding.root.animate().cancel()
            binding.folderCard.animate().cancel()
            val closeMs = closeMs().toLong()
            // The card keeps its color most of the way, so it is seen to go
            // back into the icon, and fades as it gets there.
            val fade = ObjectAnimator.ofFloat(binding.root, View.ALPHA, 0f).apply {
                startDelay = (closeMs * FADE_AFTER).toLong()
                duration = closeMs - startDelay
            }
            return AnimatorSet().apply {
                reveal?.let { playTogether(it.close(closeMs), fade) } ?: play(fade)
            }
        }
        if (animate) popup.exitTransition = PopupExit(anchor, ::collapse)
        fun close() = popup.dismiss(animate = true)
        binding.folderScrim.setOnClickListener { close() }
        // An immersive card leaves no scrim to tap: its own empty space closes
        // it. The card is reused, so any other is given none back.
        binding.folderCard.setOnClickListener(if (fill) View.OnClickListener { close() } else null)
        // Nebula: and the cells left empty beside the last icons, whose taps
        // the grid takes from the card.
        if (fill) binding.folderGrid.addOnItemTouchListener(EmptyTaps(binding.folderGrid) { close() })

        // Renaming in the title brings up the keyboard, which covered a card
        // opened low on the screen, title and all. While it is up the card
        // rises until its title row clears it, as a panned window would, and
        // it settles back when the keyboard goes.
        var imeBottom = 0
        fun clearKeyboard() {
            val card = binding.folderCard
            if (!card.isLaidOut || closing || reveal?.isRunning == true) return
            val keyboardTop = binding.root.height - imeBottom
            // An immersive card is the screen: its name row is what must clear.
            // Nebula: so is one with the name at its head, which a rise by the
            // whole card could take off the screen's top.
            val contentBottom = if (fill || namePlace.top) binding.folderTitleRow.bottom else card.height
            val cardBottom = card.top + restingY + contentBottom + context.dp(KEYBOARD_GAP_DP)
            val target = restingY - (cardBottom - keyboardTop).coerceAtLeast(0f)
            if (card.translationY == target) return
            if (animate) {
                card.animate().translationY(target)
                    .setDuration((LIFT_MS * speed).toLong()).setInterpolator(Motion.MOVE)
                    .setUpdateListener { coverBlur() }
                    // Once more at rest, so the blur fills the card again.
                    .withEndAction { coverBlur() }.start()
            } else {
                card.translationY = target
                coverBlur()
            }
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { root, insets ->
            imeBottom = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            if (immersive) {
                // The scrim runs behind the bars (layOutBehindBars); the card
                // centres in what is left between them. An immersive card
                // runs behind them too, its contents kept clear of them.
                val bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
                )
                if (fill) {
                    root.setPadding(0, 0, 0, 0)
                    binding.folderCard.setPadding(
                        bars.left, bars.top, bars.right, bars.bottom + context.dp(spacing.cardPadBottom)
                    )
                } else {
                    root.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, dockClearance))
                }
            }
            clearKeyboard()
            insets
        }
        // A window the keyboard resized (below Android 11) reports no
        // overlap, only a shorter root.
        binding.root.addOnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
            if (bottom - top != oldBottom - oldTop) clearKeyboard()
        }

        popup.setOnDismissListener {
            closing = true
            pointer?.hide()
            // Gone before the card is far from where it opened.
            blur?.fadeOut(if (animate) (closeMs() * BLUR_OUT).toLong() else 0L)
            behind?.fadeOut(if (animate) closeMs().toLong() else 0L)
            // Touches elsewhere still reach the window while it collapses,
            // as outside ones; they are no business of a closed card's.
            popup.setTouchInterceptor(null)
            val newName = binding.folderTitle.text?.toString().orEmpty()
            // Blank too: the caller's onRename decides whether its name can
            // be cleared.
            if (newName != title) onRename(newName)
            onDismiss?.invoke()
        }

        // Start invisible either way: WINDOW mode can only be positioned once
        // the card has a measured size, and showing it centred for one frame
        // before that would flash.
        binding.root.alpha = 0f

        // The icon's box in the window, taken as the card first opens: the
        // icon stays where it is under the card, but may have been drawn
        // again elsewhere by the time the card resizes.
        var iconBox: FolderPlacement.Box? = null
        // Open and at rest: from here a resize moves the card.
        var settled = false
        // A window card's left and resting top: on the row above or below
        // its icon, or where the folder's own Edit puts it
        // (FolderPlacement). Positioned via translation - a margin change
        // here would need a second layout pass, and requestLayout from
        // inside a layout listener is unreliable.
        fun place(card: View) {
            val rootAt = IntArray(2).also(binding.root::getLocationOnScreen)
            // Wide enough for the card's own shadow to fade out inside
            // the window rather than being cut off against its edge; a
            // material shadow reaches about twice the card's elevation.
            val margin = context.dp(CARD_MARGIN_DP)
            // Its foot stays above the dock, when there is one.
            val floor = keepAboveScreenY?.let { y -> y - rootAt[1] - context.dp(DOCK_GAP_DP) }
                ?: (binding.root.height - margin)
            val room = FolderPlacement.Room(
                binding.root.width, binding.root.height, margin, context.dp(ICON_GAP_DP), floor
            )
            val icon = iconBox ?: IntArray(2).also(anchor::getLocationOnScreen).let { anchorAt ->
                FolderPlacement.Box(anchorAt[0] - rootAt[0], anchorAt[1] - rootAt[1], anchor.width, anchor.height)
            }.also { iconBox = it }
            pointer?.icon = icon
            val open = look.open?.takeUnless { it == com.supernova.launcher.data.FolderOpen.FULL_SCREEN }
                ?: com.supernova.launcher.data.FolderOpen.WINDOW
            val (left, top) = FolderPlacement.place(
                open, look, room, FolderPlacement.Card(card.width, card.height), icon
            )
            card.translationX = left.toFloat()
            restingY = top.toFloat()
            pointer?.restingY = restingY
        }

        fun startExpand() {
            if (!animate) {
                settled = true
                binding.root.alpha = 1f
                pointer?.show(0L)
                coverBlur()
                blur?.fadeIn(0L, 0L)
                behind?.fadeIn(0L)
                return
            }
            val opening = motion.opening(binding, adapter, anchor, cornerPx)
            opening.onFrame = ::coverBlur
            // As the card comes to its shape, not after the spring has
            // settled: that long after the card it came as a flicker.
            opening.onShaped = { pointer?.show((SCRIM_MS * speed).toLong(), settling = true) }
            reveal = opening
            opening.prepare()
            // With its first frame, as the menus do: a new window takes a few
            // to come up, and most of the opening was over before it showed.
            binding.root.doOnPreDraw {
                if (closing) return@doOnPreDraw
                binding.root.animate().alpha(1f).setInterpolator(Motion.OUT)
                    .setDuration((SCRIM_MS * speed).toLong()).start()
                val openMs = (opening.openMs * speed).toLong()
                behind?.fadeIn(openMs)
                opening.open(openMs) {
                    settled = true
                    pointer?.rested()
                    // Resized while it opened: where it rests now.
                    if (!immersive) place(binding.folderCard)
                    coverBlur()
                    clearKeyboard()
                }
                // As the card's contents come in: by then it is a card, not
                // its icon's round tile.
                blur?.fadeIn((openMs * BLUR_IN_FROM).toLong(), (openMs * BLUR_IN_FOR).toLong())
            }
        }

        binding.folderCard.doOnLayout { card ->
            if (!immersive) {
                place(card)
                card.translationY = restingY
            }
            startExpand()
        }
        // It follows the card when the card resizes (apps taken out) or the
        // window moves (a full-screen card going under the bars).
        binding.folderCard.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> coverBlur() }
        // A window card that resizes once open (apps taken out or come in)
        // rests again for its new size, moving there as it does for the
        // keyboard: it kept its first top, so a card above its icon left a
        // gap over it, or ran into the dock as it grew.
        binding.folderCard.addOnLayoutChangeListener { card, _, top, _, bottom, _, oldTop, _, oldBottom ->
            val resized = bottom - top != oldBottom - oldTop && oldBottom > oldTop
            val atRest = settled && !closing && reveal?.isRunning != true
            if (!immersive && resized && atRest) {
                place(card)
                clearKeyboard()
            }
        }
        if (blur != null || behind != null) {
            binding.root.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) = Unit

                // However the card's window goes, the windows under it go too.
                override fun onViewDetachedFromWindow(v: View) {
                    v.removeOnAttachStateChangeListener(this)
                    blur?.dismiss()
                    behind?.dismiss()
                }
            })
        }

        if (immersive) layOutInScreen(popup, binding.root)
        // Nebula: the card blurs what it opens over (the drawer and its dim,
        // the icons), taken before it is up so the picture is without it.
        (binding.folderCard.background as? com.supernova.launcher.ui.backdrop.BackdropDrawable)?.let {
            com.supernova.launcher.ui.backdrop.BehindSurface.blurInto(
                listOf(it), anchor, context as? android.app.Activity
            )
        }
        // What lies behind first, then the glass's blur, so the card's
        // window lies over both.
        try {
            behind?.show()
            blur?.show()
            popup.showAtLocation(anchor, Gravity.CENTER, 0, 0)
        } catch (e: WindowManager.BadTokenException) {
            behind?.dismiss()
            blur?.dismiss()
            throw e
        }
        if (immersive) layOutBehindBars(binding.root)
        return popup
    }

    private fun gravityOf(edge: com.supernova.launcher.data.FolderGrow): Int = when (edge) {
        com.supernova.launcher.data.FolderGrow.TOP -> Gravity.TOP
        com.supernova.launcher.data.FolderGrow.CENTER -> Gravity.CENTER_VERTICAL
        com.supernova.launcher.data.FolderGrow.BOTTOM -> Gravity.BOTTOM
    }

    // The name row at the card's foot or its head, the name on the side
    // picked (FolderNamePlace). At the head the card's top margin is over the
    // name, and the grid keeps a gap under it that a corner badge can draw
    // into. Large title is large and bold as a settings page's title is
    // (activity_settings.xml), with room above it as that title has. The card
    // is reused, so all of it is set every time.
    private fun placeName(binding: com.supernova.launcher.databinding.PopupFolderBinding, place: FolderNamePlace) {
        val card = binding.folderCard
        val row = binding.folderTitleRow
        val at = if (place.top) 0 else card.childCount - 1
        if (card.indexOfChild(row) != at) {
            card.removeView(row)
            card.addView(row, at)
        }
        row.side = place.side
        val res = context.resources
        val edge = context.dp(spacing.cardPadV)
        val gap = res.getDimensionPixelSize(R.dimen.space_sm)
        binding.folderTitle.textSizeOf(if (place.large) R.dimen.text_display else R.dimen.text_body)
        (row.layoutParams as ViewGroup.MarginLayoutParams).apply {
            topMargin = when {
                place.large -> res.getDimensionPixelSize(R.dimen.space_xl)
                place.top -> edge
                else -> 0
            }
            bottomMargin = if (place.large) gap else 0
        }
        binding.folderGridFrame.updatePadding(top = if (place.top && !place.large) gap else edge)
    }

    // Nebula: the room for the apps on the card: the window between its bars
    // and above the dock (dockClearance), less the margin the card keeps there
    // (the insets listener's, or FolderPlacement's), and less what else stands
    // on the card, its own margins and the name row. The bars are the anchor's
    // window's: the card's has the same, and has not been told of them yet.
    private fun gridRoom(
        binding: com.supernova.launcher.databinding.PopupFolderBinding,
        anchor: View,
        immersive: Boolean,
        fill: Boolean,
        dockClearance: Int
    ): Int {
        val bars = ViewCompat.getRootWindowInsets(anchor)?.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        ) ?: androidx.core.graphics.Insets.NONE
        val margin = context.dp(if (immersive) FULL_MARGIN_DP else CARD_MARGIN_DP)
        val outside = when {
            fill -> bars.top + bars.bottom
            immersive -> bars.top + maxOf(bars.bottom, dockClearance) + 2 * margin
            else -> bars.top + margin + maxOf(bars.bottom + margin, dockClearance)
        }
        val row = binding.folderTitleRow
        row.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        val rowMargins = row.layoutParams as ViewGroup.MarginLayoutParams
        val onCard = binding.folderCard.paddingBottom + binding.folderGridFrame.paddingTop +
            row.measuredHeight + rowMargins.topMargin + rowMargins.bottomMargin
        return anchor.rootView.height - outside - onCard
    }

    // A popup window fits inside the system bars by default, so the
    // full-screen scrim stopped at them and transparent bars showed the
    // undimmed wallpaper as two bright bands (#256). These let the window
    // run under the bars; the insets listener pads the card back clear.
    @Suppress("DEPRECATION")
    private fun layOutInScreen(popup: PopupWindow, root: View) {
        popup.isClippingEnabled = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) popup.setIsLaidOutInScreen(true)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            // Before insets types, the layout flags are what reach the nav bar.
            root.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        }
    }

    // From Android 11 the window's own fit-insets types decide, and
    // PopupWindow has no setter for them: clear them on the shown window's
    // params, which PopupWindow.update() edits in place and so keeps.
    private fun layOutBehindBars(root: View) {
        val decor = root.rootView
        val params = decor.layoutParams as? WindowManager.LayoutParams ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            params.setFitInsetsTypes(0)
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else {
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        context.getSystemService(WindowManager::class.java)?.updateViewLayout(decor, params)
    }


    // Real height of one member tile at the cell width, from a probe holder
    // bound off-screen with the longest label (the one most likely to wrap)
    // and its icon box sized as every member's is. Horizontal paging needs
    // it to size a viewport of whole rows.
    private fun measureCellHeight(adapter: FolderMemberAdapter, members: List<LauncherItem>, cellWidth: Int): Int {
        val sample = members.maxByOrNull { it.shownLabel.length } ?: return context.dp(72)
        adapter.submit(listOf(sample))
        val holder = adapter.createViewHolder(FrameLayout(context), 0)
        adapter.bindViewHolder(holder, 0)
        holder.itemView.measure(
            View.MeasureSpec.makeMeasureSpec(cellWidth, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        return holder.itemView.measuredHeight.coerceAtLeast(1)
    }

    companion object {
        // The window's corners while the style config sets none, as round as
        // the Window corner radius slider goes; bg_folder's too.
        const val DEFAULT_WINDOW_RADIUS_DP = 32
        private const val CORNERS = 4
        // Between a dock folder's card and its icon.
        private const val ICON_GAP_DP = 8
        // The glass rim, about the search bar's.
        const val GLASS_EDGE_DP = 1.25f
        private const val HINT_ALPHA = 0x80
        private const val COUNT_ALPHA = 0xB3

        // A member's icon box grows with the folder's icon size
        // (FolderMemberAdapter), so its cell grows with it, as the drawer's
        // automatic cell does; a smaller icon keeps the base cell for its
        // label.
        private fun cellWidthPx(context: Context, iconScale: Float): Int =
            (context.dp(CELL_WIDTH_DP) * iconScale.coerceAtLeast(1f)).toInt()

        // The member grid's width: a cell per column, as wide as the icon
        // size needs plus Nebula's folder padding on both its sides, held
        // inside the screen with the card's own padding (cardPadPx, per
        // side) round it: without that a wide folder's card ran past the
        // screen's right edge, or sat off-centre. The settings preview draws
        // its window at this width too.
        fun gridWidthPx(context: Context, columns: Int, iconScale: Float, cellPadPx: Int = 0, cardPadPx: Int = 0): Int =
            min(
                columns * (cellWidthPx(context, iconScale) + 2 * cellPadPx),
                context.resources.displayMetrics.widthPixels - context.dp(48) - 2 * cardPadPx
            )

        // Nebula's folder padding is room around each member's icon, not
        // inside the card's edge: half on each side of a tile, so the padding
        // set is the gap between two neighbours. In px, per side. Below 0 it
        // narrows the cells, drawing the icons closer (gridWidthPx); a tile's
        // own padding stops at 0 (tilePadPx).
        fun cellPadPx(context: Context, paddingDp: Int): Int = context.dp(paddingDp) / 2

        // A tile's padding: its base plus the folder padding, never below 0.
        fun tilePadPx(base: Int, cellPadPx: Int): Int = (base + cellPadPx).coerceAtLeast(0)

        // The narrowest a member's cell gets on Auto; a Folder widget's too.
        fun narrowestCellPx(context: Context, iconScale: Float): Int =
            (context.dp(MIN_CELL_WIDTH_DP) * iconScale.coerceAtLeast(1f)).toInt()

        // How many columns a folder of `count` apps opens with. The preview
        // asks too, to show the window's top-left corner.
        fun columnsFor(context: Context, count: Int, columnsOverride: Int, immersive: Boolean, iconScale: Float): Int {
            if (columnsOverride > 0) return columnsOverride
            val metrics = context.resources.displayMetrics
            val fits = (metrics.widthPixels - context.dp(48)) / narrowestCellPx(context, iconScale)
            val portraitColumns = if (immersive) 4 else autoColumns(count, fits)
            // Landscape has width to spare and very little height: the same
            // column count there makes a tall card that has to scroll before
            // it has shown four apps, so the members lay out wider instead.
            // Capped by what the window can actually hold, and never wider
            // than the folder has members to fill.
            return if (metrics.widthPixels <= metrics.heightPixels) {
                portraitColumns
            } else {
                val fitsWidth = ((metrics.widthPixels - context.dp(48)) / cellWidthPx(context, iconScale))
                    .coerceAtLeast(2)
                (portraitColumns + LANDSCAPE_EXTRA_COLUMNS)
                    .coerceAtMost(fitsWidth)
                    .coerceAtMost(count.coerceAtLeast(2))
            }
        }

        // Auto: the squarest grid for the folder's size, as the reference
        // launcher's folders open (#517): 4 apps 2x2, 9 apps 3x3, 12 apps
        // 4x3, 25 apps 5x5. Past what the screen fits, as many as fit.
        fun autoColumns(count: Int, fits: Int): Int =
            ceil(sqrt(count.toDouble())).toInt().coerceAtLeast(2).coerceAtMost(fits.coerceAtLeast(MIN_AUTO_COLUMNS))

        // Nebula: how tall the apps may stand: share of the screen, and no more
        // than the room there is (gridRoom). estimate: the room above the dock
        // by a guess on the low side (roomAboveDock), null without a dock.
        // Upright it holds as well, so a long folder keeps the rows it always
        // had; on its side it would leave out a row that fits.
        fun gridHeight(share: Int, room: Int, estimate: Int?, upright: Boolean): Int =
            minOf(share, room, estimate?.takeIf { upright } ?: Int.MAX_VALUE)

        // Nebula: the rows a folder that turns pages shows: as many as its apps
        // fill, up to the most there is room for, the rest on further pages.
        // Those have the page dots under them, which leave room for
        // mostOverDots.
        fun pagedRows(count: Int, columns: Int, most: Int, mostOverDots: Int): Int {
            val filled = ceil(count / columns.toFloat()).toInt().coerceAtLeast(1)
            return if (filled <= most.coerceAtLeast(1)) filled else mostOverDots.coerceAtLeast(1)
        }

        fun pagesOf(count: Int, perPage: Int): Int = ceil(count / perPage.coerceAtLeast(1).toFloat()).toInt()

        // Member tile width at the base icon size: the 48dp icon plus room
        // for a one-line 12sp label.
        private const val CELL_WIDTH_DP = 76

        // The narrowest cell Auto packs a big folder into, its label
        // shortened to fit; gridWidthPx narrows the cells to the screen.
        private const val MIN_CELL_WIDTH_DP = 64

        // Auto's columns on the narrowest screen, as before #517.
        private const val MIN_AUTO_COLUMNS = 4

        // Columns a landscape folder gains over its portrait count, trading
        // the height it does not have for the width it does.
        private const val LANDSCAPE_EXTRA_COLUMNS = 2

        // The card takes over from its icon, and a full-screen card's
        // dimming comes in. The card's own motion is its FolderOpening's.
        private const val SCRIM_MS = 100L

        // How far into the close the card starts to fade.
        private const val FADE_AFTER = 0.45f

        // The blur follows the card all the way, so it can come in with the
        // card's contents, from 15% to 65% of the opening, and go over the
        // first 60% of the close, before the card fades.
        private const val BLUR_IN_FROM = 0.15f
        private const val BLUR_IN_FOR = 0.5f
        private const val BLUR_OUT = 0.6f

        private const val LIFT_MS = 200L

        // Room left between the card's title row and the keyboard's top.
        private const val KEYBOARD_GAP_DP = 12
        // A window card's distance from the screen's edges, wide enough for
        // its shadow to fade out inside the window.
        private const val CARD_MARGIN_DP = 20
        // A full-screen card's.
        private const val FULL_MARGIN_DP = 24
        // Between a card and the dock it stays above.
        private const val DOCK_GAP_DP = 8
        // Estimates for sizing the grid above the dock before the card is
        // measured: the status bar, the title row with the card's padding,
        // the padding alone, and the least grid left to scroll in.
        private const val STATUS_ROOM_DP = 48
        private const val CARD_CHROME_DP = 88
        private const val CARD_PADDING_DP = 32
        private const val MIN_GRID_DP = 96
    }
}
