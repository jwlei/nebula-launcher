package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.databinding.ActivitySettingsBinding
import com.supernova.launcher.ui.LauncherViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Nebula: a card on top of Settings after an update, saying there is a What's
// new to read. Opened or dismissed once, here or in About, it is gone until the
// next release (UsageKeys.whatsNewSeen).
internal class WhatsNewCard(
    private val binding: ActivitySettingsBinding,
    private val viewModel: LauncherViewModel,
    private val scope: CoroutineScope,
    private val open: () -> Unit
) {
    private val context: Context get() = binding.root.context
    private var unread: Long? = null

    // Whether one of the two main lists is showing, not a page or a search.
    var onMainList = false
        set(value) {
            field = value
            show()
        }

    init {
        binding.whatsNewCard.setOnClickListener { open() }
        binding.whatsNewDismiss.setOnClickListener { seen() }
        scope.launch {
            val release = withContext(Dispatchers.IO) { AboutLinks.releaseNotes(context) } ?: return@launch
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            val updated = info.lastUpdateTime > info.firstInstallTime
            if (!isUnread(release.code, viewModel.whatsNewSeen(), updated)) return@launch
            val version = ReleaseNotes.versionOf(info.versionName.orEmpty())
            binding.whatsNewCardTitle.text = context.getString(R.string.about_whats_new_title, version)
            unread = release.code
            show()
        }
    }

    fun seen() {
        unread = null
        show()
        scope.launch {
            val release = withContext(Dispatchers.IO) { AboutLinks.releaseNotes(context) } ?: return@launch
            viewModel.setWhatsNewSeen(release.code)
        }
    }

    private fun show() {
        binding.whatsNewBox.isVisible = onMainList && unread != null
    }

    companion object {
        // seen: the last release read or dismissed. Someone new to Nebula
        // has nothing to compare with, so a first install shows none.
        fun isUnread(release: Long, seen: Long?, updated: Boolean): Boolean =
            if (seen == null) updated else release > seen
    }
}
