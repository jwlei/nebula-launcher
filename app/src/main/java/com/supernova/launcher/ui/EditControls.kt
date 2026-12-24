package com.supernova.launcher.ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.text.TextPaint
import android.util.TypedValue
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewStub
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import com.supernova.launcher.R
import com.supernova.launcher.databinding.ViewEditModeBinding
import kotlin.math.min

// Nebula: edit mode's controls as they show now, and where they stand round
// the page. What a tap on each does is HomeEditController's.
class EditControls private constructor(private val overlay: ViewEditModeBinding, private val panel: EditLockedPanel) {

    interface Taps {
        fun done()
        fun home(button: View)
        fun removePage()
        fun addPage()
        fun widgets()
        fun wallpapers()
        fun allPages()
        fun lock(chip: TextView)
        fun settings()
    }

    private val root get() = overlay.root
    private var accent = Color.WHITE
    private val remover = EditRemoveButton(overlay)

    // On the screen's own chrome, not on the pages: no tap there leaves edit
    // mode, and no press there is a drag of what is under it.
    val all: List<View>
        get() = listOf(overlay.editTopBar, overlay.editPageRow, overlay.editLockedPanel, overlay.editBar)

    // Over the row, clear of the bar of actions.
    val undoAnchor: View get() = overlay.editPageRow

    init {
        root.alpha = 0f
        // Named while hidden, so TalkBack says it each time edit mode opens,
        // the first time too.
        root.visibility = View.GONE
        PaneTitles.name(root, root.context.getString(R.string.pane_edit_home))
        SpokenRole.button(overlay.editDone)
        actions.forEach(SpokenRole::button)
        (actions + listOf(overlay.editDone, overlay.editHomeMarker, overlay.editAddPage, overlay.editRemovePage))
            .forEach(PressScale::attach)
        TestBuild.label(overlay.editVersion)
        overlay.editBar.addOnLayoutChangeListener { bar, left, _, right, _, oldLeft, _, oldRight, _ ->
            if (right - left != oldRight - oldLeft) bar.post { fitLabels(actions) }
        }
    }

    private val actions
        get() = listOf(
            overlay.editChipWidgets, overlay.editChipWallpapers, overlay.editChipSettings,
            overlay.editChipLock, overlay.editChipPages
        )

    // Still there to tap as they fade out with edit mode closed, and do
    // nothing then.
    fun onTaps(open: () -> Boolean, taps: Taps) {
        fun View.onTap(action: (View) -> Unit) = setOnClickListener { if (open()) action(it) }
        overlay.editDone.onTap { taps.done() }
        overlay.editHomeMarker.onTap(taps::home)
        overlay.editRemovePage.onTap { remover.tap(taps::removePage) }
        overlay.editAddPage.onTap { taps.addPage() }
        overlay.editChipWidgets.onTap { taps.widgets() }
        overlay.editChipWallpapers.onTap { taps.wallpapers() }
        overlay.editChipPages.onTap { taps.allPages() }
        overlay.editChipLock.onTap { taps.lock(overlay.editChipLock) }
        overlay.editChipSettings.onTap { taps.settings() }
    }

    fun show(accent: Int, fadeMs: Long) {
        this.accent = accent
        overlay.editDone.background = overlay.editDone.disc(accent)
        overlay.editDone.setTextColor(PressScale.contrast(accent))
        // It fades in from where it is: clear, or part way through fading out.
        root.visibility = View.VISIBLE
        root.fade(1f, fadeMs)
    }

    fun hide(fadeMs: Long, stillClosed: () -> Boolean) {
        remover.rest()
        root.fade(0f, fadeMs) { if (stillClosed()) root.visibility = View.GONE }
    }

    // Under the widgets sheet they are out of a screen reader's reach.
    fun reachable(yes: Boolean) {
        root.importantForAccessibility = if (yes) {
            View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
        } else {
            View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        }
    }

    internal fun showLock(locked: Boolean) {
        panel.show(locked, accent)
        EditLockChip.show(overlay.editChipLock, locked, if (locked) onStage(accent) else Color.WHITE)
        overlay.editBar.post { fitLabels(actions) }
        overlay.editChipWidgets.enable(!locked)
    }

    internal fun showRow(state: EditRowState) {
        overlay.editPageDots.show(state, onStage(accent))
        overlay.editHomeMarker.apply {
            enable(state.homeEnabled)
            wear(if (state.isHome) accent else PLAIN)
            isActivated = state.isHome
            // Said as well as shown: plain and filled sound the same.
            contentDescription = context.getString(
                if (state.isHome) R.string.edit_home_page else R.string.set_default_page
            )
        }
        overlay.editRemovePage.enable(state.canRemove)
        remover.show(state)
    }

