package com.supernova.launcher.ui.settings

import android.graphics.Color
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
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
        init {
            // The icon's violet for the tile's shadow, as the logo's glow.
            binding.aboutTile.outlineSpotShadowColor = TILE_SHADOW
            binding.aboutTile.outlineAmbientShadowColor = TILE_SHADOW
            binding.aboutVersion.setOnClickListener { AboutLinks.copyDeviceDetails(it.context) }
            binding.aboutVersion.setOnLongClickListener {
                AboutLinks.copyDeviceDetails(it.context)
                true
            }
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
