package com.jwlei.nebula

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.lifecycleScope
import com.jwlei.nebula.data.UsageKeys
import com.jwlei.nebula.data.nebulaUsageStore
import com.jwlei.nebula.onboarding.UpdateGuide
import com.jwlei.nebula.onboarding.UpdateGuideActivity
import com.jwlei.nebula.onboarding.UpdateGuideState
import kotlinx.coroutines.launch

// Nebula: opens the "Finish updating" guide in a debug build, as nothing turns
// it on yet. With a state of its own:
//   adb shell am start -n com.jwlei.nebula.debug/com.jwlei.nebula.UpdateGuideDebugActivity
//     --ez home true --ez notifications true --ez accessibility true --ez admin true
//     --es widgets RESTORED (or WAITING)
// or, with --ez updated true, as the update itself will: the marker is set, and
// the home screen opens the guide with what it reads off this phone.
class UpdateGuideDebugActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val updated = on("updated")
        val state = UpdateGuideState(
            wasHome = on("home"),
            hadNotificationAccess = on("notifications"),
            hadAccessibility = on("accessibility"),
            hadDeviceAdmin = on("admin"),
            widgets = UpdateGuide.OwnWidgets.valueOf(intent.getStringExtra("widgets") ?: "NONE")
        )
        lifecycleScope.launch {
            nebulaUsageStore.edit {
                if (updated) it[UsageKeys.updatedAcrossRename] = true else it.remove(UsageKeys.updatedAcrossRename)
                if (updated) it.remove(UsageKeys.updateGuide) else it[UsageKeys.updateGuide] = UpdateGuide.encode(state)
            }
            val opens = if (updated) LauncherActivity::class.java else UpdateGuideActivity::class.java
            startActivity(Intent(this@UpdateGuideDebugActivity, opens))
            finish()
        }
    }

    private fun on(extra: String): Boolean = intent.getBooleanExtra(extra, false)
}
