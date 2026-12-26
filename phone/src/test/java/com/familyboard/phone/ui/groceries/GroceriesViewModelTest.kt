package com.familyboard.phone.ui.groceries

import androidx.test.core.app.ApplicationProvider
import com.familyboard.phone.TestFamilyBoardApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = TestFamilyBoardApp::class)
class GroceriesViewModelTest {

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
        val viewModel = GroceriesViewModel(app, scope = vmScope)
        viewModel.add("leche", "Lacteos")
        viewModel.state.first { state ->
            val item = state.groceries.singleOrNull()
            !state.loading && item != null && !item.id.startsWith("local_")
        }
        val grocery = viewModel.state.value.groceries.single()
        assertEquals("leche", grocery.text)
        assertEquals("Lacteos", grocery.category)
        assertFalse(app.fake.groceries.isEmpty())
    }

    @Test
    fun `toggle completed marks the item purchased`() = runBlocking {
        val viewModel = GroceriesViewModel(app, scope = vmScope)
        viewModel.add("leche", "Lacteos")
        viewModel.state.first { state ->
            val item = state.groceries.singleOrNull()
            !state.loading && item != null && !item.id.startsWith("local_")
        }
        val id = viewModel.state.value.groceries.single().id
        viewModel.setCompleted(id, true)
        viewModel.state.first { state -> state.groceries.any { it.completed } }
        assertTrue(viewModel.state.value.groceries.single().completed)
    }
}