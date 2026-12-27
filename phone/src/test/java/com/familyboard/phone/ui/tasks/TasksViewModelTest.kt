package com.familyboard.phone.ui.tasks

import androidx.test.core.app.ApplicationProvider
import com.familyboard.phone.TestFamilyBoardApp
import com.familyboard.tv.data.FamilyTask
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = TestFamilyBoardApp::class)
class TasksViewModelTest {

    private lateinit var app: TestFamilyBoardApp
    private lateinit var vmScope: CoroutineScope

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.prefs.edit().putString("notion_token", "tok").apply()
        vmScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        vmScope.cancel()
    }

    @Test
    fun `add writes through the repository and the state flow reflects it`() = runBlocking {
        val viewModel = TasksViewModel(app, scope = vmScope)
        viewModel.add("lavar el coche", "Papa")
        viewModel.state.first { state -> synced(state.tasks) }
        val task = viewModel.state.value.tasks.single()
        assertEquals("lavar el coche", task.text)
        assertEquals("Papa", task.assignee)
        assertFalse(app.fake.tasks.isEmpty())
    }

    @Test
    fun `toggle completed updates the task`() = runBlocking {
        val viewModel = TasksViewModel(app, scope = vmScope)
        viewModel.add("recoger la mesa", "Mama")
        viewModel.state.first { state -> synced(state.tasks) }
        val id = viewModel.state.value.tasks.single().id
        viewModel.setCompleted(id, true)
        viewModel.state.first { state -> state.tasks.any { it.completed } }
        assertTrue(viewModel.state.value.tasks.single().completed)
    }

    @Test
    fun `delete removes the task from the state`() = runBlocking {
        val viewModel = TasksViewModel(app, scope = vmScope)
        viewModel.add("recoger la mesa", "Mama")
        viewModel.state.first { state -> synced(state.tasks) }
        val id = viewModel.state.value.tasks.single().id
        viewModel.delete(id)
        viewModel.state.first { it.tasks.isEmpty() }
        assertTrue(viewModel.state.value.tasks.isEmpty())
    }

    @Test
    fun `due date travels through add and update`() = runBlocking {
        val viewModel = TasksViewModel(app, scope = vmScope)
        viewModel.add("lavar el coche", "Papa", "2026-12-28")
        viewModel.state.first { state -> synced(state.tasks) }
        val task = viewModel.state.value.tasks.single()
        assertEquals("2026-12-28", task.dueDate)
        assertEquals("2026-12-28", app.fake.tasks[task.id]?.dueDate)
        viewModel.update(task.id, "lavar el coche", "Papa", null)
        viewModel.state.first { it.tasks.single().dueDate == null }
        assertNull(viewModel.state.value.tasks.single().dueDate)
        awaitFakeDueDate(task.id, null)
        assertNull(app.fake.tasks[task.id]?.dueDate)
    }

    private suspend fun awaitFakeDueDate(id: String, expected: String?) {
        var attempts = 0
        while (app.fake.tasks[id]?.dueDate != expected && attempts++ < 400) delay(5)
    }

    private fun synced(tasks: List<FamilyTask>) =
        tasks.size == 1 && !tasks.single().id.startsWith("local_")
}