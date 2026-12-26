package com.familyboard.phone.ui.settings

import androidx.test.core.app.ApplicationProvider
import com.familyboard.phone.SyncStatus
import com.familyboard.phone.TestFamilyBoardApp
import com.familyboard.phone.ui.common.labelRes
import com.familyboard.phone.ui.theme.ThemeMode
import com.familyboard.tv.data.CalendarEvent
import com.familyboard.tv.data.DatabaseKind
import com.familyboard.tv.data.FamilyTask
import com.familyboard.tv.data.GroceryItem
import com.familyboard.tv.data.NotionDatabase
import com.familyboard.tv.data.NotionDbIds
import com.familyboard.tv.data.local.WatchEntity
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
class SettingsViewModelTest {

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
    fun `theme mode starts on system and a change persists and repaints`() {
        val viewModel = SettingsViewModel(app, scope = vmScope)
        assertEquals(ThemeMode.SYSTEM, viewModel.themeMode.value)
        viewModel.setThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, viewModel.themeMode.value)
        assertEquals("DARK", app.prefs.getString("theme_mode", null))
    }

    @Test
    fun `fields prefill from saved token and database ids`() {
        app.prefs.edit()
            .putString("notion_token", "ntn_saved")
            .putString("db_movies", "db-movies-saved")
            .apply()
        val viewModel = SettingsViewModel(app, scope = vmScope)
        assertEquals("ntn_saved", viewModel.state.value.token)
        assertEquals("db-movies-saved", viewModel.state.value.dbIds.movies)
    }

    @Test
    fun `saving the token writes the preference and syncs`() = runBlocking {
        val viewModel = SettingsViewModel(app, scope = vmScope)
        viewModel.setToken("  ntn_family  ")
        viewModel.saveToken()
        assertEquals("ntn_family", app.prefs.getString("notion_token", null))
        app.sync.status.first { it is SyncStatus.Synced || it is SyncStatus.Error }
        assertEquals(SyncStatus.Synced, app.sync.status.value)
    }

    @Test
    fun `saving database ids writes the preferences`() {
        val viewModel = SettingsViewModel(app, scope = vmScope)
        viewModel.updateDbIds { it.copy(calendar = "db-cal", todos = "db-todos") }
        viewModel.saveDbIds()
        assertEquals("db-cal", app.prefs.getString("db_calendar", null))
        assertEquals("db-todos", app.prefs.getString("db_todos", null))
        val ids = NotionDbIds.fromPrefs(app.prefs, fallback = null)
        assertEquals("db-cal", ids.calendar)
        assertEquals("db-todos", ids.todos)
        assertEquals("", ids.shopping)
    }

    @Test
    fun `database ids prefill empty when nothing is saved`() {
        val viewModel = SettingsViewModel(app, scope = vmScope)
        assertEquals(NotionDbIds.EMPTY, viewModel.state.value.dbIds)
    }

    @Test
    fun `rediscovering lists the databases shared with the token`() {
        app.prefs.edit().putString("notion_token", "ntn_saved").apply()
        app.fake.databases = listOf(NotionDatabase("db-cal", "Calendario"))
        val viewModel = SettingsViewModel(app, scope = vmScope)
        assertEquals(listOf(NotionDatabase("db-cal", "Calendario")), viewModel.state.value.databases)
        assertFalse(viewModel.state.value.discovering)
    }

    @Test
    fun `rediscovering without a token clears the options`() {
        app.fake.databases = listOf(NotionDatabase("db-cal", "Calendario"))
        val viewModel = SettingsViewModel(app, scope = vmScope)
        viewModel.updateDbIds { it.copy(calendar = "db-cal") }
        viewModel.refreshDatabases()
        assertTrue(viewModel.state.value.databases.isEmpty())
    }

    @Test
    fun `a failed rediscovery flags the error`() {
        app.prefs.edit().putString("notion_token", "ntn_saved").apply()
        app.fake.online = false
        val viewModel = SettingsViewModel(app, scope = vmScope)
        assertTrue(viewModel.state.value.discoverError)
    }

    @Test
    fun `test connection success reports the synced counts`() = runBlocking {
        app.prefs.edit().putString("notion_token", "ntn_saved").apply()
        app.fake.tasks["t1"] = FamilyTask("t1", "lavar el coche", "Papa", completed = false)
        app.fake.groceries["g1"] = GroceryItem("g1", "pan", "", completed = false)
        app.fake.events["e1"] = CalendarEvent("e1", "Cumpleaños", "2026-12-26", 26, "")
        app.fake.watches["m1"] = WatchEntity(
            id = "m1",
            isShow = false,
            title = "Alien",
            year = 1979,
            posterUrl = "",
            rating = null,
            overview = "",
            who = "",
            watched = false,
            watchedAt = null,
            tmdbId = null,
            createdAt = 0L,
            dirty = false,
            deleted = false
        )
        val viewModel = SettingsViewModel(app, scope = vmScope)
        viewModel.testConnection()
        viewModel.state.first { it.testOutcome != null }
        val outcome = viewModel.state.value.testOutcome
        assertTrue(outcome is TestOutcome.Success)
        val message = (outcome as TestOutcome.Success).message
        assertTrue(message.contains("1"))
    }

    @Test
    fun `test connection failure reports an error`() = runBlocking {
        app.prefs.edit().putString("notion_token", "ntn_saved").apply()
        app.fake.online = false
        val viewModel = SettingsViewModel(app, scope = vmScope)
        viewModel.testConnection()
        viewModel.state.first { it.testOutcome != null }
        assertTrue(viewModel.state.value.testOutcome is TestOutcome.Error)
    }

    @Test
    fun `refreshing databases also discovers the pages`() {
        app.prefs.edit().putString("notion_token", "ntn_saved").apply()
        app.fake.pages = listOf(NotionDatabase("page-1", "Familia"))
        val viewModel = SettingsViewModel(app, scope = vmScope)
        assertEquals(listOf(NotionDatabase("page-1", "Familia")), viewModel.state.value.pages)
        assertFalse(viewModel.state.value.discovering)
    }

    @Test
    fun `saving with a page creates the missing databases and maps them`() {
        app.prefs.edit()
            .putString("notion_token", "ntn_saved")
            .putString("db_todos", "db-todos")
            .apply()
        app.fake.databases = listOf(NotionDatabase("db-todos", "TODO"))
        app.fake.pages = listOf(NotionDatabase("page-1", "Familia"))
        val viewModel = SettingsViewModel(app, scope = vmScope)
        viewModel.selectPage("page-1")
        viewModel.saveDbIds()
        val created = app.fake.createdDatabases
        assertEquals(4, created.size)
        assertTrue(created.all { it.first == "page-1" })
        assertEquals(
            setOf(DatabaseKind.CALENDAR, DatabaseKind.SHOPPING, DatabaseKind.MOVIES, DatabaseKind.SHOWS),
            created.map { it.third }.toSet()
        )
        assertEquals(
            setOf(
                app.getString(DatabaseKind.CALENDAR.labelRes()),
                app.getString(DatabaseKind.SHOPPING.labelRes()),
                app.getString(DatabaseKind.MOVIES.labelRes()),
                app.getString(DatabaseKind.SHOWS.labelRes())
            ),
            created.map { it.second }.toSet()
        )
        val ids = NotionDbIds.fromPrefs(app.prefs, fallback = null)
        assertEquals("db-todos", ids.todos)
        assertTrue(ids.calendar.startsWith("new-db-"))
        assertTrue(ids.shopping.startsWith("new-db-"))
        assertTrue(ids.movies.startsWith("new-db-"))
        assertTrue(ids.shows.startsWith("new-db-"))
        val state = viewModel.state.value
        assertFalse(state.creating)
        assertFalse(state.createFailed)
        assertEquals(5, state.databases.size)
    }

    @Test
    fun `saving without a page skips creation`() {
        app.prefs.edit().putString("notion_token", "ntn_saved").apply()
        app.fake.pages = listOf(NotionDatabase("page-1", "Familia"))
        val viewModel = SettingsViewModel(app, scope = vmScope)
        viewModel.saveDbIds()
        assertTrue(app.fake.createdDatabases.isEmpty())
        assertEquals(NotionDbIds.EMPTY, NotionDbIds.fromPrefs(app.prefs, fallback = null))
    }

    @Test
    fun `a creation failure flags the error`() {
        app.prefs.edit().putString("notion_token", "ntn_saved").apply()
        app.fake.pages = listOf(NotionDatabase("page-1", "Familia"))
        val viewModel = SettingsViewModel(app, scope = vmScope)
        viewModel.selectPage("page-1")
        app.fake.online = false
        viewModel.saveDbIds()
        assertTrue(viewModel.state.value.createFailed)
        assertFalse(viewModel.state.value.creating)
        assertTrue(app.fake.createdDatabases.isEmpty())
    }
}