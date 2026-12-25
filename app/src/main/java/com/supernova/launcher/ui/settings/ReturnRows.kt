package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.ui.HomeStepsBack
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.ReturningHome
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

    fun returningHome(viewModel: LauncherViewModel, rows: MotionChoiceSheet.Rows): SettingItem = rows.choice(
        R.string.returning_home, ChoicePreview.Return, { ReturningHome.of(it) }, { EnumLabels.of(it) }
    ) { kind -> viewModel.editDrawerExtras { copy(returningHome = kind) } }
        .searchableBy(R.string.returning_home_keywords)

    fun onlyUnlocked(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.returning_only_unlocked,
        get = { DrawerExtras.of(it).returningOnlyUnlocked },
        set = { on -> viewModel.editDrawerExtras { copy(returningOnlyUnlocked = on) } },
        subtitle = R.string.returning_only_unlocked_summary
    ).waitsOn(R.string.returning_home) { ReturningHome.of(it) == ReturningHome.NONE }.nested()
}
