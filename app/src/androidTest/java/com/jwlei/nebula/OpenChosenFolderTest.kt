package com.jwlei.nebula

import android.content.Intent
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.jwlei.nebula.data.BackupPayload
import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.FolderTarget
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.WorkspaceGeometry
import com.jwlei.nebula.data.nebulaStore
import com.jwlei.nebula.fixture.HomeApp
import com.jwlei.nebula.gesture.Gesture
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureBinding
import com.jwlei.nebula.gesture.GestureDefaults
import com.jwlei.nebula.ui.FolderMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assume.assumeNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

// Nebula: a swipe on the home screen opens the folder picked for it (#60), in
// the middle of the screen, and says so when the folder is gone. Changes the
// layout and puts it back; run it the way SmokeTest's header says.
@RunWith(AndroidJUnit4::class)
class OpenChosenFolderTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val graph = context.appGraph
    private var storeBefore: Preferences? = null

    @get:Rule
    val homeApp = HomeApp()

    @Before
    fun aFolderAndASwipeThatOpensIt() {
        runBlocking {
            storeBefore = context.nebulaStore.data.first()
            val prefs = graph.preferences.snapshot()
            val model = graph.repository.modelFlow.first()
            val free = WorkspaceGeometry.findFreeCell(
                model, model.defaultPage, 1, 1, prefs.home.gridCols, prefs.home.gridRows
            )
            assumeNotNull("no free cell on the main page", free)
            val folder = LauncherItem(
                id = FOLDER, itemType = ItemType.FOLDER, label = "Swiped folder",
                page = model.defaultPage, cellX = free!!.first, cellY = free.second
            )
            val members = MEMBERS.mapIndexed { rank, name ->
                LauncherItem(
                    id = name, itemType = ItemType.SHORTCUT, label = name, intentUri = "https://example.com/$rank",
                    container = ContainerType.FOLDER, folderId = FOLDER, rank = rank
                )
            }
            val raw = Json.encodeToString(BackupPayload(1, 0L, model.copy(items = model.items + folder + members), prefs))
            graph.repository.importBackup(raw, { _, _ -> true }, { _, _ -> true })
            graph.preferences.set(Pref.folderLabels, true)
            graph.preferences.set(Pref.folderMode, FolderMode.WINDOW)
        }
    }

    @After
    fun putTheLayoutBack() {
        device.pressHome()
        val before = storeBefore ?: return
        runBlocking {
            context.nebulaStore.edit { store ->
                store.clear()
                store += before
            }
        }
    }

    @Test
    fun aSwipeOpensItInTheMiddle() {
        boundTo(FOLDER)
        swipeDown()
        val card = device.wait(Until.findObject(By.res(context.packageName, "folderCard")), WAIT_MS)
        assertNotNull("the folder did not open", card)
        assertNotNull(device.wait(Until.findObject(By.text(MEMBERS.first())), WAIT_MS))
        device.waitForIdle()
        val middle = card.visibleBounds.centerX()
        assertEquals(device.displayWidth / 2f, middle.toFloat(), SLOP_PX)
        val aside = abs(card.visibleBounds.centerY() - device.displayHeight / 2)
        assert(aside < device.displayHeight / LOW_OR_HIGH) { "the card is $aside px from the middle" }
    }

    @Test
    fun aFolderThatIsGoneIsSaidToBe() {
        boundTo("no such folder")
        // A toast is in no window UiDevice looks through: it is heard, as a
        // screen reader hears it. Fails with a timeout when none comes.
        instrumentation.uiAutomation.executeAndWaitForEvent(
            ::swipeDown, { context.getString(R.string.action_folder_gone) in it.text.map(CharSequence::toString) }, WAIT_MS
        )
    }

    private fun boundTo(id: String) {
        val target = FolderTarget(inDrawer = false, id).encode()
        val binding = GestureBinding(GestureAction.OPEN_CHOSEN_FOLDER, target, "Open it")
        runBlocking {
            graph.preferences.setGestureBinding(
                Gesture.SWIPE_DOWN.name, GestureDefaults.encode(Gesture.SWIPE_DOWN, binding)
            )
        }
        context.startActivity(
            Intent(context, LauncherActivity::class.java).setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        assertNotNull(device.wait(Until.findObject(By.descContains("Swiped folder")), WAIT_MS))
        device.waitForIdle()
    }

    private fun swipeDown() {
        val x = device.displayWidth / 2
        device.swipe(x, device.displayHeight / 3, x, device.displayHeight * 2 / 3, SWIPE_STEPS)
    }

    private companion object {
        const val FOLDER = "open-chosen-folder-test"
        const val WAIT_MS = 5_000L
        const val SWIPE_STEPS = 12
        const val SLOP_PX = 4f

        // Clear of the rows a card beside its icon rests on.
        const val LOW_OR_HIGH = 8
        val MEMBERS = listOf("Swiped one", "Swiped two", "Swiped three")
    }
}
