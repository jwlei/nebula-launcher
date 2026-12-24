package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import com.supernova.launcher.R
import com.supernova.launcher.databinding.ItemFeedCustomBinding
import com.supernova.launcher.widget.SupernovaWidgetHostView
import com.supernova.launcher.feed.FeaturedType
import com.supernova.launcher.feed.FeedCard

// Renders a custom card into item_feed_custom: its name (none for an
// unnamed card), a large featured tile (or hosted widget), then
// wrapping icon+label action pills. The menu is a long-press. One binder per
// surface (feed, drawer, search, editor preview) so each can route launches
// and the menu its own way; the look is identical everywhere.
class CardViewBinder(
    private val callbacks: Callbacks,
    // Whether a long-press on the card opens its menu. The feed says no:
    // there a long-press picks the card up to move it, and the menu opens
    // when it is let go where it was (FeedCardOrder).
    private val longPressMenu: Boolean = true
) {

    class Callbacks(
        // type APP/SHORTCUT; target uses the gesture payload encodings.
        val onLaunchTarget: (FeaturedType, String, View) -> Unit,
        // Hosted widget view for a WIDGET featured card, or null when the id
        // is unbound (post-restore) - the card then shows nothing featured.
        val widgetView: (Int) -> View?,
        val iconForTarget: (String) -> Drawable?,
        // App / shortcut label for a target, used for the featured tile and
        // as the header fallback for an unnamed card.
        val labelForTarget: (String) -> String?,
        // The long-press menu; null for none (the previews).
        // The card's menu, at the point it was asked for (window
        // coordinates), or null for a surface that has none.
        val onMenu: ((FeedCard, View, android.graphics.PointF) -> Unit)?,
        // Nebula: the surface's menus (CardMenus): for its other rows too
        // (the feed's ready-made cards), and to put the one up away (a card
        // picked up to move). None on a surface with no menus.
        val menus: CardMenus? = null
    )

    // The room one card has on this surface (the list's whole box and its
    // padding), for a "Fullscreen" widget card. Only the feed sets it;
    // everywhere else such a card keeps its stepper height. Null or empty
    // (not laid out yet) also means the stepper height; the feed binds again
    // once it has a size.
    var fillSpace: (() -> com.supernova.launcher.feed.CardFill.Box?)? = null

    // Nebula: the targets left off a card, a private app's (PrivateCards).
    // Only off what is drawn: the menu gets the card whole, as Edit and
    // Fullscreen write it back.
    var hidesTarget: (String) -> Boolean = { false }

    private var cardColor: Int = DEFAULT_CARD_COLOR
    private var textColor: Int = Color.WHITE
    private var accentColor: Int = Color.WHITE

    private var outline = com.supernova.launcher.ui.theme.SurfaceBorder.Outline.NONE

    fun setAppearance(
        card: Int,
        text: Int,
        accent: Int,
        outline: com.supernova.launcher.ui.theme.SurfaceBorder.Outline =
            com.supernova.launcher.ui.theme.SurfaceBorder.Outline.NONE
    ) {
        this.outline = outline
        cardColor = card
        textColor = text
        accentColor = accent
    }

    fun inflate(parent: ViewGroup): ItemFeedCustomBinding =
        ItemFeedCustomBinding.inflate(LayoutInflater.from(parent.context), parent, false)

    fun bind(binding: ItemFeedCustomBinding, card: FeedCard) {
        val context = binding.root.context
        val featuredLabel = card.featuredTarget?.let { target ->
            if (FeaturedType.fromName(card.featuredType) == FeaturedType.WIDGET) null
            else callbacks.labelForTarget(target)
        }
        bindHeader(binding, card)
        val hasFeatured = bindFeatured(binding, card, featuredLabel)
        bindLongPress(binding, card)
        val hasActions = bindActions(binding, card)
        binding.customActions.visibility = if (hasActions) View.VISIBLE else View.GONE
        // A name with nothing under it needs no gap below it.
        (binding.cardHeader.layoutParams as? ViewGroup.MarginLayoutParams)?.bottomMargin =
            if (hasFeatured || hasActions) context.resources.getDimensionPixelSize(R.dimen.space_ms) else 0
        (binding.customActions.layoutParams as? ViewGroup.MarginLayoutParams)?.topMargin =
            if (hasFeatured) context.resources.getDimensionPixelSize(R.dimen.space_ms) else 0
        applyFill(binding, card)
    }

    // "Fullscreen": the widget is the whole screen. The row drops its
    // plate, its header and its gaps, reaches back over the list's
    // horizontal padding and takes the list's whole height, and the
    // featured box takes whatever is left of the row - so the widget is
    // the screen, the list's padding and the system bars under it
    // included. A row reused by a normal card gets its own size back.
    private fun applyFill(binding: ItemFeedCustomBinding, card: FeedCard) {
        val root = binding.root
        val margins = root.layoutParams as? ViewGroup.MarginLayoutParams
        val featured = binding.customFeatured
        val hosted = featured.getChildAt(0) as? android.appwidget.AppWidgetHostView
        val box = fillSpace?.takeIf { card.fillPage }?.invoke()?.takeIf { it.width > 0 && it.height > 0 }
        (hosted as? SupernovaWidgetHostView)?.let {
            it.squareCorners = box != null
            // Whatever the pull left on it: the feed sets it again on the
            // next layout if this card is still the fullscreen one.
            it.cardInset = SupernovaWidgetHostView.CardInset()
        }
        if (hosted == null || box == null) {
            val gap = root.context.dp(CARD_GAP_DP)
            margins?.setMargins(0, gap, 0, gap)
            margins?.height = ViewGroup.LayoutParams.WRAP_CONTENT
            root.layoutParams = margins ?: root.layoutParams
            (featured.layoutParams as? LinearLayout.LayoutParams)?.let {
                it.height = ViewGroup.LayoutParams.WRAP_CONTENT
                it.weight = 0f
                featured.layoutParams = it
            }
            return
        }
        (root.background?.mutate() as? GradientDrawable)?.setColor(Color.TRANSPARENT)
        root.setPadding(0, 0, 0, 0)
        binding.cardHeader.visibility = View.GONE
        // Nothing but the widget: shortcuts a card kept from before it
        // went fullscreen are not drawn over the page.
        binding.customActions.visibility = View.GONE
        margins?.let {
            it.setMargins(-box.left, 0, -box.right, 0)
            // The list's own height. MATCH_PARENT would not do: a row's
            // match is the list less its decorations, and the first row's
            // decoration is the room it leaves for the search pill.
            // FeedFillPages keeps this true through every later layout.
            it.height = box.height
            root.layoutParams = it
        }
        (featured.layoutParams as? LinearLayout.LayoutParams)?.let {
            it.height = 0
            it.weight = 1f
            featured.layoutParams = it
        }
        hosted.layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        )
    }

    // The card's menu, against the card. False when this surface has none.
    // `at` is where the press that asked for the menu landed, in window
    // coordinates; without one the last press on this card is used, which
    // is what a long-press on another surface leaves behind.
    fun openMenu(
        binding: ItemFeedCustomBinding,
        card: FeedCard,
        at: android.graphics.PointF? = null
    ): Boolean {
        val menu = callbacks.onMenu ?: return false
        menu(card, binding.root, at ?: press)
        return true
    }

    // Nebula: this surface's menus (Callbacks.menus); null where it has none.
    val menus: CardMenus? get() = callbacks.menus

    // Where the card was last pressed, in window coordinates.
    private val press = android.graphics.PointF()

    @android.annotation.SuppressLint("ClickableViewAccessibility")
    private fun trackPress(view: View) {
        view.setOnTouchListener { pressed, event ->
            if (event.actionMasked == android.view.MotionEvent.ACTION_DOWN) {
                val location = IntArray(2).also(pressed::getLocationInWindow)
                press.set(location[0] + event.x, location[1] + event.y)
            }
            false
        }
    }

    // A long-press opens the menu where this surface wants it to. A hosted
    // widget performs the long-click itself, not the card, so it gets the
    // card's too; one widget view serves the feed and search in turn, so it
    // is set (or cleared) on every bind. Nebula: its stand-in takes a tap
    // (CardStandIn), and so the long-press with it.
    private fun bindLongPress(binding: ItemFeedCustomBinding, card: FeedCard) {
        val longPress = if (longPressMenu && callbacks.onMenu != null) {
            View.OnLongClickListener { openMenu(binding, card) }
        } else {
            null
        }
        val widget = binding.customFeatured.getChildAt(0)
            ?.takeIf { com.supernova.launcher.feed.CardItems.isWidget(card) }
        for (view in listOfNotNull(binding.root, widget)) {
            view.setOnLongClickListener(longPress)
            if (longPress == null) view.isLongClickable = false
            trackPress(view)
        }
    }

    // The plate, and a header only for a named card (its name).
    // A card with its background off is its content alone, edge to edge,
    // like a widget on the home screen. Set both ways on every bind, since
    // rows are reused.
    private fun bindHeader(binding: ItemFeedCustomBinding, card: FeedCard) {
        val framed = card.showFrame
        (binding.root.background?.mutate() as? GradientDrawable)
            ?.setColor(if (framed) cardColor else Color.TRANSPARENT)
        com.supernova.launcher.ui.backdrop.Backdrop.apply(binding.root, com.supernova.launcher.ui.theme.SurfaceId.CARDS)
        com.supernova.launcher.ui.theme.SurfaceBorder.apply(
            binding.root.background,
            if (framed) outline else com.supernova.launcher.ui.theme.SurfaceBorder.Outline.NONE,
            binding.root.resources.displayMetrics.density
        )
        // Every feed card's room (@style/FeedCard), none without the plate.
        val pad = if (framed) binding.root.resources.getDimensionPixelSize(R.dimen.space_ms) else 0
        binding.root.setPadding(pad, pad, pad, pad)
        val name = card.name.trim().takeIf { framed && it.isNotEmpty() }
        binding.cardHeader.visibility = if (name != null) View.VISIBLE else View.GONE
        // In the accent, as the built-in cards' names are.
        binding.customName.setTextColor(accentColor)
        binding.customName.text = name
    }

    private fun bindFeatured(
        binding: ItemFeedCustomBinding,
        card: FeedCard,
        featuredLabel: String?
    ): Boolean {
        val container = binding.customFeatured
        val context = container.context
        val type = FeaturedType.fromName(card.featuredType)
        val hosted = card.appWidgetId?.takeIf { type == FeaturedType.WIDGET }?.let(callbacks.widgetView)
        // Nebula: a widget already in its place stays there: taken out and put
        // back, it lost a scroll in it.
        if (hosted?.parent !== container) container.removeAllViews()
        val shown: Boolean = when (type) {
            FeaturedType.APP, FeaturedType.SHORTCUT -> {
                val target = card.featuredTarget?.takeUnless(hidesTarget)
                if (target == null) {
                    false
                } else {
                    val tile = LinearLayout(context).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        foreground = context.getDrawable(R.drawable.focus_icon)
                        // The icon's shadow falls below it, past the tile.
                        clipChildren = false
                        setOnClickListener { callbacks.onLaunchTarget(type, target, it) }
                        contentDescription = featuredLabel ?: card.name
                    }
                    val icon = ImageView(context).apply {
                        PressScale.attach(this)
                        setImageDrawable(copied(callbacks.iconForTarget(target)))
                    }
                    val size = context.dp(56)
                    tile.addView(icon, LinearLayout.LayoutParams(size, size))
                    val label = FadingTextView(context).apply {
                        text = featuredLabel
                            ?: com.supernova.launcher.data.LaunchTarget.split(target).first.substringBefore('/')
                        setTextColor(textColor)
                        textSizeOf(R.dimen.text_title)
                        typeface = MEDIUM
                        maxLines = 1
                        setPadding(context.dp(16), 0, 0, 0)
                    }
                    tile.addView(
                        label,
                        LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    )
                    container.clipChildren = false
                    container.addView(
                        tile,
                        FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                    )
                    true
                }
            }
            FeaturedType.WIDGET -> {
                if (hosted == null) {
                    // Nebula: a tap opens the card's menu, which sets the
                    // widget up again or removes the card.
                    val onTap = View.OnClickListener { openMenu(binding, card) }
                        .takeIf { callbacks.onMenu != null }
                    container.addView(
                        CardStandIn.of(context, textColor, onTap),
                        FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                    )
                    true
                } else {
                    val room = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, context.dp(card.widgetHeight)
                    )
                    hosted.placeIn(container, room)
                    true
                }
            }
            null -> false
        }
        container.visibility = if (shown) View.VISIBLE else View.GONE
        return shown
    }

    private fun bindActions(binding: ItemFeedCustomBinding, card: FeedCard): Boolean {
        val flow = binding.customActions
        flow.removeAllViews()
        val context = flow.context
        var count = 0
        card.actions.take(FeedCard.MAX_ACTIONS).filterNot { hidesTarget(it.target) }.forEach { action ->
            val type = FeaturedType.fromName(action.type) ?: return@forEach
            if (type == FeaturedType.WIDGET) return@forEach
            val label = action.label.ifBlank {
                callbacks.labelForTarget(action.target)
                    ?: com.supernova.launcher.data.LaunchTarget.split(action.target).first.substringBefore('/')
            }
            flow.addView(
                pill(context, callbacks.iconForTarget(action.target), label, textColor, tall = true) { view ->
                    callbacks.onLaunchTarget(type, action.target, view)
                }
            )
            count++
        }
        return count > 0
    }

    companion object {
        // A card's colour until the feed's style is resolved (FeedAdapter's too).
        const val DEFAULT_CARD_COLOR = 0xF0202124.toInt()

        // The gap @style/FeedCard sets above and below a card (space_sm). A
        // full-page card has none; the feed gives it this much above instead,
        // so it stands off the card before it (FeedFillPages).
        const val CARD_GAP_DP = 8

        // An icon + label pill; also the feed's suggested-shortcut chip, so
        // both read as one family. The fill is a tint of the text color and
        // the icon is a per-view copy (cached drawables share bounds).
        fun pill(
            context: Context,
            icon: Drawable?,
            label: CharSequence,
            textColor: Int,
            // Search's shortcut pills: menu and drag. Cards leave it off.
            onLongPress: ((View) -> Unit)? = null,
            // A card's actions: a full 44dp touch target, the icon larger.
            tall: Boolean = false,
            onTap: (View) -> Unit
        ): View {
            val pill = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = (context.getDrawable(R.drawable.bg_card_chip)?.mutate() as? GradientDrawable)
                    ?.apply { setColor((0x26 shl 24) or (textColor and 0xFFFFFF)) }
                foreground = context.getDrawable(R.drawable.ripple_icon)
                val pad = context.dp(if (tall) 8 else 6)
                setPadding(if (icon != null) context.dp(8) else context.dp(14), pad, context.dp(14), pad)
                if (tall) minimumHeight = context.dp(44)
                // An app icon's shadow falls outside it, into the padding.
                clipChildren = false
                clipToPadding = false
                contentDescription = label
                setOnClickListener { onTap(it) }
                onLongPress?.let { longPress ->
                    setOnLongClickListener {
                        longPress(it)
                        true
                    }
                }
            }
            if (icon != null) {
                val iconView = ImageView(context).apply { setImageDrawable(copied(icon)) }
                val size = context.dp(if (tall) 28 else 22)
                pill.addView(iconView, LinearLayout.LayoutParams(size, size).apply {
                    marginEnd = context.dp(8)
                })
            }
            pill.addView(
                FadingTextView(context).apply {
                    text = label
                    setTextColor(textColor)
                    textSize = 14f
                    maxLines = 1
                },
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
            return pill
        }

        private val MEDIUM = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)

        private fun copied(icon: Drawable?): Drawable? =
            icon?.constantState?.newDrawable()?.mutate() ?: icon

    }
}

private fun View.placeIn(container: ViewGroup, room: ViewGroup.LayoutParams) {
    if (parent === container) {
        layoutParams = room
    } else {
        (parent as? ViewGroup)?.removeView(this)
        container.addView(this, room)
    }
}
