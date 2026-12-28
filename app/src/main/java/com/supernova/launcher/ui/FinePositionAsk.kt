package com.supernova.launcher.ui

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import androidx.core.view.children
import androidx.viewpager2.widget.ViewPager2
import com.supernova.launcher.LauncherActivity
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherItem

// Nebula: Fine positioning asked for on a widget's page in Settings, for a
// widget no finger can get at (behind the status bar). The panel moves the
// widget's own view, so it waits here for the home screen to be in front, on
// the widget's page, with that page laid out; not for so long that it would
// come out of nowhere.
class FinePositionAsk(private val pager: ViewPager2, private val host: Host) {

    interface Host {
        // The layout is in and nothing is over the home screen.
        fun ready(): Boolean

        // The widget, null once it is gone or can't be nudged.
        fun widget(itemId: String): LauncherItem?
        fun showPage(page: Int)
        fun open(item: LauncherItem, view: View)
    }

    private var itemId: String? = null
    private var since = 0L
    private val again = Runnable(::look)

    fun ask(id: String) {
        itemId = id
        since = SystemClock.elapsedRealtime()
        run()
    }

    fun drop() {
        itemId = null
        pager.removeCallbacks(again)
    }

    // Asked again at whatever may have been missing: the window's focus, the
    // layout.
    fun run() {
        val item = itemId?.let(host::widget)
        when {
            itemId == null || !host.ready() -> Unit
            item == null || SystemClock.elapsedRealtime() - since > WAIT_MS -> drop()
            else -> {
                host.showPage(item.page)
                look()
            }
        }
    }

    private fun look() {
        pager.removeCallbacks(again)
        val item = itemId?.let(host::widget)
        val view = pager.currentWorkspaceCanvas()?.children?.firstOrNull { it.getTag(R.id.tag_item_id) == itemId }
        val laidOut = view != null && view.isLaidOut && !view.isLayoutRequested && !pager.isLayoutRequested
        when {
            item == null || SystemClock.elapsedRealtime() - since > WAIT_MS -> drop()
            view != null && laidOut && host.ready() -> {
                drop()
                host.open(item, view)
            }
            else -> pager.postOnAnimation(again)
        }
    }

    companion object {
        private const val EXTRA_ITEM = "extra_fine_position"

        // Longer than a slow phone takes to start the home screen.
        private const val WAIT_MS = 10_000L

        // Signed, as the home screen takes this only from Nebula (OwnIntents).
        fun send(context: Context, itemId: String) {
            val ask = Intent(context, LauncherActivity::class.java)
                .putExtra(EXTRA_ITEM, itemId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(OwnIntents.sign(context, ask))
        }

        // The widget an intent asks for, taken off it either way; null for none.
        fun take(context: Context, intent: Intent): String? {
            val asked = intent.getStringExtra(EXTRA_ITEM)
            intent.removeExtra(EXTRA_ITEM)
            return asked?.takeIf { OwnIntents.isOwn(context, intent) }
        }
    }
}
