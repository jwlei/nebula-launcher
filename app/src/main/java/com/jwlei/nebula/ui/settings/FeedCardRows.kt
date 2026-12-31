package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.feed.FeedCard
import com.jwlei.nebula.feed.FeedOrder
import com.jwlei.nebula.ui.LauncherViewModel

// Nebula: the Feed page's cards, the user's and the ready-made ones among
// them, listed as the feed orders them (FeedOrder.listed), each with its
// switch; then Add card, and how to move one, which is done in the feed.
internal class FeedCardRows(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val actions: SettingsCatalogue.Actions,
    private val rows: SettingsCatalogue.Rows
) {

    fun all(): List<SettingItem> {
        val cards = FeedOrder.listed(viewModel.feedOrder(), viewModel.feedCards())
            .flatMap { entry -> entry.card?.let { listOf(custom(it)) } ?: readyMade(entry.key) }
        return (cards + add() + orderNote()).map { row -> row.waitsOn(R.string.feed_show) { !it.feed.feedEnabled } }
    }

    // One of the user's: a tap on the row opens its editor.
    private fun custom(card: FeedCard): SettingItem = SettingItem.Toggle(
        0,
        get = { viewModel.feedCards().firstOrNull { it.id == card.id }?.enabled ?: false },
        set = { on -> viewModel.upsertFeedCard(card.copy(enabled = on)) },
        titleText = card.name.ifBlank { SettingsCatalogue.cardFallbackName(context, card) },
        subtitleText = { SettingsCatalogue.cardSummary(context, card) },
        onOpen = { actions.editCard(card) }
    )

    private fun readyMade(key: String): List<SettingItem> = when (key) {
        FeedOrder.MEDIA -> listOf(media(), mediaAccess())
        FeedOrder.CALENDAR -> listOf(calendar())
        FeedOrder.CONTACTS -> listOf(contacts())
        else -> emptyList()
    }

    private fun media(): SettingItem = SettingItem.Toggle(
        R.string.cards_media_title,
        subtitle = R.string.feed_show_media,
        get = { it.feed.feedShowMedia },
        set = { viewModel.set(Pref.feedShowMedia, it) }
    )

    // Honest note when the media card can't work: notification access gates
    // getActiveSessions, same as badges.
    private fun mediaAccess(): SettingItem =
        rows.needsNotificationAccess(R.string.feed_media_needs_access_summary) {
            it.feed.feedEnabled && it.feed.feedShowMedia
        }

    private fun calendar(): SettingItem = SettingItem.Toggle(
        R.string.feed_calendar_title,
        subtitle = R.string.feed_show_calendar,
        get = { it.feed.feedShowCalendar },
        set = { enabled ->
            viewModel.set(Pref.feedShowCalendar, enabled)
            if (enabled) actions.onFeedCalendarEnabled()
        }
    )

    private fun contacts(): SettingItem = SettingItem.Toggle(
        R.string.feed_contacts_title,
        subtitle = R.string.feed_show_contacts,
        get = { it.feed.feedShowContacts },
        set = { enabled ->
            viewModel.set(Pref.feedShowContacts, enabled)
            if (enabled) actions.onFeedContactsEnabled()
        }
    )

    private fun add(): SettingItem = SettingItem.Row(
        R.string.cards_add,
        subtitle = { context.getString(R.string.cards_add_summary) },
        onClick = actions.addCard
    ).describedBy(R.string.cards_add_summary)

    private fun orderNote(): SettingItem = SettingItem.Row(
        R.string.cards_order_note,
        onClick = {},
        look = SettingItem.RowLook(end = 0, role = SettingItem.RowRole.NOTICE)
    )
}

// Nebula: gone with the feed's bar; greyed with the feed.
internal fun SettingItem.underFeedBar(): SettingItem =
    hiddenWhen { needsOn(R.string.feed_search_show, !it.feed.feedShowSearch) }
        .waitsOn(R.string.feed_show) { !it.feed.feedEnabled }
