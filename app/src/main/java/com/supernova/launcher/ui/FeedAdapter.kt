package com.supernova.launcher.ui

import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.isNotEmpty
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.AppFormat
import com.supernova.launcher.R
import com.supernova.launcher.databinding.ItemFeedCalendarBinding
import com.supernova.launcher.databinding.ItemFeedContactsBinding
import com.supernova.launcher.databinding.ItemFeedCustomBinding
import com.supernova.launcher.databinding.ItemFeedEmptyBinding
import com.supernova.launcher.databinding.ItemFeedMediaBinding
import com.supernova.launcher.feed.CalendarCardSource
import com.supernova.launcher.feed.ContactsCardSource
import com.supernova.launcher.feed.FeedCard
import com.supernova.launcher.feed.FeedOrder
import com.supernova.launcher.feed.MediaCardSource
import com.supernova.launcher.feed.MediaCommand
import com.supernova.launcher.runLogged
import com.supernova.launcher.widget.CalendarEvents

// Renders the feed pane's card list. One view type per card kind; the list is
// tiny (a handful of cards), so submits rebuild wholesale and the pane's
// itemAnimator is null - no diffing, no cross-fades, no churn. Nebula: but for
// a ready-made card's news, which binds that card alone (submit).
class FeedAdapter(
    private val callbacks: Callbacks,
    // Custom cards render through the shared binder (feed, drawer and search
    // draw the same card); its callbacks carry the launch and menu routes.
    private val cardBinder: CardViewBinder
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    class Callbacks(
        val onGrantCalendar: () -> Unit,
        val onGrantContacts: () -> Unit,
        val onOpenEvent: (CalendarEvents.Event) -> Unit,
        val onOpenContact: (ContactsCardSource.Starred, View) -> Unit,
        val onFeedSettings: () -> Unit,
        val emptyPage: EmptyPage
    )

    // The empty page's two kinds of card, and a ready-made card turned on by
    // its order key.
    class EmptyPage(
        val onAddWidget: () -> Unit,
        val onAddShortcuts: () -> Unit,
        val onShowBuiltIn: (String) -> Unit
    )

    // key and group place a card in the user's order (FeedOrder); the
    // footer and the empty page have neither and never move.
    sealed class Row(val key: String?) {
        data class Media(val state: MediaCardSource.MediaState.Playing) : Row(FeedOrder.MEDIA)
        data class CalendarRow(val state: CalendarCardSource.CalendarState) : Row(FeedOrder.CALENDAR)
        data class Contacts(val state: ContactsCardSource.ContactsState) : Row(FeedOrder.CONTACTS)
        data class Custom(val card: FeedCard) : Row(card.id)
        // No card at all: the page explains itself. readyMade holds the
        // order keys of the built-in cards that are turned off.
        // Nebula: and media's while it has no access. quiet, those turned on
        // with nothing to show.
        data class Empty(val readyMade: List<String>, val quiet: List<String> = emptyList()) : Row(null)
    }

    private val rows = ArrayList<Row>()

    // The rows as shown, in order: what a move up or down is measured
    // against.
    val rowsShown: List<Row> get() = rows

    // A card dragged past a neighbour: the two change places on screen.
    // The order is stored when the card is let go.
    fun moveRow(from: Int, to: Int) {
        if (from !in rows.indices || to !in rows.indices || from == to) return
        rows.add(to, rows.removeAt(from))
        notifyItemMoved(from, to)
    }

    // Resolved style ints, applied at bind time (binds are rare: feed-open
    // and source emissions only).
    private var cardColor: Int = CardViewBinder.DEFAULT_CARD_COLOR
    private var textColor: Int = Color.WHITE
    private var accentColor: Int = Color.WHITE
    // Add card sits on the pane's dim, not on a card.
    private var paneTextColor: Int = Color.WHITE
    private var outline = com.supernova.launcher.ui.theme.SurfaceBorder.Outline.NONE

    // Shown rows are bound again, so a color picked while the pane stays
    // open (Settings over it) reaches the cards already on screen.
    @Suppress("NotifyDataSetChanged")
    fun setAppearance(
        card: Int,
        text: Int,
        accent: Int,
        paneText: Int,
        outline: com.supernova.launcher.ui.theme.SurfaceBorder.Outline =
            com.supernova.launcher.ui.theme.SurfaceBorder.Outline.NONE
    ) {
        val changed = listOf(card, text, accent, paneText, outline) !=
            listOf(cardColor, textColor, accentColor, paneTextColor, this.outline)
        cardColor = card
        textColor = text
        accentColor = accent
        paneTextColor = paneText
        this.outline = outline
        cardBinder.setAppearance(card, text, accent, outline)
        if (changed && rows.isNotEmpty()) notifyDataSetChanged()
    }

    // Nebula: a play, a pause or another track bound every card again: icons
    // asked for anew, and a hosted widget taken out and put back, which ended
    // a scroll in it. Without all, only the rows that say something new are
    // bound, or every one where a card came or went.
    @Suppress("NotifyDataSetChanged")
    fun submit(newRows: List<Row>, all: Boolean = true) {
        val changed = if (all) null else changedRows(rows, newRows)
        rows.clear()
        rows.addAll(newRows)
        if (changed == null) notifyDataSetChanged() else changed.forEach(::notifyItemChanged)
    }

    override fun getItemCount(): Int = rows.size

    override fun getItemViewType(position: Int): Int = when (rows[position]) {
        is Row.Media -> TYPE_MEDIA
        is Row.CalendarRow -> TYPE_CALENDAR
        is Row.Contacts -> TYPE_CONTACTS
        is Row.Custom -> TYPE_CUSTOM
        is Row.Empty -> TYPE_EMPTY
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        density = parent.resources.displayMetrics.density
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_MEDIA -> MediaHolder(ItemFeedMediaBinding.inflate(inflater, parent, false))
            TYPE_CALENDAR -> CalendarHolder(ItemFeedCalendarBinding.inflate(inflater, parent, false))
            TYPE_CONTACTS -> ContactsHolder(ItemFeedContactsBinding.inflate(inflater, parent, false))
            TYPE_CUSTOM -> CustomHolder(ItemFeedCustomBinding.inflate(inflater, parent, false))
            else -> EmptyHolder(ItemFeedEmptyBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is Row.Media -> (holder as MediaHolder).bind(row.state)
            is Row.CalendarRow -> (holder as CalendarHolder).bind(row.state)
            is Row.Contacts -> (holder as ContactsHolder).bind(row.state)
            is Row.Custom -> (holder as CustomHolder).bind(row.card)
            is Row.Empty -> (holder as EmptyHolder).bind(row.readyMade, row.quiet)
        }
    }

    private fun tintCard(view: View) {
        (view.background?.mutate() as? GradientDrawable)?.setColor(cardColor)
        com.supernova.launcher.ui.backdrop.Backdrop.apply(view, com.supernova.launcher.ui.theme.SurfaceId.CARDS)
        com.supernova.launcher.ui.theme.SurfaceBorder
            .apply(view.background, outline, view.resources.displayMetrics.density)
    }

    private inner class MediaHolder(private val binding: ItemFeedMediaBinding) :
        RecyclerView.ViewHolder(binding.root) {

        // Nebula: the buttons take a touch a little around them too; side by
        // side, they have no gap to share.
        init {
            TouchRoom.attach(binding.root) { listOf(binding.mediaPrev, binding.mediaPlayPause, binding.mediaNext) }
        }

        fun bind(state: MediaCardSource.MediaState.Playing) {
            tintCard(binding.root)
            binding.mediaTitle.setTextColor(textColor)
            binding.mediaArtist.setTextColor(textColor)
            // Nebula: the buttons wear the card's text colour, as the title
            // does, rather than the theme's on whatever card colour was picked.
            val tint = android.content.res.ColorStateList.valueOf(textColor)
            for (button in listOf(binding.mediaPrev, binding.mediaPlayPause, binding.mediaNext)) {
                androidx.core.widget.ImageViewCompat.setImageTintList(button, tint)
            }
            binding.mediaTitle.text = state.title
            binding.mediaArtist.text = state.artist
            if (state.artwork != null) {
                binding.mediaArt.setImageBitmap(state.artwork)
                binding.mediaArt.visibility = View.VISIBLE
            } else {
                binding.mediaArt.setImageDrawable(null)
                binding.mediaArt.visibility = View.GONE
            }
            binding.mediaPlayPause.setImageResource(
                if (state.isPlaying) R.drawable.ic_media_pause else R.drawable.ic_media_play
            )
            // Nebula: says what a tap does now, as the Media widget's does.
            binding.mediaPlayPause.contentDescription = binding.root.context.getString(
                if (state.isPlaying) R.string.widget_media_pause else R.string.widget_media_resume
            )
            binding.mediaPlayPause.setOnClickListener {
                val command = if (state.isPlaying) MediaCommand.PAUSE else MediaCommand.PLAY
                runLogged("media play or pause") { command.send(state.controller) }
            }
            binding.mediaNext.setOnClickListener {
                runLogged("media next") { MediaCommand.NEXT.send(state.controller) }
            }
            binding.mediaPrev.setOnClickListener {
                runLogged("media previous") { MediaCommand.PREVIOUS.send(state.controller) }
            }
        }
    }

    private inner class CalendarHolder(private val binding: ItemFeedCalendarBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(state: CalendarCardSource.CalendarState) {
            tintCard(binding.root)
            binding.calendarHeader.setTextColor(accentColor)
            binding.calendarEvents.removeAllViews()
            when (state) {
                CalendarCardSource.CalendarState.NeedsPermission -> {
                    binding.calendarPermissionText.visibility = View.VISIBLE
                    binding.calendarPermissionText.setTextColor(textColor)
                    binding.calendarGrantButton.visibility = View.VISIBLE
                    binding.calendarGrantButton.setOnClickListener { callbacks.onGrantCalendar() }
                }
                is CalendarCardSource.CalendarState.Events -> {
                    binding.calendarPermissionText.visibility = View.GONE
                    binding.calendarGrantButton.visibility = View.GONE
                    val context = binding.root.context
                    state.events.forEach { event ->
                        val row = FadingTextView(context).apply {
                            text = eventLine(event)
                            setTextColor(textColor)
                            textSize = 14f
                            maxLines = 1
                            setPadding(0, dp(6), 0, dp(6))
                            foreground = PressScale.ripple(textColor, dp(EVENT_CORNER_DP).toFloat())
                            setOnClickListener { callbacks.onOpenEvent(event) }
                        }
                        binding.calendarEvents.addView(row)
                    }
                }
            }
        }

        // Today / Tomorrow / weekday, like the spec's event labels, then the
        // time and the title. Nebula: one running since an earlier day is
        // today's, with no time: the one it began at was that day's.
        private fun eventLine(event: CalendarEvents.Event): String {
            val context = binding.root.context
            val day = CalendarEvents.dayOf(event, System.currentTimeMillis())
            val dayText = when (day) {
                CalendarEvents.Day.RUNNING, CalendarEvents.Day.TODAY -> context.getString(R.string.today)
                CalendarEvents.Day.TOMORROW -> context.getString(R.string.tomorrow)
                CalendarEvents.Day.LATER -> AppFormat.date(context, event.beginMs, AppFormat.WEEKDAY)
            }
            val timed = !event.allDay && day != CalendarEvents.Day.RUNNING
            val time = if (timed) AppFormat.time(context, event.beginMs) else null
            val title = event.title.ifBlank { context.getString(R.string.widget_event_untitled) }
            return listOfNotNull(dayText, time, title).joinToString("  ")
        }
    }

    private inner class ContactsHolder(private val binding: ItemFeedContactsBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(state: ContactsCardSource.ContactsState) {
            tintCard(binding.root)
            binding.contactsHeader.setTextColor(accentColor)
            binding.contactsRow.removeAllViews()
            when (state) {
                ContactsCardSource.ContactsState.NeedsPermission -> {
                    binding.contactsPermissionText.visibility = View.VISIBLE
                    binding.contactsPermissionText.setTextColor(textColor)
                    binding.contactsGrantButton.visibility = View.VISIBLE
                    binding.contactsGrantButton.setOnClickListener { callbacks.onGrantContacts() }
                }
                is ContactsCardSource.ContactsState.Contacts -> {
                    binding.contactsPermissionText.visibility = View.GONE
                    binding.contactsGrantButton.visibility = View.GONE
                    val context = binding.root.context
                    val size = dp(48)
                    // Nebula: the row wraps, with the gap the tiles had.
                    binding.contactsRow.horizontalGap = dp(CONTACT_GAP_DP)
                    binding.contactsRow.verticalGap = dp(CONTACT_GAP_DP)
                    state.contacts.forEach { contact ->
                        val tile: View = if (contact.photo != null) {
                            ImageView(context).apply {
                                setImageBitmap(contact.photo)
                                scaleType = ImageView.ScaleType.CENTER_CROP
                                outlineProvider = CircleOutline
                                clipToOutline = true
                            }
                        } else {
                            TextView(context).apply {
                                text = contact.displayName.take(1).uppercase()
                                gravity = Gravity.CENTER
                                textSizeOf(R.dimen.text_title)
                                setTextColor(textColor)
                                background = GradientDrawable().apply {
                                    shape = GradientDrawable.OVAL
                                    setColor((0x33 shl 24) or (accentColor and 0xFFFFFF))
                                }
                            }
                        }
                        tile.contentDescription = contact.displayName
                        tile.foreground = PressScale.ripple(textColor, size / 2f)
                        PressScale.attach(tile)
                        tile.setOnClickListener { callbacks.onOpenContact(contact, it) }
                        binding.contactsRow.addView(tile, ViewGroup.LayoutParams(size, size))
                    }
                }
            }
        }
    }

    // A custom card's own menu (its ⋮'s), for a card put down unmoved;
    // false for any other row, whose menu the feed builds itself.
    fun openCardMenu(holder: RecyclerView.ViewHolder, at: android.graphics.PointF?): Boolean {
        val custom = holder as? CustomHolder
        val card = custom?.card
        return card != null && cardBinder.openMenu(custom.binding, card, at)
    }

    // Nebula: the feed's menus: a ready-made card's opens as a custom
    // card's does, and the one up goes for a card picked up (FeedCardOrder).
    val menus: CardMenus? get() = cardBinder.menus

    private inner class CustomHolder(val binding: ItemFeedCustomBinding) :
        RecyclerView.ViewHolder(binding.root) {

        var card: FeedCard? = null
            private set

        fun bind(card: FeedCard) {
            this.card = card
            cardBinder.bind(binding, card)
        }
    }

    private inner class EmptyHolder(private val binding: ItemFeedEmptyBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(readyMade: List<String>, quiet: List<String>) {
            val muted = (0xD9 shl 24) or (paneTextColor and 0xFFFFFF)
            binding.feedEmptyTitle.setTextColor(paneTextColor)
            binding.feedEmptyText.setTextColor(muted)
            binding.feedEmptyReadyLabel.setTextColor(muted)
            binding.feedEmptySettings.setTextColor(paneTextColor)
            binding.feedEmptySettings.setOnClickListener { callbacks.onFeedSettings() }
            // The two choices sit on card plates, in the cards' colours.
            for (choice in listOf(binding.feedEmptyWidget, binding.feedEmptyShortcuts)) tintCard(choice)
            binding.feedEmptyWidgetTitle.setTextColor(textColor)
            binding.feedEmptyShortcutsTitle.setTextColor(textColor)
            val cardMuted = (0xB3 shl 24) or (textColor and 0xFFFFFF)
            binding.feedEmptyWidgetText.setTextColor(cardMuted)
            binding.feedEmptyShortcutsText.setTextColor(cardMuted)
            binding.feedEmptyWidget.setOnClickListener { callbacks.emptyPage.onAddWidget() }
            binding.feedEmptyShortcuts.setOnClickListener { callbacks.emptyPage.onAddShortcuts() }
            val flow = binding.feedEmptyReady
            val context = binding.root.context
            flow.removeAllViews()
            readyMade.forEach { key ->
                val label = BUILT_IN_LABELS[key] ?: return@forEach
                flow.addView(
                    CardViewBinder.pill(context, null, context.getString(label), paneTextColor) {
                        callbacks.emptyPage.onShowBuiltIn(key)
                    }
                )
            }
            val any = flow.isNotEmpty()
            // Nebula: a ready-made card tapped on whose source turns out
            // empty says so, where its button was.
            val notes = quiet.mapNotNull { key ->
                BUILT_IN_LABELS[key]?.let { context.getString(R.string.feed_ready_made_quiet, context.getString(it)) }
            }
            binding.feedEmptyQuiet.text = notes.joinToString("\n")
            binding.feedEmptyQuiet.setTextColor(muted)
            binding.feedEmptyQuiet.visibility = if (notes.isEmpty()) View.GONE else View.VISIBLE
            binding.feedEmptyReadyLabel.visibility = if (any || notes.isNotEmpty()) View.VISIBLE else View.GONE
            flow.visibility = if (any) View.VISIBLE else View.GONE
        }
    }

    private object CircleOutline : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            outline.setOval(0, 0, view.width, view.height)
        }
    }

    private var density = 1f

    private fun dp(value: Int): Int = (value * density).toInt()

    companion object {
        private const val TYPE_MEDIA = 0
        private const val TYPE_CALENDAR = 1
        private const val TYPE_CONTACTS = 2
        private const val TYPE_CUSTOM = 3
        private const val TYPE_EMPTY = 5
        private const val EVENT_CORNER_DP = 8
        private const val CONTACT_GAP_DP = 10

        // The places of the rows that differ, or null where the cards
        // themselves do, or their order.
        fun changedRows(old: List<Row>, new: List<Row>): List<Int>? =
            if (old.map { it.key } != new.map { it.key }) null else new.indices.filter { old[it] != new[it] }

        // The ready-made cards as the empty page names them.
        val BUILT_IN_LABELS = mapOf(
            FeedOrder.MEDIA to R.string.cards_media_title,
            FeedOrder.CALENDAR to R.string.feed_calendar_title,
            FeedOrder.CONTACTS to R.string.feed_contacts_title
        )
    }
}
