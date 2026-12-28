package com.supernova.launcher.ui

import android.content.pm.LauncherApps.PinItemRequest
import kotlin.test.Test
import kotlin.test.assertEquals

class PinAnswerTest {

    private val shortcut = PinItemRequest.REQUEST_TYPE_SHORTCUT
    private val widget = PinItemRequest.REQUEST_TYPE_APPWIDGET

    @Test
    fun aRequestIsAskedAboutByItsKind() {
        assertEquals(PinAnswer.ASK_SHORTCUT, PinAnswer.to(shortcut, valid = true, locked = false))
        assertEquals(PinAnswer.ASK_WIDGET, PinAnswer.to(widget, valid = true, locked = false))
    }

    @Test
    fun aLockedLayoutRefusesAWidgetButStillAsksAboutAShortcut() {
        assertEquals(PinAnswer.LOCKED, PinAnswer.to(widget, valid = true, locked = true))
        assertEquals(PinAnswer.ASK_SHORTCUT, PinAnswer.to(shortcut, valid = true, locked = true))
    }

    @Test
    fun anExpiredOrUnknownRequestIsLeft() {
        assertEquals(PinAnswer.NONE, PinAnswer.to(widget, valid = false, locked = true))
        assertEquals(PinAnswer.NONE, PinAnswer.to(null, valid = false, locked = false))
        assertEquals(PinAnswer.NONE, PinAnswer.to(99, valid = true, locked = false))
    }
}