    // Puts every control in its place; the card is where the page goes.
    internal fun layOut(room: EditRoom): EditCard {
        overlay.editTopBar.updatePadding(
            left = room.bars.left + room.dp(if (room.rtl) END_DP else START_DP),
            right = room.bars.right + room.dp(if (room.rtl) START_DP else END_DP)
        )
        val side = room.dp(if (room.low) LOW_PADDING_DP else ROOMY_PADDING_DP)
        actions.forEach { it.updatePadding(top = side, bottom = side) }
        val dots = overlay.editPageDots.wantedWidth
        val buttons = room.dp(BUTTONS_DP)
        var panelWidth = room.controlWidth(EditArrange.PANEL_DP)
        var layout = EditArrange.of(room, heights(room, panelWidth), dots + buttons)
        // Beside the page the panel is narrower, and so taller.
        val beside = layout.panel?.width ?: panelWidth
        if (beside != panelWidth) {
            panelWidth = beside
            layout = EditArrange.of(room, heights(room, panelWidth), dots + buttons)
        }
        place(overlay.editTopBar, EditBox(0, room.bars.top + room.dp(EditArrange.TOP_DP), room.width, topHeight(room)))
        place(overlay.editPageRow, layout.row)
        place(overlay.editBar, layout.actions)
        layout.panel?.let { place(overlay.editLockedPanel, it) }
        overlay.editPageDots.updateLayoutParams { width = min(dots, (layout.row.width - buttons).coerceAtLeast(0)) }
        return layout.card
    }

    private fun topHeight(room: EditRoom) = overlay.editTopBar.heightAt(room.width)

    private fun heights(room: EditRoom, panelWidth: Int) = EditHeights(
        top = topHeight(room),
        row = room.dp(ROW_DP),
        actions = overlay.editBar.heightAt(room.controlWidth(EditArrange.ACTIONS_DP)),
        panel = if (overlay.editLockedPanel.isVisible) overlay.editLockedPanel.heightAt(panelWidth) else 0
    )

    companion object {
        fun inflate(
            stub: ViewStub,
            viewModel: LauncherViewModel,
            isOpen: () -> Boolean,
            onUnlocked: () -> Unit
        ): EditControls {
            val overlay = ViewEditModeBinding.bind(stub.inflate())
            return EditControls(overlay, EditLockedPanel(overlay, viewModel, isOpen, onUnlocked))
        }

        private const val START_DP = 20
        private const val END_DP = 16
        private const val ROW_DP = 48
        private const val ROOMY_PADDING_DP = 14
        private const val LOW_PADDING_DP = 6

        // The row's three buttons, and a little room so that the plus, half
        // over the last dot, never reaches the bin.
        private const val BUTTONS_DP = 148

        // A round button that is not lit: white at 14%.
        internal const val PLAIN = 0x24FFFFFF
    }
}

private fun View.enable(on: Boolean) {
    isEnabled = on
    alpha = if (on) 1f else DISABLED_ALPHA
}

// A round button's fill, and its icon in what reads on it.
internal fun ImageView.wear(fill: Int) {
    background = disc(fill)
    imageTintList = ColorStateList.valueOf(inkOn(fill))
}

private fun inkOn(fill: Int): Int = if (Color.alpha(fill) == OPAQUE) PressScale.contrast(fill) else Color.WHITE

// The fill, a little smaller than the 48dp that takes the tap.
private fun View.disc(fill: Int): Drawable {
    val round = dp(ROUND_DP)
    val plate = GradientDrawable().apply {
        cornerRadius = round
        setColor(fill)
    }
    // Not an InsetDrawable: a view takes that one's inset for its padding.
    val inset = dp(INSET_DP)
    return LayerDrawable(arrayOf(plate, PressScale.ripple(inkOn(fill), round))).apply {
        for (layer in 0 until numberOfLayers) setLayerInset(layer, inset, inset, inset, inset)
    }
}

// Laid out at this width, so labels that wrap on a narrow screen or at a
// large font count in the height.
private fun View.heightAt(width: Int): Int {
    measure(
        MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
        MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
    )
    return measuredHeight
}

private fun place(view: View, box: EditBox) = view.updateLayoutParams<FrameLayout.LayoutParams> {
    width = box.width
    height = box.height
    leftMargin = box.left
    topMargin = box.top
}

private const val DISABLED_ALPHA = 0.4f
private const val ROUND_DP = 24f
private const val INSET_DP = 2
private const val OPAQUE = 0xFF

// The accent for a mark drawn straight on the dark stage, a dot or the word
// Locked: a dark accent, as a light theme's is, is lightened until it reads there.
private fun onStage(accent: Int): Int {
    var shade = accent
    var steps = 0
    while (ColorUtils.calculateContrast(shade, STAGE) < MARK_CONTRAST && steps < LIGHTEN_STEPS) {
        shade = ColorUtils.blendARGB(shade, Color.WHITE, LIGHTEN_SHARE)
        steps++
    }
    return shade
}

// One size for the bar's labels: the largest, up to their own, at which no
// word of any of them is broken in two ("Innstillinge-r" on a narrow phone,
// or with a large font). The words may still stand on two lines.
private fun fitLabels(labels: List<TextView>) {
    val room = labels.minOf { it.width - it.paddingLeft - it.paddingRight }
    if (room <= 0) return
    val full = labels.first().resources.getDimension(R.dimen.text_caption)
    val widest = labels.maxOf { label ->
        val paint = TextPaint(label.paint).apply { textSize = full }
        label.text.split(' ', '\n').maxOf { paint.measureText(it) }
    }
    val size = (full * min(1f, room / widest)).coerceAtLeast(full * SMALLEST_LABEL)
    labels.filter { it.textSize != size }.forEach { it.setTextSize(TypedValue.COMPLEX_UNIT_PX, size) }
}

// The shade the stage lays over the wallpaper, near enough.
private const val STAGE = 0xFF1B1B1F.toInt()
private const val MARK_CONTRAST = 4.5
private const val LIGHTEN_SHARE = 0.2f
private const val LIGHTEN_STEPS = 8
private const val SMALLEST_LABEL = 0.6f
