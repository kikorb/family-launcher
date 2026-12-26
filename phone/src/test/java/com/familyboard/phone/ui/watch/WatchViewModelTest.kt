package com.familyboard.phone.ui.watch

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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = TestFamilyBoardApp::class)
class WatchViewModelTest {

    private lateinit var app: TestFamilyBoardApp
    private lateinit var vmScope: CoroutineScope

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        vmScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        vmScope.cancel()
    }

    @Test
    fun `add movie writes through and the state flow reflects it`() = runBlocking {
        val viewModel = WatchViewModel(app, scope = vmScope)
        viewModel.add("Mama", 2013, "Papa", show = false)
        viewModel.state.first { state ->
            val item = state.items.singleOrNull()
            !state.loading && item != null && !item.id.startsWith("local_")
        }
        val item = viewModel.state.value.items.single()
        assertEquals("Mama", item.title)
        assertEquals(2013, item.year)
        assertEquals("Papa", item.who)
        viewModel.setWatched(item.id, true)
        viewModel.state.first { state -> state.items.any { it.watched } }
        assertTrue(viewModel.state.value.items.single().watched)
    }

    @Test
    fun `mode switch shows the other database`() = runBlocking {
        val viewModel = WatchViewModel(app, scope = vmScope)
        viewModel.add("Mama", 2013, "Papa", show = false)
        viewModel.state.first { !it.loading && it.items.isNotEmpty() }
        assertEquals(1, viewModel.state.value.items.size)
        viewModel.setMode(true)
        viewModel.state.first { it.isShow && !it.loading }
        assertTrue(viewModel.state.value.items.isEmpty())
    }
}