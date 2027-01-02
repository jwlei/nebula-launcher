package com.jwlei.nebula.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class MenuKeyboardTest {

    @Test
    fun `the keyboard stays where the menu has room over it`() {
        assertEquals(900, MenuKeyboard.kept(window = 2400, top = 100, keyboard = 900, least = 630))
        assertEquals(0, MenuKeyboard.kept(window = 2400, top = 100, keyboard = 0, least = 630))
    }

    @Test
    fun `it goes on a phone on its side`() {
        assertEquals(0, MenuKeyboard.kept(window = 1080, top = 60, keyboard = 600, least = 630))
    }
}
