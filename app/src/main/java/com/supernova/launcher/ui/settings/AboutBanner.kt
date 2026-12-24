package com.supernova.launcher.ui.settings

import android.content.Context
import android.graphics.Color
import android.os.SystemClock
import android.view.View
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.SupernovaApp
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.ItemSettingAboutBannerBinding

// Nebula: the top of Settings > About: the app icon as a large tile, the
// name, and the version as a chip in place of upstream's Version row. Like a
// Preview it stands outside the cards, with no title of its own, so search
// and group labels pass it by.
class AboutBanner : SettingItem() {
    override val title: Int = 0
    override val visibleIf: (LauncherPrefs) -> Boolean = { true }

    class Holder(private val binding: ItemSettingAboutBannerBinding) : RecyclerView.ViewHolder(binding.root) {
        private val taps = AboutTaps()

        init {
            // Five taps on the icon: a word of thanks. Not a button to a
            // screen reader, which would promise something to do.
            binding.aboutTile.setOnClickListener { tapped(it.context, taps.tap(SystemClock.uptimeMillis())) }
            binding.aboutTile.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            // The icon's violet for the tile's shadow, as the logo's glow.
            binding.aboutTile.outlineSpotShadowColor = TILE_SHADOW
            binding.aboutTile.outlineAmbientShadowColor = TILE_SHADOW
            binding.aboutVersion.setOnClickListener { AboutLinks.copyDeviceDetails(it.context) }
            binding.aboutVersion.setOnLongClickListener {
                AboutLinks.copyDeviceDetails(it.context)
                true
            }
        }

        // The one before is taken down, so a quick finger reads the latest.
        private var said: Toast? = null

        private fun tapped(context: Context, left: Int) {
            said?.cancel()
            said = null
            if (left == 0) return thank(context)
            if (!AboutTaps.says(left)) return
            val text = context.resources.getQuantityString(R.plurals.about_egg_taps_left, left, left)
            said = Toast.makeText(context, text, Toast.LENGTH_SHORT).also { it.show() }
        }

        private fun thank(context: Context) {
            MaterialAlertDialogBuilder(context)
                .setTitle(R.string.about_egg_title)
                .setMessage(R.string.about_egg_message)
                .setPositiveButton(R.string.about_egg_close, null)
                .show()
        }

        fun bind() {
            val version = SupernovaApp.versionLabel(binding.root.context)
            binding.aboutVersionText.text = version
            // Spoken as the Version row was: "Version", then the number.
            binding.aboutVersion.contentDescription =
                binding.root.context.getString(com.supernova.launcher.R.string.about_version) + ", " + version
            binding.aboutVersion.isVisible = version != null
        }
    }

    private companion object {
        val TILE_SHADOW = Color.rgb(0x59, 0x2A, 0xCB)
    }
}
