package com.jwlei.nebula.ui.backdrop

import com.jwlei.nebula.ui.backdrop.PictureAge.Fault
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PictureAgeTest {

    private val screen = CaptureMethod.SCREEN
    private val service = CaptureMethod.SERVICE

    private val none = PictureAge(taken = false, fits = false, oldFill = true)
    private val good = PictureAge(taken = true)
    private val turned = PictureAge(taken = true, fits = false)
    private val earlier = PictureAge(taken = true, earlier = true)
    private val oldFill = PictureAge(taken = true, oldFill = true)

    @Test
    fun settingsSaysNothingOfAGoodPictureAndAsksForOneWhereThereIsNone() {
        CaptureMethod.choices.forEach {
            assertNull(good.fault(it))
            assertEquals(Fault.MISSING, none.fault(it))
            assertEquals(Fault.OUTDATED, earlier.fault(it))
        }
    }

    // Turned sideways, or on a foldable's other screen, it is drawn still.
    @Test
    fun aPictureOfAnotherScreenSizeWillDoForTheScreenCapture() {
        assertNull(turned.fault(screen))
        assertEquals(Fault.MISSING, turned.fault(service))
        val both = PictureAge(taken = true, fits = false, earlier = true)
        assertEquals(Fault.OUTDATED, both.fault(screen))
    }
}
