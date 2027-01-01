package com.jwlei.nebula.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.PointF
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.view.children
import androidx.core.view.isEmpty
import androidx.core.view.isNotEmpty
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SettingEnumSerializer
import com.jwlei.nebula.ui.backdrop.Backdrop
import com.jwlei.nebula.ui.backdrop.CastShadow
import com.jwlei.nebula.ui.theme.ResolvedSurface
import com.jwlei.nebula.ui.theme.ShadowCast
import com.jwlei.nebula.ui.theme.SurfaceShadows
import com.jwlei.nebula.widget.WidgetShadow
import android.os.Build

// The visible card stays between the system bars. Only its shadow gutter
// can extend beyond those bounds (#647).
internal class PopupMenuBounds(windowHeight: Int, insetTop: Int, insetBottom: Int, edge: Int, pad: Int) {
    private val top = insetTop + edge
    val bottom = windowHeight - insetBottom
    val maxWindowHeight = minOf(windowHeight, (bottom - top).coerceAtLeast(0) + 2 * pad)

    fun cardTop(preferred: Int, height: Int): Int =
        preferred.coerceIn(top, maxOf(top, bottom - height))
}

// The optional extra rows an item popup can carry, configured per surface by
// the popupItemsHome / popupItemsDrawer prefs.
enum class PopupExtraRow {
    HIDE,
    UNINSTALL,
    PLAY_STORE,
    CLOSE_APP,
    RELAUNCH,
    SAVE_APK,

    // The drawer menu's tick list of drawer tabs and folders (#533).
    DRAWER_GROUPS,

    // Nebula: the app's own shortcuts, and Make private (LaterPopupRows).
    SHORTCUTS,
    LOCK,

    // Nebula: Pin to favorites, on an app outside that row (TopRowMenu).
    FAVORITES_ROW,

    // Nebula: what waits in the app's notifications, and Lock drawer in the
    // drawer's own menus: a tab's and the search bar's (#42).
    NOTIFICATIONS,
    DRAWER_LOCK,

    // Nebula: rows that were always there, and one of its own, ShareApp.
    // Widgets is the app's own, in a picker.
    APP_INFO,
    REMOVE,
    RESIZE,
    WIDGETS,
    SHARE;

    companion object {
        fun fromName(name: String): PopupExtraRow? =
            entries.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }
    }
}

// Codec for the popupItems* prefs: "" = surface defaults (today's behavior),
// "NONE" = explicitly nothing, else comma-joined PopupExtraRow names. The
// NONE token exists because "" already means "defaults", so an all-unchecked
// selection needs its own spelling.
object PopupRows {
    const val NONE_TOKEN = "NONE"

    // Nebula: what only an icon on the home screen, in the dock or in a folder
    // of theirs has.
    private val homeOnly = setOf(PopupExtraRow.WIDGETS, PopupExtraRow.RESIZE, PopupExtraRow.REMOVE)

    // What only the drawer has: HIDE makes no sense on the workspace, which has
    // Remove. Nebula: Drawer lock is in its tabs' and search bar's menus.
    private val drawerOnly = setOf(
        PopupExtraRow.FAVORITES_ROW, PopupExtraRow.DRAWER_GROUPS, PopupExtraRow.HIDE, PopupExtraRow.LOCK,
        PopupExtraRow.DRAWER_LOCK
    )

    // Nebula: in the menu's own order (MenuItemOrder). UNINSTALL can be ticked
    // for home too, beside its Remove; off there until it is (homeDefaults).
    val homeChoices: List<PopupExtraRow> = MenuItemOrder.ticked - drawerOnly
    val drawerChoices: List<PopupExtraRow> = MenuItemOrder.ticked - homeOnly + PopupExtraRow.DRAWER_LOCK

    // Nebula: the rows that work on this Android. From 14 on it ends no other
    // app's processes, so Close app would do nothing and Relaunch be a plain
    // tap: neither is shown, though a list that names them keeps them (a backup
    // may go to an older phone). App info leads to Force stop there.
    fun offered(rows: Collection<PopupExtraRow>, sdk: Int = Build.VERSION.SDK_INT): List<PopupExtraRow> =
        rows.filter { it !in endOtherApps || sdk < Build.VERSION_CODES.UPSIDE_DOWN_CAKE }

    private val endOtherApps = setOf(PopupExtraRow.CLOSE_APP, PopupExtraRow.RELAUNCH)

    // Defaults reproduce the pre-phase-6 menus: the drawer had a Hide row,
    // the workspace menu had no extras but the app's shortcuts and notifications.
    // Nebula: with App info, Remove and Resize, which were always there.
    val homeDefaults: Set<PopupExtraRow> = setOf(
        PopupExtraRow.SHORTCUTS, PopupExtraRow.NOTIFICATIONS, PopupExtraRow.APP_INFO, PopupExtraRow.REMOVE,
        PopupExtraRow.RESIZE
    )
    // Uninstall was an unconditional row before it became configurable, so it
    // has to be in the defaults for the menu to look unchanged.
    val drawerDefaults: Set<PopupExtraRow> =
        setOf(
            PopupExtraRow.HIDE, PopupExtraRow.UNINSTALL, PopupExtraRow.SHORTCUTS, PopupExtraRow.LOCK,
            PopupExtraRow.FAVORITES_ROW, PopupExtraRow.NOTIFICATIONS, PopupExtraRow.DRAWER_LOCK,
            PopupExtraRow.APP_INFO
        )

    fun decode(stored: String, defaults: Set<PopupExtraRow>): Set<PopupExtraRow> {
        if (stored.isEmpty()) return defaults
        val tokens = stored.split(',').map { it.trim().uppercase() }
        return LaterPopupRows.read(tokens, tokens.mapNotNull(PopupExtraRow::fromName).toSet(), defaults)
    }

    fun encode(rows: Set<PopupExtraRow>): String {
        val named = PopupExtraRow.entries.filter { it in rows }.map { it.name }.ifEmpty { listOf(NONE_TOKEN) }
        return (named + LaterPopupRows.offTokens(rows)).joinToString(",")
    }

    // Nebula: how many of the optional items a home app's menu is set to have,
    // and a drawer app's.
    fun homeCount(prefs: LauncherPrefs, sdk: Int = Build.VERSION.SDK_INT): Int =
        offered(PopupMenus.of(prefs).home, sdk).size

    fun drawerCount(prefs: LauncherPrefs, sdk: Int = Build.VERSION.SDK_INT): Int =
        offered(PopupMenus.of(prefs).drawer, sdk).size
}

// The launcher's own item context menu: a PopupWindow styled by the resolved
// POPUP surface, with leading icons, an optional notification-preview block
// on top and an app-shortcut block below, both divider-separated.
//
// Contract parity with android.widget.PopupMenu (the drag interplay in
// LauncherActivity depends on it): rows run their action and dismiss, and the
// dismiss listener fires exactly once on any dismissal path.
// Long-press menu layout (popupStyle pref, C4). BLOCK is the classic single
// slab; PILLS floats every row as its own pill; ANDROID12 is the large-radius
// spaced look of the platform's 12-era menus. Nebula: CARD is as roomy, and
// as wide as the screen has room for (MenuCard).
@kotlinx.serialization.Serializable(with = PopupMenuStyle.Names::class)
enum class PopupMenuStyle {
    BLOCK,
    PILLS,
    ANDROID12,
    CARD;

