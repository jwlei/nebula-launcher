package com.supernova.launcher.ui

import android.os.Bundle
import android.view.View
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat
import com.supernova.launcher.R

// Nebula: a paged dock for a screen reader. Its pages turn with a sideways
// drag, which TalkBack's own swipes take first, and a turn went unsaid. With
// more than one page the dock scrolls as a list does, so TalkBack's scroll
// actions turn it a page at a time in the order on screen, and the page a
// turn lands on is read out.
object DockPageSpeech {

    fun attach(bar: View, host: DockPageDrag.Host) {
        ViewCompat.setAccessibilityDelegate(bar, object : AccessibilityDelegateCompat() {
            override fun onInitializeAccessibilityNodeInfo(view: View, info: AccessibilityNodeInfoCompat) {
                super.onInitializeAccessibilityNodeInfo(view, info)
                if (host.dockPages > 1) {
                    info.isScrollable = true
                    info.addAction(AccessibilityActionCompat.ACTION_SCROLL_FORWARD)
                    info.addAction(AccessibilityActionCompat.ACTION_SCROLL_BACKWARD)
                }
            }

            override fun performAccessibilityAction(view: View, action: Int, args: Bundle?): Boolean {
                val toRight = when (action) {
                    AccessibilityNodeInfoCompat.ACTION_SCROLL_FORWARD -> true
                    AccessibilityNodeInfoCompat.ACTION_SCROLL_BACKWARD -> false
                    else -> null
                }
                val paged = host.dockPages > 1
                if (toRight == null || !paged) return super.performAccessibilityAction(view, action, args)
                return turn(host, toRight)
            }
        })
    }

    // The page a turn landed on, counted in the order on screen.
    fun announce(bar: View, page: Int, pages: Int) {
        bar.announceForAccessibility(
            bar.context.getString(R.string.dock_page_desc, DockPages.position(page, pages) + 1, pages)
        )
    }

    // A page over, as a drag that lands there turns it.
    private fun turn(host: DockPageDrag.Host, toRight: Boolean): Boolean {
        val next = DockPages.step(host.dockPage, host.dockPages, toRight, host.dockWraps)
        val turns = next != host.dockPage
        if (turns) {
            host.showDockPage(next)
            host.landed(next)
        }
        return turns
    }
}
