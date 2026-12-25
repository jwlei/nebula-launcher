package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.ui.HomeStepsBack
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.editDrawerExtras

// Nebula: the Animations page's rows for what the home screen itself does
// behind an app that opens and on the way back (ui/HomeMotion).
internal object ReturnRows {

    fun homeStepsBack(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.home_steps_back,
        get = HomeStepsBack::isOn,
        set = { on -> viewModel.editDrawerExtras { copy(homeStepsBack = on) } },
        subtitle = R.string.home_steps_back_summary
    ).searchableBy(R.string.home_steps_back_keywords)
}
