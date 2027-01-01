package com.jwlei.nebula.ui

import android.content.Context
import android.widget.Toast
import androidx.core.content.edit
import com.jwlei.nebula.R
import com.jwlei.nebula.ui.settings.OffSwitch

// Nebula: said once ever, as an icon held on the drawer's Home screen plate
// (HomeDropMark) goes on to the home screen after the wait: let go there, it is
// added at once. Never to someone who has done that already.
internal object PlateHint {

    private const val KEY = "home_plate_hint"

    fun sayOnce(context: Context) {
        if (!learn(context)) return
        val said = context.getString(R.string.home_plate_hint, context.getString(R.string.settings_section_home))
        PillToast.makeText(context, said, Toast.LENGTH_LONG).show()
    }

    // Known from here on; whether it was news.
    fun learn(context: Context): Boolean {
        val state = context.getSharedPreferences(OffSwitch.UI_STATE_PREFS, Context.MODE_PRIVATE)
        if (state.getBoolean(KEY, false)) return false
        state.edit { putBoolean(KEY, true) }
        return true
    }
}
