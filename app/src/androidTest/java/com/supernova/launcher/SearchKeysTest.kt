package com.supernova.launcher

import android.app.Activity
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.EditText
import android.widget.LinearLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.ui.SearchKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: two searches in one window, as the search window's and the app
// drawer's are: each has a field and the results typing goes back from.
@RunWith(AndroidJUnit4::class)
class SearchKeysTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    private class Search(activity: Activity) {
        val field = EditText(activity)
        val results = RecyclerView(activity).apply {
            layoutManager = LinearLayoutManager(activity)
            adapter = OneRow()
        }

        init {
            SearchKeys.attach(field, results)
        }
    }

    private class OneRow : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun getItemCount() = 1
        override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val row = View(parent.context).apply {
                isFocusable = true
                isFocusableInTouchMode = true
                layoutParams = RecyclerView.LayoutParams(MATCH_PARENT, ROW)
            }
            return object : RecyclerView.ViewHolder(row) {}
        }
        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
    }

    private fun withTwo(check: (open: Search, other: Search) -> Unit) {
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            lateinit var both: List<Search>
            scenario.onActivity { activity ->
                both = List(2) { Search(activity) }
                val page = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
                both.forEach { search ->
                    page.addView(search.field)
                    page.addView(search.results, LinearLayout.LayoutParams(MATCH_PARENT, ROW))
                }
                activity.setContentView(page)
            }
            instrumentation.waitForIdleSync()
            check(both[0], both[1])
        }
    }

    private fun on(view: View) {
        instrumentation.runOnMainSync { view.requestFocus() }
        instrumentation.waitForIdleSync()
    }

    // The keyboard gets a key first, and may give it back a little later.
    private fun type(text: String, into: EditText) {
        instrumentation.sendStringSync(text)
        val until = SystemClock.uptimeMillis() + TYPED_MS
        while (into.text.isEmpty() && SystemClock.uptimeMillis() < until) SystemClock.sleep(POLL_MS)
        assertEquals(text, into.text.toString())
    }

    // #26: nothing takes Delete in an empty field.
    @Test
    fun deleteInAnEmptyFieldLeavesTheFocusThere() = withTwo { open, other ->
        on(open.field)
        type("a", into = open.field)
        repeat(DELETES) { instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DEL) }
        SystemClock.sleep(SETTLED_MS)
        assertEquals("", open.field.text.toString())
        assertTrue(open.field.hasFocus())
        type("a", into = open.field)
        assertEquals("", other.field.text.toString())
    }

    @Test
    fun typingOnAResultGoesToItsOwnField() = withTwo { open, other ->
        on(open.results.getChildAt(0))
        type("b", into = open.field)
        assertTrue(open.field.hasFocus())
        assertEquals("", other.field.text.toString())
    }

    private companion object {
        const val ROW = 200
        const val TYPED_MS = 3000L
        const val POLL_MS = 50L
        const val SETTLED_MS = 500L
        const val DELETES = 4
    }
}