    // "Visually group shortcuts" splits a group into tiles; pills are
    // one row each already, so there it has nothing to do.
    val canGroup: Boolean get() = this != PILLS

    // More room round the rows, and rounder corners.
    val roomy: Boolean get() = this == ANDROID12 || this == CARD

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<PopupMenuStyle>("PopupMenuStyle", entries, BLOCK)

    companion object {
        fun fromName(name: String): PopupMenuStyle = Names.parse(name)
    }
}

// Where an action goes among a menu's actions, whatever order they are
// added in: what takes the item away (Remove, Uninstall) always ends them,
// with App info right before it.
// Nebula: CONTEXT, apart from the others with the app's shortcuts (MenuZone):
// the rows the item has only for where it was held (a tab with the favorites
// row, the drawer's dock, the New tab, a folder), not for what it is.
enum class MenuPlace { CONTEXT, ACTION, APP_INFO, REMOVE }

private const val DIVIDER_MARGIN_DP = 6
private const val DIVIDER_INSET_DP = 14
// How much of the menu's width the rule under its CONTEXT rows takes.
private const val CONTEXT_RULE = 0.7f
private const val DIMMED_ALPHA = 0.38f
// The action icons: a 48dp touch target round a 20dp glyph, five a row.
private const val ACTION_ICON_DP = 48
private const val ACTION_ICON_PAD_DP = 14
// How far the shortcut card and tile groups sit in from the edge.
private const val GROUP_INSET_DP = 8
// The room over a card or tile group, and under one that ends the menu.
private const val SLAB_GAP_DP = 6
private const val SLAB_END_DP = 2
// The widest a row's label gets before it takes a second line.
private const val LABEL_DP = 220
private const val CARD_LABEL_DP = 320
private const val LABEL_SP = 14f
private const val SUB_LABEL_SP = 13f
// The room round a row of action icons.
private const val STRIP_SIDE_DP = 8
private const val STRIP_EDGE_DP = 2

