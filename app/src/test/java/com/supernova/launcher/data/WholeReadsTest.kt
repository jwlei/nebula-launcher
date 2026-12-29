package com.supernova.launcher.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.InterProcessCoordinator
import androidx.datastore.core.ReadScope
import androidx.datastore.core.Storage
import androidx.datastore.core.StorageConnection
import androidx.datastore.core.WriteScope
import androidx.datastore.core.createSingleProcessCoordinator
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

// A screen that starts to read the settings while one is being written must
// still get to see it (WholeReads). DataStore itself, over a file whose
// writes take as long as the test says.
@OptIn(ExperimentalCoroutinesApi::class)
class WholeReadsTest {

    private class SlowFile : Storage<String>, StorageConnection<String> {
        var disk = "old"
        var slow: CompletableDeferred<Unit>? = null

        override val coordinator: InterProcessCoordinator = createSingleProcessCoordinator("slow")
        override fun createConnection(): StorageConnection<String> = this
        override fun close() = Unit

        private inner class Scope : WriteScope<String> {
            override suspend fun readData(): String = disk
            override suspend fun writeData(value: String) {
                slow?.await()
                disk = value
            }
            override fun close() = Unit
        }

        override suspend fun <R> readScope(block: suspend ReadScope<String>.(locked: Boolean) -> R): R =
            Scope().block(true)

        override suspend fun writeScope(block: suspend WriteScope<String>.() -> Unit) = Scope().block()
    }

    private val file = SlowFile()

    // The store, read once: a store's very first read waits for its writes.
    private suspend fun TestScope.store(): DataStore<String> {
        val scope = CoroutineScope(StandardTestDispatcher(testScheduler) + SupervisorJob())
        backgroundScope.launch { try { CompletableDeferred<Unit>().await() } finally { scope.cancel() } }
        val store = WholeReads(DataStoreFactory.create(storage = file, scope = scope))
        assertEquals("old", store.data.first())
        return store
    }

    private fun TestScope.seen(store: DataStore<String>) = mutableListOf<String>().also { seen ->
        backgroundScope.launch { store.data.collect { seen += it } }
        runCurrent()
    }

    @Test
    fun aReadStartedDuringAWriteStillSeesIt() = runTest {
        val store = store()
        file.slow = CompletableDeferred()
        launch { store.updateData { "new" } }
        runCurrent()

        val seen = seen(store)
        assertEquals(listOf("old"), seen)
        file.slow?.complete(Unit)
        runCurrent()

        assertEquals("new", seen.last())
    }

    @Test
    fun soDoesOneDuringAWriteWhoseScreenIsGone() = runTest {
        val store = store()
        file.slow = CompletableDeferred()
        val screen = launch { store.updateData { "new" } }
        runCurrent()
        screen.cancel()
        runCurrent()

        val seen = seen(store)
        file.slow?.complete(Unit)
        runCurrent()

        assertEquals("new", seen.last())
    }

    @Test
    fun aReadWithNothingBeingWrittenSeesEachChangeOnce() = runTest {
        val store = store()
        val seen = seen(store)
        listOf("one", "two").forEach { next ->
            store.updateData { next }
            runCurrent()
        }
        assertEquals(listOf("old", "one", "two"), seen)
    }
}
