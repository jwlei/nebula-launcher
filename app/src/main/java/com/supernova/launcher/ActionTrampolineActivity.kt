package com.supernova.launcher

import android.content.Intent
import android.os.Bundle
import android.app.Activity
import com.supernova.launcher.gesture.ExternalActions
import com.supernova.launcher.ui.OutsideIntent

// Nebula: where Nebula's app shortcuts point (shortcuts.xml, the Nebula
// actions picker). Android starts a shortcut with FLAG_ACTIVITY_CLEAR_TASK;
// aimed at LauncherActivity, that tore the whole home screen down and built it
// again before the drawer came up. Here it clears only this activity's task:
// the running home screen gets the action (onNewIntent) and opens it in place.
class ActionTrampolineActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        OutsideIntent.unpack(intent)
        super.onCreate(savedInstanceState)
        val query = intent.getStringExtra(ExternalActions.EXTRA_QUERY)
        if (ExternalActions.binding(intent.action, query) != null) {
            val forward = Intent(intent.action).setClass(this, LauncherActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (query != null) forward.putExtra(ExternalActions.EXTRA_QUERY, query)
            runCatching { startActivity(forward) }
        }
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }
}