class NebulaPopupMenu(
    private val context: Context,
    surface: ResolvedSurface,
    // Animations.factor; 0 and the menu neither grows in nor shrinks away.
    private val speed: Float = 1f,
    // popupCardBg pref: app-shortcut rows render inside a rounded inner card
    // instead of behind a divider.
    private val cardBackground: Boolean = false,
    private val style: PopupMenuStyle = PopupMenuStyle.BLOCK,
    // "Visually group shortcuts": the shortcut and notification groups
    // leave the menu's slab for tile groups of their own (newTileGroup).
    groupShortcuts: Boolean = false
) {

    // popupActionIcons: addRow's rows go into rows of icons instead. Set
    // before any row is added.
    var actionIcons: Boolean = false

    // Nebula: whether it lists its app's notifications, set where it opens.
    var notifies: Boolean = false

    // A settings preview's: each slab can draw the blur whatever the
    // popup's blur is now, and is handed over for the preview to set its
    // strength and place it on its stage. Null on the home screen, where a
    // slab blurs only while the popup's blur is on. Set before any row is
    // added; the one slab of Block and Android 12 is made already.
    var previewBlurs: ((com.jwlei.nebula.ui.backdrop.BackdropDrawable) -> Unit)? = null
        set(value) {
            field = value
            if (value != null) bubble?.let(::blurBehind)
        }

    internal val surfaceColor = surface.surface
    // Nebula: the menu's outline (SurfaceBorder), round the slab or each pill.
    private val outline = surface.outline
    private val grouped = groupShortcuts && style.canGroup

    private enum class Group { NOTIFICATION, MAIN, SHORTCUT }

    private val density = context.resources.displayMetrics.density
    internal val textColor = surface.text
    private val subTextColor = (0xB3 shl 24) or (surface.text and 0xFFFFFF)
    private val dividerColor = (0x33 shl 24) or (surface.text and 0xFFFFFF)

    private val content = MenuRows(context).apply {
        minimumWidth = context.dp(216)
        // Pills carry the surface per row; the container stays all but bare.
        val edge = context.dp(PopupRoom.edgeDp(style))
        setPadding(0, edge, 0, edge)
    }

    // Nebula: the padding set on the menu's page (PopupRoom), in place of
    // its style's. Set before the menu shows.
    var room: com.jwlei.nebula.ui.theme.SurfaceRoom? = null
        set(value) {
            field = value
            if (value != null) padContent()
        }

    // Menus stay short (<= ~12 rows) but notifications + shortcuts can push a
    // small screen past its height; the scroll container caps it.
    // BLOCK and ANDROID12 are one slab, so the lift belongs on the slab
    // (bubble) and the shadow follows its rounded outline. PILLS has no slab -
    // each row is its own floating pill - so those rows carry their own lift
    // instead, and a shadow here would draw a rectangle behind the gaps.
    // Nebula: it draws the hint that there are more rows itself (MenuScroller).
    private val scroller = MenuScroller(context, MenuHintPaint.Wear.of(surface, style, density), speed).apply {
        addView(
            content,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
    }

    // Nebula: the menu's shadow (SurfaceShadows.of), set before any row is
    // added: painted round the slab or each pill (CastShadow), which a pill's
    // parent then doesn't clip.
    var shadow: ShadowCast? = ShadowCast(WidgetShadow(), builtIn = true)
        set(value) {
            field = value
            bubble?.let(::lift)
            content.clipChildren = painted == null
            content.invalidate()
            padContent()
        }

    // Nebula: always painted, the one it has out of the box too. The
    // system's lift draws from the slab's outline, which has no alpha left
    // for a see-through colour or under a border in another alpha: the menu
    // then had no shadow at all while its switch said on.
    private val painted: SurfaceShadows.Painted?
        get() = shadow?.let { SurfaceShadows.painted(it.look, density, it.direction) }

    // Nebula: the menu's settings' Show arrow, set before show(). Off: the
    // slab has no arrow and takes no room for one.
    var arrow: Boolean = true

    // Nebula: the menu's settings' Position of app shortcuts and Divider, set
    // before show().
    var zone: MenuZone = MenuZone.TOP
    var zoneDivider: Boolean = true

    // Nebula: the menu's settings' Scroll hint, set before show(): how it
    // shows that it has more rows than fit, null for not at all.
    var hint: MenuHintLook? by scroller::look

    // Nebula: the slab round the rows, with its arrow to the menu's anchor.
    private val bubble: MenuBubble? = if (style == PopupMenuStyle.PILLS) null else {
        MenuBubble(scroller, surface, MenuBubble.cornerPx(style, density)).also(::lift)
    }

    // Nebula: how it opens; its look (Menu animation) is set before show().
    internal val entrance = MenuEntrance(content, scroller, bubble, style)

    // A transparent gutter for the shadow to fall into. The popup window is
    // sized to its content, so without this the window ends at the menu's edge
    // and clips the shadow away - which is what elevation on the window itself
    // has been doing all along.
    private val shadowRoom = android.widget.FrameLayout(context).apply {
        clipToPadding = false
        clipChildren = false
        setPadding(context.dp(SHADOW_PAD_DP), context.dp(SHADOW_PAD_DP), context.dp(SHADOW_PAD_DP), context.dp(SHADOW_PAD_DP))
        addView(
            bubble ?: scroller,
            android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )
    }

    // Shown non-focusable and non-touch-modal: item menus appear DURING the
    // long-press gesture, and a touch-modal window would take over the still
    // -down stream - killing the lazy drag start that move-to-drag
    // depends on. makeModal() upgrades the window once the finger lifts.
    private val popup = PopupWindow(
        shadowRoom,
        LinearLayout.LayoutParams.WRAP_CONTENT,
        LinearLayout.LayoutParams.WRAP_CONTENT,
        false
    ).apply {
        setBackgroundDrawable(ColorDrawable(0))
        isOutsideTouchable = true
        // Lets the window extend past the screen edge so the menu can sit
        // where it was asked to with its shadow gutter hanging off; otherwise
        // the system pushes an oversized window back inside and drags the menu
        // off its mark by the gutter's width.
        isClippingEnabled = false
        // FLAG_NOT_FOCUSABLE already implies not-touch-modal, so the
        // still-down gesture keeps streaming on Android 9 too; setTouchModal
        // (API 29+) just makes it explicit.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) isTouchModal = false
        setOnDismissListener {
            onDismiss?.invoke()
            returnFocus()
        }
    }

    // A screen reader that explores by touch (TalkBack): its long-press is a
    // double-tap and hold, or the Long press action with no finger down at
    // all, and either way the menu has to be a window it can move into the
    // moment it shows (#604).
    private val accessibility = context.getSystemService(AccessibilityManager::class.java)
    private val screenReader: Boolean
        get() = accessibility?.isEnabled == true && accessibility.isTouchExplorationEnabled

    // What the menu was opened from, for the screen reader's focus to go back
    // to when the menu closes without a row being chosen (back, or a tap
    // outside).
    private var anchorView: View? = null
    private var rowChosen = false
    private var onDismiss: (() -> Unit)? = null

    private fun returnFocus() {
        val anchor = anchorView ?: return
        anchorView = null
        if (rowChosen || !screenReader || !anchor.isAttachedToWindow) return
        MenuSpeech.focus(anchor)
    }

    // Whether the menu has been handed back to the user - finger up, no drag -
    // and should now behave like any other menu. The host reads it to decide
    // whether a touch landing outside belongs to the menu.
    var isModal: Boolean = false
        private set

    // The finger is up and no drag happened: behave like a normal menu again,
    // so back dismisses and an outside tap only closes it.
    //
    // Touch-modality cannot be turned back on here, though it reads as if it
    // can: PopupWindow.update() recomputes the window flags but never touches
    // FLAG_NOT_TOUCH_MODAL, so the window carries the value it was shown with
    // for life, and setTouchModal(true) now would silently do nothing. The
    // window therefore keeps letting outside touches through to the launcher,
    // and the host swallows them on this window's behalf.
    //
    // Which is why the window also stops watching for them itself: two owners
    // dismissing on the same tap is a race, and the tap that lost would fall
    // through and launch whatever it landed on.
    fun makeModal() {
        isModal = true
        popup.isFocusable = true
        popup.isOutsideTouchable = false
        popup.update()
    }

    val isShowing: Boolean get() = popup.isShowing

    private var lastGroup: Group? = null
    private var rowCount = 0

    val hasRows: Boolean get() = rowCount > 0

    fun setOnDismissListener(listener: (() -> Unit)?) {
        onDismiss = listener
    }

    // One "Title — text" line; tapping fires onClick (the notification's
    // contentIntent) and dismisses. With onSwipeAway, a sideways swipe
    // clears it and takes the line out of the open menu (#424).
    // SwipeAwayTouch hands every touch that isn't a swipe to the row's own
    // onTouchEvent, so a tap still clicks it, accessibility included.
    fun addNotification(title: String, text: String, onSwipeAway: (() -> Unit)? = null, onClick: () -> Unit) =
        addNotification(NotificationLine(title, text, onSwipeAway, onClick))

    fun addNotification(line: NotificationLine) {
        beginGroup(Group.NOTIFICATION)
        val row = buildRow(line.label, line.icon, sub = true, line.onClick)
        row.contentDescription = line.spoken(context)
        notices += addGroupRow(row, content)
        notificationRows.add(row)
        swipeAway(row, line.onSwipeAway)
        rowCount++
    }

    // The line that takes a swiped one's place: the app's next notification
    // not shown yet, as Launcher3's popup brings up its next one, so each
    // notification behind the badge can be cleared here. Null, or a null
    // answer, leaves the line to go.
    var nextNotification: (() -> NotificationLine?)? = null

    private val notificationRows = ArrayList<View>()

    // Nebula: what of `content` holds the notifications, and what the app's
    // shortcuts: their rows, or the card or tiles these are on.
    private val notices = LinkedHashSet<View>()
    private val shortcutViews = LinkedHashSet<View>()

    @android.annotation.SuppressLint("ClickableViewAccessibility")
    private fun swipeAway(row: LinearLayout, onSwipeAway: (() -> Unit)?) {
        val clear = onSwipeAway?.let {
            {
                it()
                replaceNotificationRow(row)
            }
        }
        row.setOnTouchListener(clear?.let { SwipeAwayTouch(speed, it) })
        // Nebula: the same for a screen reader, which has no swipe to give
        // it. The line's last one is taken off with the notification it cleared.
        clearActions.remove(row)?.let { ViewCompat.removeAccessibilityAction(row, it) }
        if (clear == null) return
        clearActions[row] = ViewCompat.addAccessibilityAction(row, context.getString(R.string.remove)) { _, _ ->
            clear()
            true
        }
    }

    private val clearActions = HashMap<View, Int>()

    // A cleared line's place goes to the next notification, faded in where
    // the swipe left it; with none waiting, the line leaves the menu.
    private fun replaceNotificationRow(row: LinearLayout) {
        val next = nextNotification?.invoke() ?: return removeNotificationRow(row)
        (row.getChildAt(1) as TextView).text = next.label
        row.contentDescription = next.spoken(context)
        // Another app's, in a folder's menu.
        MenuIcon.replace(row, next.icon, textColor)
        row.setOnClickListener(rowClick(next.onClick))
        swipeAway(row, next.onSwipeAway)
        row.translationX = 0f
        row.animate().alpha(1f).setDuration((REFILL_MS * speed).toLong())
    }

    // A cleared notification's line leaves the open menu. The last one takes
    // its group's tile slab or the rule under the group along, and the card
    // shrinks toward its anchor.
    private fun removeNotificationRow(row: View) {
        val parent = row.parent as? ViewGroup ?: return
        parent.removeView(row)
        notificationRows.remove(row)
        rowCount--
        if (notificationRows.isEmpty()) {
            if (parent !== content && parent.isEmpty()) content.removeView(parent)
            while (content.childCount > 0 && content.getChildAt(0).tag == SEPARATOR) content.removeViewAt(0)
        }
        if (!hasRows) dismiss() else refit()
    }

    private var placed: Placement? = null

    // Shown whole in the middle of the screen where the anchor leaves it too
    // little room, rather than scrolling beside it.
    var wholeOrCentred = false

    private fun needsMiddle(height: Int, room: Int) = wholeOrCentred && height > room

    // The rows that open others under them (Add to, More shortcuts).
    private val folds = MenuFolds(subTextColor, speed, scroller, opensUp = { placed?.above == true }, ::refit)

    private fun refit() {
        val at = placed ?: return
        if (!popup.isShowing) return
        val pad = gutterPx
        val root = popup.contentView
        root.measure(
            View.MeasureSpec.makeMeasureSpec(popup.width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(at.maxHeight, View.MeasureSpec.AT_MOST)
        )
        val height = hinted(root.measuredHeight) - pad * 2
        val top = if (at.above) at.top + at.height - height else at.top
        placed = at.copy(top = top, height = height)
        popup.height = height + pad * 2
        popup.update(at.left - pad, top - pad, popup.width, popup.height)
    }

    // Nebula: a height for the window, less up to a row with the Cut row hint
    // (MenuScroller.fit). Once measured, and its arrow placed.
    private fun hinted(height: Int): Int {
        val slab = bubble?.let { it.paddingTop + it.paddingBottom } ?: 0
        val around = shadowRoom.paddingTop + shadowRoom.paddingBottom + slab
        return scroller.fit(height - around) + around
    }

    // dimmed: greyed, for an action this item can't have. It still takes a
    // tap, for onClick to say why.
    fun addRow(
        label: CharSequence,
        @DrawableRes icon: Int,
        place: MenuPlace = MenuPlace.ACTION,
        dimmed: Boolean = false,
        onClick: () -> Unit
    ): View {
        beginGroup(Group.MAIN)
        rowCount++
        return if (actionIcons) {
            val button = addActionIcon(label, icon, onClick)
            if (dimmed) dim(button, listOf(button))
            places[button] = place
            button
        } else {
            val row = buildRow(label, MenuIcon.Glyph(icon), sub = false, onClick)
            if (dimmed) dim(row, row.children.toList())
            val next = places.entries.firstOrNull { it.value > place }?.key
            // At the end, unless rows that go after it are in already.
            content.addView(row, next?.let(content::indexOfChild) ?: -1)
            places[row] = place
            if (next != null) sortPlaces()
            row
        }
    }

    // Nebula: rows gathered under one, its label and a chevron (Add to: the
    // dock, Home, a folder, a group). A tap opens them under it, the card
    // growing to hold them, and closes them again. One alone needs no fold
    // and goes in as an action. With the actions as icons the one they are
    // under is an icon too, and they open as rows below its row of icons
    // (FoldPlan).
    // full: the row's whole name, for where no "Add to" is written over it
    // ("Add to Home" for "Home").
    class Fold internal constructor(internal val menu: NebulaPopupMenu) {
        // locked: a lock blocks it (LockableAction).
        internal class Row(
            val label: CharSequence, val full: CharSequence, val icon: Int, val locked: Boolean, val onClick: () -> Unit
        )

        internal val rows = mutableListOf<Row>()

        fun add(
            label: CharSequence, @DrawableRes icon: Int, full: CharSequence = label, locked: Boolean = false,
            onClick: () -> Unit
        ) {
            rows += Row(label, full, icon, locked, onClick)
        }
    }

    // always: folded even with one row in it (FoldPlan).
    fun addFold(label: CharSequence, @DrawableRes icon: Int, always: Boolean = false, build: Fold.() -> Unit) {
        val plan = FoldPlan.of(Fold(this).apply(build).rows, actionIcons, always)
        plan.alone?.let {
            val row = addRow(plan.words(it), it.icon, onClick = it.onClick)
            if (it.locked) markLocked(row)
        }
        if (plan.under.isEmpty()) return
        beginGroup(Group.MAIN)
        if (actionIcons) return addIconFold(label, icon, plan)
        val head = buildRow(label, MenuIcon.Glyph(icon), sub = false) {}
        val inner = foldedRows(plan)
        folds.wire(head, inner)
        val next = places.entries.firstOrNull { it.value > MenuPlace.ACTION }?.key
        var at = next?.let(content::indexOfChild) ?: content.childCount
        (listOf(head) + inner).forEach { content.addView(it, at++) }
        places[head] = MenuPlace.ACTION
        if (next != null) sortPlaces()
        rowCount++
    }

    private fun foldedRows(plan: FoldPlan): List<LinearLayout> = plan.under.map { row ->
        buildRow(plan.words(row), MenuIcon.Glyph(row.icon), sub = true, row.onClick).apply {
            // Shown as "Home" under Add to; heard as "Add to Home".
            contentDescription = row.full
            if (row.locked) markLocked(this)
        }
    }

    // Nebula: how it marks the rows a lock blocks, set before any is added.
    var lockedLook: LockedLook = LockedLook.PADLOCK

    // Nebula: what the menu opened from, kept once it has closed (askedFor).
    internal var shownFrom: View? = null
        private set
    internal var shownAtX: Float? = null
        private set

    // Nebula: a view of its own in place of rows (LockPad).
    fun addPanel(panel: View) {
        rowCount++
        if (style == PopupMenuStyle.PILLS) pill(panel)
        // As wide as it asks, in the middle of a menu that is wider.
        content.addView(panel, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { gravity = android.view.Gravity.CENTER_HORIZONTAL })
    }

    // Nebula: the icons that open rows under them (Add to).
    private val iconFolds = MenuIconFolds(content, folds)

    private fun addIconFold(label: CharSequence, @DrawableRes icon: Int, plan: FoldPlan) {
        val head = addActionIcon(label, icon) {}
        iconFolds.add(head, foldedRows(plan), MenuPlate.tile(textColor))
        places[head] = MenuPlace.ACTION
        rowCount++
    }

    // The actions' rows or icons and their places, in the order shown.
    private val places = LinkedHashMap<View, MenuPlace>()

    private fun sortPlaces() {
        val sorted = places.entries.sortedBy { it.value }.map { it.toPair() }
        places.clear()
        places.putAll(sorted)
    }

    // The icon row a menu's actions go into with popupActionIcons on. Past
    // ACTION_ICONS_PER_ROW they wrap onto another.
    private var actionStrip: LinearLayout? = null
    private val actionStrips = mutableListOf<LinearLayout>()

    // The icons in their places, shared out evenly over the rows they fill,
    // so six actions sit three and three rather than five over a lone one
    // (#237).
    private fun balanceActionStrips() {
        if (actionStrips.isEmpty()) return
        sortPlaces()
        val buttons = places.keys.toList()
        val perRow = (buttons.size + actionStrips.size - 1) / actionStrips.size
        actionStrips.forEach { it.removeAllViews() }
        buttons.forEachIndexed { index, button -> actionStrips[index / perRow].addView(button) }
        iconFolds.place()
    }

    // The popup's blur under a slab's colour (Backdrop), or in a preview
    // one it can draw at any strength (previewBlurs).
    // A slab made blur-capable here takes its border again, which the
    // plain one it replaces carried.
    private fun blurBehind(view: View) {
        val preview = previewBlurs
        when (val plain = view.background) {
            is com.jwlei.nebula.ui.backdrop.BackdropDrawable -> preview?.invoke(plain)
            is GradientDrawable -> if (preview == null) {
                com.jwlei.nebula.ui.backdrop.Backdrop.apply(view, com.jwlei.nebula.ui.theme.SurfaceId.POPUP)
            } else {
                view.background = com.jwlei.nebula.ui.backdrop.BackdropDrawable
                    .from(plain, com.jwlei.nebula.ui.theme.SurfaceId.POPUP).also(preview)
                com.jwlei.nebula.ui.theme.SurfaceBorder.apply(view.background, outline, density)
            }
            else -> Unit
        }
    }

    // Nebula: the content's padding, the page's (room) or the style's, and
    // round painted pills room for their shadows inside the scroller, which
    // clips, taken from the gutter round it so the pills stay where they were.
    private fun padContent() {
        val shade = painted?.takeIf { style == PopupMenuStyle.PILLS }
        val inset = shade?.let { kotlin.math.ceil(it.reachPx).toInt() } ?: 0
        val edge = context.dp(PopupRoom.edgeDp(style))
        val side = room?.let { context.dp(it.paddingSide) } ?: 0
        val top = room?.let { context.dp(it.paddingTop) } ?: edge
        val bottom = room?.let { context.dp(it.paddingBottom) } ?: edge
        content.setPadding(side + inset, top + inset, side + inset, bottom + inset)
        scroller.rimPx = inset
        val gutter = (gutterPx - inset).coerceAtLeast(0)
        shadowRoom.setPadding(gutter, gutter, gutter, gutter)
    }

    // The room round the menu for its shadow: as far as a strong one's blur
    // reaches, so the window doesn't cut it off in a line.
    private val gutterPx: Int
        get() = maxOf(context.dp(SHADOW_PAD_DP), painted?.let { kotlin.math.ceil(it.reachPx).toInt() } ?: 0)

    // A Pills row's own slab: the popup's colour, blur, shadow and border,
    // as the other styles' one slab has them.
    private fun pill(view: View) {
        view.background = GradientDrawable().apply {
            com.jwlei.nebula.ui.theme.SurfaceGradients.fill(
                this, com.jwlei.nebula.ui.theme.SurfaceId.POPUP, surfaceColor
            )
            cornerRadius = context.dp(PILL_CORNER_DP).toFloat()
        }
        blurBehind(view)
        liftPill(view)
        com.jwlei.nebula.ui.theme.SurfaceBorder.apply(view.background, outline, density)
    }

    // Nebula: the slab's shadow, painted round it. Called while the menu is
    // still being built (the slab's own initialiser), so it reads nothing
    // declared after the slab.
    private fun lift(slab: View) {
        slab.elevation = 0f
        CastShadow.on(slab, com.jwlei.nebula.ui.theme.SurfaceId.POPUP, painted, Backdrop.prefs)
    }

    // A pill's is the content's to paint, with the other pills' (PillShadows).
    private fun liftPill(pill: View) {
        pill.elevation = 0f
        pills += pill
        if (content.background == null) {
            // None from a faded edge, nor from a pill with nothing in it to
            // cast one, as a slab has it (BackdropDrawable.drawShadow).
            content.background = PillShadows(content, pills, context.dp(PILL_CORNER_DP).toFloat()) { blurs ->
                val bare = android.graphics.Color.alpha(surfaceColor) == 0 && !blurs
                painted.takeUnless { outline.fades || bare }
            }
        }
    }

    // Nebula: the pills' shadows, painted in one pass under all of them and
    // round none: a pill painting its own laid it over the pill before it
    // and under the see-through one after it, 4dp away.
    private val pills = mutableListOf<View>()

    // An action as an icon alone: its name is its tooltip (held) and what a
    // screen reader says.
    private fun addActionIcon(label: CharSequence, @DrawableRes icon: Int, onClick: () -> Unit): View {
        val strip = actionStrip?.takeIf { it.childCount < ACTION_ICONS_PER_ROW } ?: iconStrip(context).also {
            if (style == PopupMenuStyle.PILLS) pill(it)
            content.addView(it)
            actionStrip = it
            actionStrips += it
        }
        val button = actionIcon(context, label, icon, textColor)
        button.setOnClickListener(rowClick(onClick))
        strip.addView(button)
        return button
    }

    // App shortcuts render with their own badged icon, untinted (the
    // caller's stand-in for one without, or the system's). A held
    // shortcut can be dragged out onto the home screen: onLongPress arms that
    // with the row, and this menu's own window (window) carries the gesture.
    fun addShortcut(
        label: CharSequence,
        icon: Drawable?,
        onLongPress: ((View) -> Unit)? = null,
        onClick: () -> Unit
    ) {
        beginGroup(Group.SHORTCUT)
        val art = MenuIcon.Art(icon ?: context.packageManager.defaultActivityIcon)
        val row = shortcutRow(label, art, sub = false, onLongPress, onClick)
        shortcutViews += addGroupRow(row, shortcutCard ?: content)
        rowCount++
    }

    // Nebula: one of addShortcut's rows, its icon loaded once it is needed.
    class Shortcut(
        val label: CharSequence,
        val icon: () -> Drawable?,
        val onLongPress: ((View) -> Unit)?,
        val onClick: () -> Unit
    )

    fun addShortcut(shortcut: Shortcut) =
        addShortcut(shortcut.label, shortcut.icon(), shortcut.onLongPress, shortcut.onClick)

    // Nebula: the shortcuts past the first few, under a row that opens them as
    // Add to does its own (addFold): each still opens and drags out. One alone
    // goes in as a row, which takes no more room than the one to open it.
    fun foldShortcuts(label: CharSequence, shortcuts: List<Shortcut>) {
        if (shortcuts.size <= 1) return shortcuts.forEach(::addShortcut)
        beginGroup(Group.SHORTCUT)
        val head = buildRow(label, MenuIcon.Glyph(R.drawable.ic_more_vert), sub = false) {}
        val inner = shortcuts.map {
            shortcutRow(it.label, MenuIcon.Art(0.toDrawable()), sub = true, it.onLongPress, it.onClick)
        }
        var drawn = false
        folds.wire(head, inner) {
            if (!drawn) inner.zip(shortcuts).forEach { (row, shortcut) ->
                val icon = shortcut.icon() ?: context.packageManager.defaultActivityIcon
                (row.getChildAt(0) as ImageView).setImageDrawable(icon)
            }
            drawn = true
        }
        (listOf(head) + inner).forEach { shortcutViews += addGroupRow(it, shortcutCard ?: content) }
        rowCount++
    }

    private fun shortcutRow(
        label: CharSequence, icon: MenuIcon, sub: Boolean, onLongPress: ((View) -> Unit)?, onClick: () -> Unit
    ): LinearLayout = buildRow(label, icon, sub, onClick).apply {
        if (onLongPress == null) return@apply
        setOnLongClickListener { view ->
            view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
            onLongPress(view)
            true
        }
    }

    // The menu's window, for a drag taken out of it: its touches can be handed
    // to the drag engine (setTouchInterceptor), and the engine keeps it open,
    // hidden, until the drop.
    val window: PopupWindow get() = popup

    // The tile group rows are going into while a grouped shortcut or
    // notification group is open; null otherwise.
    private var tileGroup: LinearLayout? = null

    // The grouped look: each row a filled tile two dp from the next, and
    // the group's rounded outline clipping the outer corners of the first
    // and last. Inset like the shortcut card, and rounded to sit concentric
    // with the menu's corners.
    private fun newTileGroup(): LinearLayout {
        val over = if (content.childCount > 0) SLAB_GAP_DP else 0
        return insetSlab(context, color = 0, cornerDp = if (style.roomy) 20 else 12, over).also(content::addView)
    }

    // A row inside the shortcut card or a tile group gives back the group's
    // inset, so its icon and label line up with the slab's own rows.
    // Nebula: returns what of `content` now holds it.
    private fun addGroupRow(row: View, parent: LinearLayout): View {
        val tiles = tileGroup
        if (tiles != null || parent === shortcutCard) {
            row.setPaddingRelative(
                row.paddingStart - context.dp(GROUP_INSET_DP), row.paddingTop, row.paddingEnd, row.paddingBottom
            )
        }
        if (tiles == null) {
            parent.addView(row)
            return if (parent === content) row else parent
        }
        row.background = GradientDrawable().apply { setColor(MenuPlate.tile(textColor)) }
        (row.layoutParams as LinearLayout.LayoutParams).topMargin = if (tiles.isNotEmpty()) context.dp(2) else 0
        tiles.addView(row)
        return tiles
    }

    // The shortcut group's card (cardBackground mode), created on the first
    // shortcut row: a slightly text-tinted rounded slab inset from the edges.
    private var shortcutCard: LinearLayout? = null

    private fun ensureShortcutCard(): LinearLayout = shortcutCard
        ?: insetSlab(context, (0x14 shl 24) or (textColor and 0xFFFFFF), cornerDp = 12, SLAB_GAP_DP).also {
            content.addView(it)
            shortcutCard = it
        }

    // touchX is where the finger went down, in window coordinates. An icon is
    // small enough that its own edge is the same answer, but a drawer row in
    // list style runs the full width of the screen, and a menu pinned to that
    // row's leading edge opens nowhere near the finger that opened it. Callers
    // with no touch to point at pass nothing and get the anchor's edge.
    // The menu as built, never shown: the Icons & labels preview draws it
    // beside its icons.
    // Nebula: with its arrow, up at the corner nearest the icons, as there is
    // no anchor for it to find.
    // hintShown: with less room than its rows take, to show its scroll hint.
    fun previewView(hintShown: Boolean = false): View {
        balanceActionStrips()
        arrange()
        if (style == PopupMenuStyle.CARD) widen(context.resources.displayMetrics.widthPixels)
        scroller.still = true
        scroller.short = hintShown
        bubble?.takeIf { arrow }?.let { it.point(up = true, tipX = it.inset) }
        return popup.contentView
    }

    // Nebula: host: a view of the window the menu is placed in, where the
    // anchor is in a smaller one: a row of another menu. That one is
    // no wide card, which would hide the first.
    fun show(anchor: View, touchX: Float? = null, host: View? = null): NebulaPopupMenu {
        // Before measuring: a menu long-pressed out of the drawer or the
        // search overlay opens with the keyboard up otherwise.
        anchor.hideKeyboardForWindow()
        shownFrom = anchor
        shownAtX = touchX
        balanceActionStrips()
        arrange()

        // Placed absolutely rather than as a drop-down: showAsDropDown only
        // slides a too-tall popup, it doesn't flip it, so an anchor near the
        // screen bottom pushes rows under the nav bar - and its offsets mirror
        // themselves under a right-to-left layout, where one measured from a
        // touch must not.
        val window = (host ?: anchor).rootView
        val pad = gutterPx
        val edge = context.dp(8)
        // The window runs under the system bars, whose buttons draw over
        // anything there: a menu reaching into the navigation bar (one off
        // the drawer's bottom tab bar) had its last row under them. Nebula:
        // clear of a side navigation bar and cutout (landscape) too.
        val bars = barsRound(host ?: anchor)
        val bounds = PopupMenuBounds(window.height, bars.top, bars.bottom, edge, pad)
        val root = popup.contentView
        val wide = style == PopupMenuStyle.CARD && host == null
        val widest = widest(wide, window.width, bars)
        val pointer = bubble?.takeIf { this.arrow }
        val arrow = pointer?.makeRoom() ?: 0
        root.measure(
            View.MeasureSpec.makeMeasureSpec(widest, View.MeasureSpec.AT_MOST),
            View.MeasureSpec.makeMeasureSpec(bounds.maxWindowHeight, View.MeasureSpec.AT_MOST)
        )
        // The measurement includes the shadow gutter; the menu people see is
        // what sits inside it.
        val cardWidth = root.measuredWidth - pad * 2
        val measuredHeight = root.measuredHeight - pad * 2

        val location = placeIn(window, anchor, hosted = host != null)
        // Positions are the popup window's, and the window is the menu plus
        // its shadow gutter on every side - so what is clamped to the screen is
        // the menu, and the offsets handed to the window are the menu's minus
        // the gutter. The gutter is allowed off-screen (isClippingEnabled),
        // which is what lets the menu land exactly where it was asked to.
        val originX = touchX ?: (location[0] + anchor.width / 2f)
        val leftmost = bars.left + edge
        val room = leftmost..maxOf(leftmost, window.width - bars.right - cardWidth - edge)
        // Nebula: moved over as far as the arrow needs to reach its target.
        val target = MenuArrow.target(location[0], anchor.width, cardWidth, touchX)
        val inset = pointer?.inset
        val cardLeft = if (wide) {
            MenuCard.left(cardWidth, target, inset, room)
        } else {
            MenuArrow.left(touchX?.toInt() ?: location[0], target, inset, room)
        }
        val gap = context.dp(2)
        val usable = (bars.top + edge)..bounds.bottom
        val span = location[1]..(location[1] + anchor.height)
        // Nebula: the side with room, the menu scrolling in it when it is
        // taller (MenuSide). Over the anchor only when neither side has room
        // for it: no arrow then.
        val slot = MenuSide.of(span, usable, measuredHeight, gap, context.dp(MIN_SIDE_DP))
        if (needsMiddle(measuredHeight, slot.room)) return showCentred(window)
        val above = slot.above
        val tip = inset?.takeUnless { slot.covers }?.let { MenuArrow.tip(target, cardLeft, cardWidth, it) }
        bubble?.point(up = !above, tip)
        val fullHeight = minOf(if (tip != null) measuredHeight else measuredHeight - arrow, slot.room)
        val cardHeight = hinted(fullHeight + pad * 2) - pad * 2
        scroller.pointer = tip?.let { !above to it }
        val cardTop = bounds.cardTop(MenuSide.top(slot, span, usable, cardHeight, gap), cardHeight)
        // Out of the arrow, or else the touch or the anchor's middle, along
        // the edge it faces.
        val from = PointF(
            tip ?: (originX - cardLeft).coerceIn(0f, cardWidth.toFloat()), if (above) cardHeight.toFloat() else 0f
        )
        // Nebula: a fold opened later grows it only as far as its side's
        // room, then it scrolls, instead of pushing it off the screen.
        val grow = MenuSide.growRoom(slot, cardTop, cardHeight, usable) + pad * 2
        return open(anchor, cardWidth, from, Placement(cardLeft, cardTop, cardHeight, above, grow))
    }

    // Nebula: in the middle of the screen, with no arrow. over: a view of the
    // window it is placed in.
    fun showCentred(over: View): NebulaPopupMenu {
        over.hideKeyboardForWindow()
        arrange()
        bubble?.point(up = true, null)
        val (width, at) = centredIn(over, popup.contentView, gutterPx)
        return open(over, width, PointF(width / 2f, at.height / 2f), at)
    }

    private fun widest(wide: Boolean, window: Int, bars: androidx.core.graphics.Insets): Int =
        if (wide) widen(window - bars.left - bars.right) + gutterPx * 2 else window

    // The Wide card shape: as wide as this much room between the bars allows.
    private fun widen(between: Int): Int = MenuCard.width(between, density).also { content.minimumWidth = it }

    // from: the point of the menu it grows out of.
    private fun open(anchor: View, width: Int, from: PointF, at: Placement): NebulaPopupMenu {
        val pad = gutterPx
        popup.width = width + pad * 2
        popup.height = at.height + pad * 2
        // The application window's token, never the anchor's own: a folder
        // card is itself a panel window, and the window manager refuses a
        // panel whose parent is another panel (BadTokenException on a member
        // long-press). The card fills the window, so its coordinates are the
        // window's too.
        val appWindow = (context as? android.app.Activity)?.window?.decorView ?: anchor
        // Nebula: before the menu is up, so the picture is without it.
        com.jwlei.nebula.ui.backdrop.BehindSurface.blurInto(slabs(), anchor, context as? android.app.Activity)
        // Under a screen reader the menu is a window to move into at once,
        // not one waiting for a lift (makeModal): focusable, so back closes
        // it, and named, so it is announced. Still not touch-modal, so a
        // double-tap and hold can carry on into a drag as a finger would.
        val reader = screenReader
        anchorView = anchor
        rowChosen = false
        if (reader) popup.isFocusable = true
        ViewCompat.setAccessibilityPaneTitle(shadowRoom, MenuSpeech.title(anchor))
        from.offset(pad.toFloat(), pad.toFloat())
        MenuMotion.show(popup, entrance.opening(from, at.above, speed)) {
            popup.showAtLocation(appWindow, Gravity.NO_GRAVITY, at.left - pad, at.top - pad)
        }
        placed = at
        folds.point()
        if (reader) readFirstRow()
        return this
    }

    // Once the window has its first layout: the screen reader's focus goes
    // to the first row, and leaves the item behind the menu.
    private fun readFirstRow() {
        shadowRoom.post { MenuSpeech.firstRow(content).takeIf { popup.isShowing }?.let(MenuSpeech::focus) }
    }

    // Nebula: what the menu draws its blur with: the one slab, or each pill.
    private fun slabs(): List<com.jwlei.nebula.ui.backdrop.BackdropDrawable> =
        (bubble?.let { sequenceOf<View>(it) } ?: content.children)
            .mapNotNull { it.background as? com.jwlei.nebula.ui.backdrop.BackdropDrawable }.toList()

    fun dismiss() = popup.dismiss()

    // What the rows of a group go on; what parts the groups is for arrange().
    private fun beginGroup(group: Group) {
        // Pills separate rows by their own margins; no cards.
        if (style == PopupMenuStyle.PILLS) {
            lastGroup = group
            return
        }
        // A tile group stands apart by its own margins: no card.
        if (grouped && group != Group.MAIN) {
            if (lastGroup != group) tileGroup = newTileGroup()
            lastGroup = group
            return
        }
        tileGroup = null
        if (cardBackground && group == Group.SHORTCUT && lastGroup != group) ensureShortcutCard()
        lastGroup = group
    }

    private fun gap(): View = across(context, context.dp(6))

    // Nebula: once every row is in, each group to its place (MenuZone), parted
    // from the next. With the actions as icons the rows of where the item was
    // held are among those, first, and the shortcuts alone are contextual.
    // What parted them before is made anew, so asking twice changes nothing.
    private fun arrange() {
        val held = if (actionIcons) emptyList() else places.filterValues { it == MenuPlace.CONTEXT }.keys.toList()
        val contextual = shortcutViews + held
        val base = content.children.filter { it.tag != SEPARATOR && it !in notices && it !in contextual }.toList()
        val over = notices.toList() + listOfNotNull(underNotices().takeIf { rowCount > notificationRows.size })
        val ordered = zone.order(over, contextual.toList(), base, ::zoneRule)
        content.removeAllViews()
        ordered.forEach(content::addView)
        shortcutViews.filter { it is MenuRows }.forEach { slab ->
            val margins = slab.layoutParams as LinearLayout.LayoutParams
            margins.topMargin = if (slab === ordered.first()) 0 else context.dp(SLAB_GAP_DP)
            margins.bottomMargin = context.dp(if (slab === ordered.last()) SLAB_END_DP else SLAB_GAP_DP)
        }
    }

    // Android 12 spaces the notifications from the rest instead of ruling them
    // apart; pills and tiles have their own margins.
    private fun underNotices(): View? = when {
        notices.isEmpty() || grouped || style == PopupMenuStyle.PILLS -> null
        style == PopupMenuStyle.BLOCK -> divider(context, dividerColor)
        else -> gap()
    }?.apply { tag = SEPARATOR }

    // Between the contextual rows and the base. Pills has no slab to draw a
    // rule on and gets a gap; Android 12's divider is a gap. Shorter than the one under the notifications, in
    // the middle: these are still the item's own actions.
    private fun zoneRule(): View? = when {
        style == PopupMenuStyle.PILLS || zoneDivider && style.roomy -> gap()
        zoneDivider -> divider(context, dividerColor, CONTEXT_RULE)
        else -> null
    }?.apply { tag = SEPARATOR }

    private fun buildRow(
        label: CharSequence,
        icon: MenuIcon,
        sub: Boolean,
        onClick: () -> Unit
    ): LinearLayout {
        val iconView = MenuIcon.view(context, icon, textColor)
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val vPad = if (style.roomy) 13 else 11
            setPaddingRelative(
                MenuIcon.rowStart(iconView), context.dp(vPad),
                context.dp(MenuIcon.ROW_END_DP), context.dp(vPad)
            )
            // Nebula: a painted shadow lies outside the pill, so the pill
            // isn't clipped to its outline: its ripple keeps to its corners.
            val paintedPill = painted != null && style == PopupMenuStyle.PILLS
            if (style == PopupMenuStyle.PILLS) {
                pill(this)
                clipToOutline = !paintedPill
            }
            foreground = if (paintedPill) {
                PressScale.ripple(textColor, context.dp(PILL_CORNER_DP).toFloat())
            } else {
                ripple(context)
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                if (style == PopupMenuStyle.PILLS) {
                    topMargin = context.dp(2)
                    bottomMargin = context.dp(2)
                }
            }
            setOnClickListener(rowClick(onClick))
        }
        row.addView(iconView)
        row.addView(
            rowLabel(context, label, sub, if (sub) subTextColor else textColor, style),
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        return row
    }

    private fun rowClick(onClick: () -> Unit) = View.OnClickListener {
        rowChosen = true
        dismiss()
        onClick()
    }

    companion object {
        // The room the window leaves around the menu for its shadow. The
        // gutter is generous on purpose: one that merely looks roomy cuts
        // the gradient off mid-fade, leaving a hard line under the menu.
        // Overshooting is free - the gutter is transparent and may hang off
        // the screen.
        private const val SHADOW_PAD_DP = 22
        private const val PILL_CORNER_DP = 24
        private const val ACTION_ICONS_PER_ROW = 5
        private const val REFILL_MS = 150L
        // Nebula: the least room beside its anchor a menu opens in, scrolling;
        // with less on both sides it lies over the anchor (MenuSide).
        private const val MIN_SIDE_DP = 96
        // Marks the rule or gap between groups, for removeNotificationRow.
        private const val SEPARATOR = "popup-separator"
    }
}

// Only what the action draws fades, not its pill; a screen reader says
// it is disabled.
private fun dim(action: View, drawn: List<View>) {
    drawn.forEach { it.alpha = DIMMED_ALPHA }
    ViewCompat.setAccessibilityDelegate(action, object : AccessibilityDelegateCompat() {
        override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
            super.onInitializeAccessibilityNodeInfo(host, info)
            info.isEnabled = false
        }
    })
}

private fun actionIcon(context: Context, label: CharSequence, @DrawableRes icon: Int, ink: Int) =
    ImageView(context).apply {
        setImageResource(icon)
        imageTintList = ColorStateList.valueOf(ink)
        // The glyph alone: the button's ripple keeps its strength.
        imageAlpha = MenuIcon.IMAGE_ALPHA
        val pad = context.dp(ACTION_ICON_PAD_DP)
        setPadding(pad, pad, pad, pad)
        foreground = ripple(context)
        contentDescription = label
        androidx.appcompat.widget.TooltipCompat.setTooltipText(this, label)
        layoutParams = LinearLayout.LayoutParams(context.dp(ACTION_ICON_DP), context.dp(ACTION_ICON_DP))
    }

private fun rowLabel(context: Context, label: CharSequence, sub: Boolean, color: Int, style: PopupMenuStyle) =
    FadingTextView(context).apply {
        text = label
        // Nebula: a translation too long for one line takes two (#38).
        maxLines = if (sub) 1 else 2
        maxWidth = context.dp(if (style == PopupMenuStyle.CARD) CARD_LABEL_DP else LABEL_DP)
        setTextColor(color)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, if (sub) SUB_LABEL_SP else LABEL_SP)
    }

