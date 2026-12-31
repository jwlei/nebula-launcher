package com.jwlei.nebula.ui.settings.preview

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.feed.FeedCard
import com.jwlei.nebula.feed.FeedOrder
import com.jwlei.nebula.ui.FeedAdapter
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.PrivateCards
import com.jwlei.nebula.ui.settings.SettingsCatalogue

// Nebula: the cards the Feed page's preview draws: the feed's first two that
// are on, so a card's switch shows there. A ready-made card counts by its
// switch alone, whether or not it has something to show just now.
internal object FeedPreviewCards {

    private const val SHOWN = 2

    fun shown(prefs: LauncherPrefs, order: List<String>, cards: List<FeedCard>): List<FeedOrder.Entry> =
        FeedOrder.layout(order, PrivateCards.shown(prefs, cards), switchedOn(prefs)).take(SHOWN)

    private fun switchedOn(prefs: LauncherPrefs): Set<String> = setOfNotNull(
        FeedOrder.MEDIA.takeIf { prefs.feed.feedShowMedia },
        FeedOrder.CALENDAR.takeIf { prefs.feed.feedShowCalendar },
        FeedOrder.CONTACTS.takeIf { prefs.feed.feedShowContacts }
    )

    // Their names, as the page's rows have them; with no card on, sample
    // ones, so the cards' style still has something to show on.
    fun names(context: Context, viewModel: LauncherViewModel): List<String> =
        shown(viewModel.state.value.prefs, viewModel.feedOrder(), viewModel.feedCards())
            .map { name(context, it) }
            .ifEmpty { context.resources.getStringArray(R.array.sample_apps).take(SHOWN) }

    private fun name(context: Context, entry: FeedOrder.Entry): String {
        val card = entry.card ?: return context.getString(FeedAdapter.BUILT_IN_LABELS.getValue(entry.key))
        return card.name.ifBlank { SettingsCatalogue.cardFallbackName(context, card) }
    }
}
