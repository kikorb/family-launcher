package com.familyboard.phone.ui.onboarding

import androidx.test.core.app.ApplicationProvider
import com.familyboard.phone.SyncStatus
import com.familyboard.phone.TestFamilyBoardApp
import com.familyboard.tv.data.NotionDatabase
import com.familyboard.tv.data.NotionDbIds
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
class OnboardingViewModelTest {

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

    private val familyDatabases = listOf(
        NotionDatabase("db-cal", "Calendario"),
        NotionDatabase("db-todo", "TODO"),
        NotionDatabase("db-shop", "Shopping list"),
        NotionDatabase("db-movies", "Películas"),
        NotionDatabase("db-shows", "Series")
    )

    @Test
    fun `a fresh install starts on the token step`() {
        val viewModel = OnboardingViewModel(app, scope = vmScope)
        assertEquals(OnboardingStep.TOKEN, viewModel.state.value.step)
        assertEquals("", viewModel.state.value.token)
        assertFalse(viewModel.state.value.discovering)
    }

    @Test
    fun `connecting discovers the databases and preselects them`() {
        app.fake.databases = familyDatabases
        val viewModel = OnboardingViewModel(app, scope = vmScope)
        viewModel.setToken(" ntn_family ")
        viewModel.connect()
        val state = viewModel.state.value
        assertEquals(OnboardingStep.MAPPING, state.step)
        assertEquals("ntn_family", state.token)
        assertEquals(
            NotionDbIds("db-cal", "db-todo", "db-shop", "db-movies", "db-shows"),
            state.selections
        )
        assertEquals(familyDatabases, state.databases)
        assertFalse(state.hasSavedToken)
    }

    @Test
    fun `a failed connection stays on the token step with an error`() {
        app.fake.online = false
        val viewModel = OnboardingViewModel(app, scope = vmScope)
        viewModel.setToken("ntn_bad")
        viewModel.connect()
        assertTrue(viewModel.state.value.failed)
        assertEquals(OnboardingStep.TOKEN, viewModel.state.value.step)
    }

    @Test
    fun `retrying after a failure rediscovers`() {
        app.fake.online = false
        val viewModel = OnboardingViewModel(app, scope = vmScope)
        viewModel.setToken("ntn_family")
        viewModel.connect()
        assertTrue(viewModel.state.value.failed)
        app.fake.online = true
        app.fake.databases = familyDatabases
        viewModel.retry()
        assertEquals(OnboardingStep.MAPPING, viewModel.state.value.step)
        assertFalse(viewModel.state.value.failed)
    }

    @Test
    fun `a saved token skips the token step and shows the mapping`() {
        app.prefs.edit().putString("notion_token", "ntn_saved").apply()
        app.fake.databases = familyDatabases
        val viewModel = OnboardingViewModel(app, scope = vmScope)
        val state = viewModel.state.value
        assertTrue(state.hasSavedToken)
        assertEquals("ntn_saved", state.token)
        assertEquals(OnboardingStep.MAPPING, state.step)
        assertEquals(
            NotionDbIds("db-cal", "db-todo", "db-shop", "db-movies", "db-shows"),
            state.selections
        )
    }

    @Test
    fun `finishing saves the token and ids, configures the app and syncs`() = runBlocking {
        app.fake.databases = familyDatabases
        val viewModel = OnboardingViewModel(app, scope = vmScope)
        viewModel.setToken("ntn_family")
        viewModel.connect()
        viewModel.select(DatabaseKind.CALENDAR, "")
        viewModel.finish()
        assertEquals("ntn_family", app.prefs.getString("notion_token", null))
        val ids = NotionDbIds.fromPrefs(app.prefs, fallback = null)
        assertEquals("", ids.calendar)
        assertEquals("db-todo", ids.todos)
        assertEquals("db-shows", ids.shows)
        assertTrue(app.configured.value)
        app.sync.status.first { it is SyncStatus.Synced || it is SyncStatus.Error }
        assertEquals(SyncStatus.Synced, app.sync.status.value)
    }

    @Test
    fun `finishing with every list skipped still configures the app`() {
        app.fake.databases = familyDatabases
        val viewModel = OnboardingViewModel(app, scope = vmScope)
        viewModel.setToken("ntn_family")
        viewModel.connect()
        DatabaseKind.entries.forEach { viewModel.select(it, "") }
        viewModel.finish()
        assertTrue(app.configured.value)
    }
}