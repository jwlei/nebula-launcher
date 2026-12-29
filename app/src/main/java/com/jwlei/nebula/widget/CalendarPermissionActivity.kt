package com.jwlei.nebula.widget

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import com.jwlei.nebula.R
import com.jwlei.nebula.ui.PillToast

// Nebula: asks for calendar access from the Calendar widget's tap, then lets
// every Calendar widget show the events. No window of its own beyond the
// system's question.
class CalendarPermissionActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (CalendarEvents.granted(this)) {
            done()
        } else if (savedInstanceState == null) {
            requestPermissions(arrayOf(Manifest.permission.READ_CALENDAR), REQUEST)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.firstOrNull() != PackageManager.PERMISSION_GRANTED) {
            PillToast.makeText(this, R.string.widget_calendar_denied, Toast.LENGTH_SHORT).show()
        }
        done()
    }

    private fun done() {
        CalendarWidgetJob.refresh(this)
        finish()
    }

    private companion object {
        const val REQUEST = 1
    }
}
