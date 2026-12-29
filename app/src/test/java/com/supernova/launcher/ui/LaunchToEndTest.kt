package com.supernova.launcher.ui

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class LaunchToEndTest {

    // A store that takes one write at a time, as DataStore does, and is held
    // up by an earlier one until it is let go.
    private class SlowStore {
        val earlier = CompletableDeferred<Unit>()
        val saved = mutableListOf<String>()
        private val one = Mutex()

        suspend fun hold() = one.withLock { earlier.await() }
        suspend fun write(value: String) = one.withLock { saved += value }
    }

    private val store = SlowStore()

    private fun TestScope.screen() = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))

    @Test
    fun aWriteWaitingForTheStoreOutlivesTheScreen() = runTest {
        val screen = screen()
        launch { store.hold() }
        runCurrent()
        screen.launchToEnd { store.write("grid") }
        screen.launch { store.write("plain") }
        runCurrent()
        screen.cancel()
        store.earlier.complete(Unit)
        runCurrent()
        assertEquals(listOf("grid"), store.saved)
    }

    @Test
    fun aWriteThatHadNoTurnYetIsStillMade() = runTest {
        val screen = screen()
        screen.launchToEnd { store.write("grid") }
        screen.launch { store.write("plain") }
        screen.cancel()
        runCurrent()
        assertEquals(listOf("grid"), store.saved)
    }

    @Test
    fun soIsOneAskedForOnceTheScreenIsGone() = runTest {
        val screen = screen()
        screen.cancel()
        screen.launchToEnd { store.write("grid") }
        runCurrent()
        assertEquals(listOf("grid"), store.saved)
    }

    @Test
    fun writesStayInTheOrderTheyWereAskedFor() = runTest {
        val screen = screen()
        launch { store.hold() }
        runCurrent()
        listOf("first", "second", "third").forEach { screen.launchToEnd { store.write(it) } }
        screen.cancel()
        store.earlier.complete(Unit)
        runCurrent()
        assertEquals(listOf("first", "second", "third"), store.saved)
    }
}
