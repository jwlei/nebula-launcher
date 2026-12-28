package com.supernova.launcher.ui.settings.preview

import android.animation.Animator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.animation.doOnEnd
import androidx.core.view.doOnLayout
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.Animations
import com.supernova.launcher.ui.FolderAnimation
import com.supernova.launcher.ui.FolderIconDrawable
import com.supernova.launcher.ui.FolderIconPlace
import com.supernova.launcher.ui.FolderOpening
import com.supernova.launcher.ui.FolderScene

// Nebula: the Folder animation picker's preview: a mini home page with a
// folder on it, drawn as the Folders page has it, whose window opens the
// chosen way (the launcher's own FolderOpening), stays a moment and closes,
// on a loop. With the phone's animations off it stays a page at rest. Its
// animators are real ones, so the system's scale is theirs to take
// (PreviewSpeed.forAnimators).
@SuppressLint("ViewConstructor") // Only ever made in code.
internal class FolderPreviewView(
    context: Context,
    prefs: LauncherPrefs,
    icons: List<Drawable>,
    columns: Int
) : FrameLayout(context), SpeedPreview {

    private val speed = PreviewSpeed.of(context, prefs)
    private val folder = ImageView(context).apply { id = R.id.icon }
    private val card = FolderPreviewCard(context, prefs, icons)
    // Fades as the launcher's folder window does: in at once, out as the card
    // nears its icon.
    private val window = FrameLayout(context)

    private var animation = FolderAnimation.GROW
    private var opening: FolderOpening? = null
    private var closing: Animator? = null
    private val open = Runnable(::openCard)
    private val close = Runnable(::closeCard)

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        val iconPx = (MotionPreviewParts.ICON_DP * resources.displayMetrics.density).toInt()
        folder.setImageDrawable(FolderIconDrawable.composed(context, prefs, card.iconApps, iconPx))
        val home = MotionPreviewParts.page(context, icons.map { it.copyFor(resources) }, columns)
        // The folder has the first place of the page's last row.
        val rows = home.getChildAt(0) as ViewGroup
        (rows.getChildAt(rows.childCount - 1) as? ViewGroup)?.let { last ->
            last.removeViewAt(0)
            last.addView(folder, 0, LinearLayout.LayoutParams(0, iconPx, 1f))
        }
        addView(home, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        window.addView(card, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        addView(window, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        card.rest()
    }

    fun show(animation: FolderAnimation) {
        this.animation = animation
        replay()
    }

    override val offersNormal: Boolean get() = speed.offersNormal

    override var atNormal: Boolean
        get() = speed.normal
        set(value) {
            speed.normal = value
            replay()
        }

    // Nebula: out of sight, with Settings behind another app: it plays from
    // the start as it is seen again.
    private var unseen = false

    fun replay() {
        stop()
        if (unseen || !isAttachedToWindow || Animations.systemScale(context) <= 0f) return
        doOnLayout { if (!unseen) postDelayed(open, IDLE_MS) }
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        if (unseen != isVisible) return
        unseen = !isVisible
        if (unseen) stop() else replay()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        replay()
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }

    private fun openCard() {
        card.visibility = VISIBLE
        window.alpha = 0f
        window.animate().alpha(1f).setStartDelay(0L).setDuration((FADE_IN_MS * speed.forAnimators).toLong()).start()
        val scene = FolderScene(card, FolderIconPlace.of(folder, card), card.cornerPx, card)
        opening = FolderOpening.of(animation, scene).also {
            it.prepare()
            it.open((it.openMs * speed.forAnimators).toLong()) { postDelayed(close, HOLD_MS) }
        }
    }

    private fun closeCard() {
        val from = opening ?: return
        opening = null
        val closeMs = from.closeMs * speed.forAnimators
        window.animate().alpha(0f).setStartDelay((closeMs * FADE_AFTER).toLong())
            .setDuration((closeMs * (1f - FADE_AFTER)).toLong()).start()
        closing = from.close(closeMs.toLong()).apply {
            doOnEnd {
                closing = null
                card.rest()
                postDelayed(open, PAUSE_MS)
            }
            start()
        }
    }

    // Whatever it is in the middle of, back to the page at rest.
    private fun stop() {
        window.animate().cancel()
        closing?.end()
        opening?.close(0L)?.apply { start() }?.end()
        opening = null
        removeCallbacks(open)
        removeCallbacks(close)
        card.rest()
    }

    private companion object {
        const val IDLE_MS = 700L
        const val HOLD_MS = 1000L
        const val PAUSE_MS = 1000L
        const val FADE_IN_MS = 100L
        const val FADE_AFTER = 0.45f
    }
}