// A row of action icons.
private fun iconStrip(context: Context) = LinearLayout(context).apply {
    orientation = LinearLayout.HORIZONTAL
    gravity = Gravity.CENTER
    val side = context.dp(STRIP_SIDE_DP)
    val edge = context.dp(STRIP_EDGE_DP)
    setPadding(side, edge, side, edge)
    layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    )
}

// What the shortcut card and a tile group are: rows on a rounded slab, in from
// the menu's edges. overDp: the room over it.
private fun insetSlab(
    context: Context, color: Int, cornerDp: Int, overDp: Int
): LinearLayout = MenuRows(context).apply {
    background = GradientDrawable().apply {
        setColor(color)
        cornerRadius = context.dp(cornerDp).toFloat()
    }
    clipToOutline = true
    layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply {
        leftMargin = context.dp(GROUP_INSET_DP)
        rightMargin = context.dp(GROUP_INSET_DP)
        topMargin = context.dp(overDp)
        bottomMargin = context.dp(SLAB_END_DP)
    }
}

private fun ripple(context: Context): Drawable? {
    val value = TypedValue()
    context.theme.resolveAttribute(android.R.attr.selectableItemBackground, value, true)
    return if (value.resourceId != 0) context.getDrawable(value.resourceId) else null
}

