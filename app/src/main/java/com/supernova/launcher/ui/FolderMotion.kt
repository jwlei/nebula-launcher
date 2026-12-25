package com.supernova.launcher.ui

import android.view.View
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.PopupFolderBinding

// Nebula: how a folder's window opens.
class FolderMotion(val animation: FolderAnimation = FolderAnimation.GROW) {
    companion object {
        fun of(prefs: LauncherPrefs): FolderMotion = FolderMotion(FolderAnimation.of(prefs))
    }

    fun opening(binding: PopupFolderBinding, anchor: View, cornerPx: Float): FolderOpening {
        val card = binding.folderCard
        return FolderOpening.of(animation, FolderScene(card, FolderIconPlace.of(anchor, card), cornerPx))
    }
}
