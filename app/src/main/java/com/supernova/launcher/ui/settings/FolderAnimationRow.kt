package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.ui.FolderAnimation
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.editDrawerExtras

// Nebula: Folder animation, the same row on the Animations page and in the
// Folders page's folder window: its picker plays each one on a folder of its
// own (FolderPreviewView).
internal object FolderAnimationRow {

    fun of(context: Context, viewModel: LauncherViewModel, pickChoice: (Choice) -> Unit): SettingItem =
        MotionChoiceSheet.Rows(context, viewModel, pickChoice).choice(
            R.string.folder_animation, ChoicePreview.Folder, FolderAnimation::of, { EnumLabels.of(it) }
        ) { picked -> viewModel.editDrawerExtras { copy(folderAnimation = picked) } }
}