// The rule between two groups of rows. share: how much of the menu's width it
// takes, centred; null for all but its margins.
private fun divider(context: Context, color: Int, share: Float? = null): View = across(context, context.dp(1)).apply {
    val side = share?.let { (1f - it) / 2 } ?: 0f
    background = InsetDrawable(color.toDrawable(), side, 0f, side, 0f)
    (layoutParams as LinearLayout.LayoutParams).apply {
        topMargin = context.dp(DIVIDER_MARGIN_DP)
        bottomMargin = context.dp(DIVIDER_MARGIN_DP)
        marginStart = if (share == null) context.dp(DIVIDER_INSET_DP) else 0
        marginEnd = marginStart
    }
}

// Where the anchor stands in the window: its own, or the one it is hosted by.
private fun placeIn(window: View, anchor: View, hosted: Boolean): IntArray {
    val at = IntArray(2)
    if (!hosted) return at.also(anchor::getLocationInWindow)
    val origin = IntArray(2).also(window::getLocationOnScreen)
    anchor.getLocationOnScreen(at)
    return intArrayOf(at[0] - origin[0], at[1] - origin[1])
}

// What parts two groups: as wide as the menu's rows make it. An empty layout,
// as a plain View asks for all the width it may have, and the menu, which is as
// wide as its widest child, went across the screen (#53).
private fun across(context: Context, height: Int): View = FrameLayout(context).apply {
    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height)
}
