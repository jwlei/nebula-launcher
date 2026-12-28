package com.supernova.launcher.ui

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.supernova.launcher.R
import com.supernova.launcher.data.IconSizePresets
import com.supernova.launcher.data.LargeIcons
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.theme.ResolvedSurface

// Nebula: the sizes at a tap that open with an icon's or folder's resize
// frame (IconSizePresets): a small plate of the long-press menu's beside the
// icon, with the original size as a reset arrow, then 2x and 4x. The size it
// has is marked, one there is no room for is greyed. It takes no focus and
// only its own touches, so the frame's edges are dragged as without it, and
// the first such drag takes it away.
class IconSizeCard(
    private val activity: Activity,
    surface: ResolvedSurface,
    // Animations.factor; 0 and it does not grow in.
    private val speed: Float,
    private val onPick: (Int) -> Unit
) {

    private val ink = surface.text
    private val buttons = IconSizePresets.SIDES.associateWith(::button)

    private val plate = LinearLayout(activity).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding(dp(PAD_DP), dp(PAD_DP), dp(PAD_DP), dp(PAD_DP))
        MenuPlate.paint(this, surface, dp(CORNER_DP).toFloat())
        elevation = dp(ELEVATION_DP)
        buttons.values.forEachIndexed { index, button ->
            addView(button, LinearLayout.LayoutParams(dp(BUTTON_DP), dp(BUTTON_DP)).apply {
                if (index > 0) marginStart = dp(GAP_DP)
            })
        }
    }
    private val shadowRoom = FrameLayout(activity).apply {
        clipToPadding = false
        clipChildren = false
        val pad = dp(SHADOW_PAD_DP)
        setPadding(pad, pad, pad, pad)
        addView(plate)
        ViewCompat.setAccessibilityPaneTitle(this, activity.getString(R.string.widget_resize))
    }
    private val popup = PopupWindow(
        shadowRoom, LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT, false
    ).apply {
        setBackgroundDrawable(0.toDrawable())
        isClippingEnabled = false
    }
    private val placed = Rect()

    fun dismiss() = popup.dismiss()

    // Which size the icon has, and which it has room for.
    fun mark(current: Int?, fits: (Int) -> Boolean) = buttons.forEach { (side, button) ->
        button.isSelected = side == current
        button.isEnabled = side != current && fits(side)
        button.alpha = if (button.isEnabled || button.isSelected) 1f else UNAVAILABLE
    }

    // Opens beside `icon` (its rect in the window), below it or else above;
    // already open, it moves there, clear of an icon that has grown.
    fun show(anchor: View, icon: Rect) {
        val pad = activity.dp(SHADOW_PAD_DP)
        shadowRoom.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        popup.width = shadowRoom.measuredWidth
        popup.height = shadowRoom.measuredHeight
        place(anchor, icon)
        if (popup.isShowing) return popup.update(placed.left - pad, placed.top - pad, popup.width, popup.height)
        (plate.background as? BackdropDrawable)?.let {
            com.supernova.launcher.ui.backdrop.BehindSurface.blurInto(listOf(it), anchor, activity)
        }
        val pivotY = if (placed.top >= icon.bottom) 0f else placed.height().toFloat()
        MenuMotion.show(popup, pad + placed.width() / 2f, pad + pivotY, speed) {
            popup.showAtLocation(activity.window.decorView, Gravity.NO_GRAVITY, placed.left - pad, placed.top - pad)
        }
    }

    private fun place(anchor: View, icon: Rect) {
        val pad = activity.dp(SHADOW_PAD_DP)
        val width = popup.width - pad * 2
        val height = popup.height - pad * 2
        val window = anchor.rootView
        val bars = ViewCompat.getRootWindowInsets(anchor)?.getInsets(WindowInsetsCompat.Type.systemBars())
            ?: androidx.core.graphics.Insets.NONE
        val edge = activity.dp(EDGE_DP)
        val usable = (bars.top + edge)..(window.height - bars.bottom - edge)
        val span = icon.top..icon.bottom
        val slot = MenuSide.of(span, usable, height, activity.dp(SIDE_GAP_DP), height)
        val top = MenuSide.top(slot, span, usable, height, activity.dp(SIDE_GAP_DP))
        val leftmost = bars.left + edge
        val rightmost = maxOf(leftmost, window.width - bars.right - width - edge)
        val left = (icon.centerX() - width / 2).coerceIn(leftmost, rightmost)
        placed.set(left, top, left + width, top + height)
    }

    // One size, on a tile of the menu's that is deeper for the size the icon has.
    private fun button(side: Int): View {
        val face: View = if (side == IconSizePresets.ORIGINAL) {
            ImageView(activity).apply {
                setImageResource(R.drawable.ic_settings_restart)
                imageTintList = ColorStateList.valueOf(ink)
                scaleType = ImageView.ScaleType.CENTER
                contentDescription = activity.getString(R.string.icon_size_original)
            }
        } else {
            TextView(activity).apply {
                text = activity.getString(R.string.icon_size_times, side)
                gravity = Gravity.CENTER
                setTextColor(ink)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, TEXT_SP)
                typeface = Typeface.create(MEDIUM_FAMILY, Typeface.NORMAL)
                contentDescription = activity.getString(R.string.grid_value, side, side)
            }
        }
        return face.apply {
            background = GradientDrawable().apply {
                cornerRadius = dp(TILE_CORNER_DP).toFloat()
                val deep = MenuPlate.tile(ink, pressed = true)
                color = ColorStateList(
                    arrayOf(
                        intArrayOf(android.R.attr.state_pressed),
                        intArrayOf(android.R.attr.state_selected),
                        intArrayOf()
                    ),
                    intArrayOf(deep, deep, MenuPlate.tile(ink))
                )
            }
            foreground = activity.boundedRipple()
            clipToOutline = true
            isClickable = true
            isFocusable = true
            setOnClickListener { onPick(side) }
        }
    }

    private fun dp(value: Int) = activity.dp(value)
    private fun dp(value: Float) = activity.dp(value)

    private companion object {
        const val PAD_DP = 6
        const val GAP_DP = 4
        const val BUTTON_DP = 48
        const val CORNER_DP = 20
        const val TILE_CORNER_DP = 14
        const val EDGE_DP = 8
        // Clear of the frame's handles.
        const val SIDE_GAP_DP = 16
        const val TEXT_SP = 15f
        const val MEDIUM_FAMILY = "sans-serif-medium"
        const val UNAVAILABLE = 0.38f
        // The long-press menu's lift and gutter (SupernovaPopupMenu).
        const val ELEVATION_DP = 8f
        const val SHADOW_PAD_DP = 22
    }
}

