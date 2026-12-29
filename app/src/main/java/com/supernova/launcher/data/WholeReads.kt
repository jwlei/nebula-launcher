package com.supernova.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty

// Nebula: a store whose readers miss no write. DataStore (1.2.1) numbers a
// write before the file has it, so a read that starts meanwhile takes the old
// values for the new ones, and leaves the write out when it lands: a screen
// opened just then showed the old setting until the next change to any. Such
// a read waits for the write here and starts over. A value can come twice.
internal class WholeReads<T>(private val store: DataStore<T>) : DataStore<T> {
    private val begun = AtomicInteger()
    private val ended = AtomicInteger()

    override val data: Flow<T> = flow {
        do {
            val before = begun.get()
            val quiet = ended.get() == before
            var first = true
            var again = false
            emitAll(store.data.transformWhile { value ->
                if (first) again = !quiet || begun.get() != before
                first = false
                emit(value)
                !again
            })
            // Changes nothing, and has its turn after every write before it.
            if (again) store.updateData { it }
        } while (again)
    }

    override suspend fun updateData(transform: suspend (t: T) -> T): T {
        begun.incrementAndGet()
        try {
            return store.updateData(transform)
        } catch (gone: CancellationException) {
            // The write goes on without whoever asked for it.
            withContext(NonCancellable) { store.updateData { it } }
            throw gone
        } finally {
            ended.incrementAndGet()
        }
    }
}

// preferencesDataStore(...).whole(): the one store of that name, read so.
internal fun ReadOnlyProperty<Context, DataStore<Preferences>>.whole() = WholeStore(this)

internal class WholeStore(
    private val plain: ReadOnlyProperty<Context, DataStore<Preferences>>
) : ReadOnlyProperty<Context, DataStore<Preferences>> {
    @Volatile
    private var store: DataStore<Preferences>? = null

    override fun getValue(thisRef: Context, property: KProperty<*>): DataStore<Preferences> =
        store ?: synchronized(this) {
            store ?: WholeReads(plain.getValue(thisRef, property)).also { store = it }
        }
}
