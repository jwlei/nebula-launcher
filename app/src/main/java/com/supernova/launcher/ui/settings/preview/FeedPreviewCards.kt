package com.supernova.launcher.ui.settings.preview

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.feed.FeedCard
import com.supernova.launcher.feed.FeedOrder
import com.supernova.launcher.ui.FeedAdapter
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.PrivateCards
import com.supernova.launcher.ui.settings.SettingsCatalogue

// Nebula: the cards the Feed page's preview draws: the feed's first two that
// are on, so a card's switch shows there. A ready-made card counts by its
// switch alone, whether or not it has something to show just now.
internal object FeedPreviewCards {

    private const val SHOWN = 2

    fun shown(prefs: LauncherPrefs, order: List<String>, cards: List<FeedCard>): List<FeedOrder.Entry> =
        FeedOrder.layout(order, PrivateCards.shown(prefs, cards), switchedOn(prefs)).take(SHOWN)

    private fun switchedOn(prefs: LauncherPrefs): Set<String> = setOfNotNull(
        FeedOrder.MEDIA.takeIf { prefs.feedShowMedia },
        FeedOrder.CALENDAR.takeIf { prefs.feedShowCalendar },
        FeedOrder.CONTACTS.takeIf { prefs.feedShowContacts }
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