// The card for the icon a resize frame is on: opened with the frame, kept
// beside the icon as it is bound again at a new size, gone with the frame or
// at the first drag of an edge.
class IconSizeChoice(private val activity: Activity, private val viewModel: LauncherViewModel) {

    private var card: IconSizeCard? = null
    private var itemId: String? = null
    private val iconRect = Rect()

    fun show(item: LauncherItem, view: View) {
        dismiss()
        val prefs = viewModel.state.value.prefs
        val surface = com.supernova.launcher.ui.theme.Styles.resolve(activity, prefs)
            .of(com.supernova.launcher.ui.theme.SurfaceId.POPUP)
        itemId = item.id
        card = IconSizeCard(activity, surface, Animations.factor(prefs), ::pick)
        follow(view)
    }

    // After a bind: the size the icon has now, beside where its frame is now.
    // The frame has its new place only once it is laid out.
    fun follow(view: View) {
        if (view.isLayoutRequested) return view.post { place(view) }.let { }
        place(view)
    }

    private fun place(view: View) {
        val open = card ?: return
        val state = viewModel.state.value
        val item = state.model.items.firstOrNull { it.id == itemId } ?: return dismiss()
        val grid = LargeIcons.Grid(state.prefs.gridCols, state.prefs.gridRows)
        open.mark(IconSizePresets.sideOf(item)) { IconSizePresets.rect(state.model, item, it, grid) != null }
        if (view.getGlobalVisibleRect(iconRect)) open.show(view, iconRect)
    }

    fun dismiss() {
        card?.dismiss()
        card = null
        itemId = null
    }

    private fun pick(side: Int) {
        val state = viewModel.state.value
        val item = state.model.items.firstOrNull { it.id == itemId } ?: return
        val grid = LargeIcons.Grid(state.prefs.gridCols, state.prefs.gridRows)
        IconSizePresets.rect(state.model, item, side, grid)?.let { viewModel.resizeWidget(item.id, it) }
    }
}
