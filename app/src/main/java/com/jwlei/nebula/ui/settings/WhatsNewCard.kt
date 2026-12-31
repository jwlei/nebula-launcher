package com.jwlei.nebula.ui.settings

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.databinding.ItemSettingWhatsNewBinding
import com.jwlei.nebula.ui.LauncherViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Nebula: the first row of Settings' main list after an update (under
// UpdateGuideCard; the Theme tab has neither), saying there is a What's new to
// read. Opened or dismissed once, here or in About, it is gone until the next
// release or test build (UsageKeys.whatsNewSeen). Like LockButtons it stands
// outside the cards, untitled, so search and group labels pass it by.
class WhatsNewCard(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val scope: CoroutineScope,
    private val open: () -> Unit,
    // It came or went: the list is to look again.
    private val onChanged: () -> Unit
) : OwnRow() {
    override val title: Int = 0
    override val visibleIf: (LauncherPrefs) -> Boolean = { heading != null }

    // "What's new in 0.3.6.1", while there is one to read.
    private var heading: String? = null

    init {
        scope.launch {
            val release = withContext(Dispatchers.IO) { AboutLinks.releaseNotes(context) } ?: return@launch
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            val updated = info.lastUpdateTime > info.firstInstallTime
            if (!isUnread(release.order, viewModel.whatsNewSeen(), updated)) return@launch
            heading = AboutLinks.whatsNewTitle(context, release)
            onChanged()
        }
    }

    fun seen() {
        heading = null
        onChanged()
        scope.launch {
            val release = withContext(Dispatchers.IO) { AboutLinks.releaseNotes(context) } ?: return@launch
            viewModel.setWhatsNewSeen(release.order)
        }
    }

    override val viewType: Int = WHATS_NEW
    override val inCard: Boolean = false

    override fun holder(inflater: LayoutInflater, parent: ViewGroup): RecyclerView.ViewHolder =
        Holder(ItemSettingWhatsNewBinding.inflate(inflater, parent, false))

    override fun bind(holder: RecyclerView.ViewHolder, prefs: LauncherPrefs) = (holder as Holder).bind(this)

    class Holder(private val binding: ItemSettingWhatsNewBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: WhatsNewCard) {
            binding.whatsNewCardTitle.text = item.heading
            binding.whatsNewCard.setOnClickListener { item.open() }
            binding.whatsNewDismiss.setOnClickListener { item.seen() }
        }
    }

    companion object {
        // By ReleaseNotes.Release.order. seen: the last one read or dismissed. Someone new to Nebula
        // has nothing to compare with, so a first install shows none.
        fun isUnread(release: Long, seen: Long?, updated: Boolean): Boolean =
            if (seen == null) updated else release > seen
    }
}
