package com.jwlei.nebula.ui

import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.jwlei.nebula.R
import com.jwlei.nebula.appGraph
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.ui.theme.AccentTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

// Nebula: Open in split screen, a row an app's long-press menu can have.
// Android splits the screen only between two screens that can both be in a
// half, which the home screen can't: this one opens, asks for the app beside
// it, which splits them, and lists the apps for its own half. The one picked
// opens in this half and this closes.
class SplitScreenActivity : AppCompatActivity() {

    private val viewModel: LauncherViewModel by viewModels { LauncherViewModel.Factory(appGraph) }
    private val first: ComponentName? by lazy {
        intent.getStringExtra(EXTRA_FIRST)?.let(ComponentName::unflattenFromString)
    }
    private var sheet: android.app.Dialog? = null
    private var split = false
    private var picked = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = first
        if (app == null) {
            finish()
            return
        }
        AccentTheme.apply(this, runBlocking { appGraph.preferences.flow.first() })
        // Not again when it is drawn anew for its half.
        split = savedInstanceState != null
        if (split) listApps(app) else window.decorView.postDelayed(::splitNow, ENTER_LIMIT_MS)
    }

    // Asked for while this screen was still opening, the system left both
    // halves black.
    override fun onEnterAnimationComplete() {
        super.onEnterAnimationComplete()
        splitNow()
    }

    private fun splitNow() {
        if (split || isFinishing || isDestroyed) return
        val app = first ?: return
        split = true
        if (open(app, Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)) {
            // Its half has it drawn anew, which lists them; this is for a
            // phone that doesn't.
            window.decorView.postDelayed({ if (!isDestroyed) listApps(app) }, SPLIT_LIMIT_MS)
        } else {
            finish()
        }
    }

    private fun listApps(app: ComponentName) {
        lifecycleScope.launch {
            viewModel.state.first { it.apps.isNotEmpty() }
            pickOther(app)
        }
    }

    private fun pickOther(app: ComponentName) {
        val own = viewModel.appCatalog().ownSerial
        sheet = ActionPickerSheet.showJustApps(
            this, viewModel, getString(R.string.split_pick_other),
            offered = { SplitScreen.canOpen(it, own, packageName) && it.packageName != app.packageName }
        ) {
            picked = open(ComponentName(it.packageName, it.className))
            if (!picked) finish()
        }.apply {
            // Closed with nothing picked: the first app has the screen. Not
            // when it closes to be shown again (Sheets.watch).
            setOnDismissListener { if (!picked && !isChangingConfigurations) finish() }
        }
    }

    private fun open(app: ComponentName, flags: Int = 0): Boolean {
        val start = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(app)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or flags)
        val opened = runCatching { startActivity(start) }.isSuccess
        if (!opened) PillToast.makeText(this, R.string.action_app_unavailable, Toast.LENGTH_SHORT).show()
        return opened
    }

    // Only once the picked app covers this: closed as it was asked for, the
    // half stood empty for a moment, and that ended the split.
    override fun onStop() {
        super.onStop()
        if (picked) finish()
    }

    override fun onDestroy() {
        // Drawn anew, it shows a new sheet; this one goes without finishing.
        sheet?.setOnDismissListener(null)
        sheet?.dismiss()
        sheet = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_FIRST = "first"

        // With no opening animation to end, as when animations are off.
        private const val ENTER_LIMIT_MS = 800L
        private const val SPLIT_LIMIT_MS = 2000L
    }
}

object SplitScreen {

    // Android 12L is the first that splits the screen for an app that asks.
    fun offered(sdk: Int = Build.VERSION.SDK_INT): Boolean = sdk >= Build.VERSION_CODES.S_V2

    // An app of the phone's own profile, as a start can name no other; not
    // Nebula, which is the home screen.
    fun canOpen(app: LaunchableApp, ownSerial: Long, ownPackage: String): Boolean =
        canOpen(app.userSerial, app.packageName, ownSerial, ownPackage)

    fun canOpen(userSerial: Long, packageName: String, ownSerial: Long, ownPackage: String): Boolean =
        userSerial == ownSerial && packageName != ownPackage
}
