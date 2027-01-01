package com.jwlei.nebula.fixture

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button

// Another app's own shortcut screen: in the tests' process, so that Nebula is
// left while it is up.
class MakeShortcutActivity : Activity() {
    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        setContentView(Button(this).apply {
            text = FINISH
            setOnClickListener {
                // One call each: with a chain's answer Kotlin asks its own
                // library whether it is null, which this process hasn't got.
                val made = Intent()
                made.putExtra(Intent.EXTRA_SHORTCUT_INTENT, Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")))
                made.putExtra(Intent.EXTRA_SHORTCUT_NAME, NAME)
                setResult(RESULT_OK, made)
                finish()
            }
        })
    }

    companion object {
        const val FINISH = "Finish making the shortcut"
        const val NAME = "Made shortcut"
    }
}
