package com.familyboard.tv.ui.onboarding

import android.content.Context
import android.content.SharedPreferences
import androidx.test.core.app.ApplicationProvider
import com.familyboard.tv.FakeNotionApi
import com.familyboard.tv.data.DatabaseKind
import com.familyboard.tv.data.NotionDatabase
import com.familyboard.tv.data.NotionDbIds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NotionOnboardingControllerTest {

    private lateinit var prefs: SharedPreferences
    private lateinit var scope: CoroutineScope
    private lateinit var api: FakeNotionApi
    private var completed: NotionDbIds? = null

    private val kindNames = mapOf(
        DatabaseKind.CALENDAR to "Calendario",
        DatabaseKind.TODOS to "Tareas",
        DatabaseKind.SHOPPING to "Compra",
        DatabaseKind.MOVIES to "Películas",
        DatabaseKind.SHOWS to "Series"
    )

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        prefs = context.getSharedPreferences("family_board", Context.MODE_PRIVATE)
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        api = FakeNotionApi()
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    private fun controller(): NotionOnboardingController =
        NotionOnboardingController(api, prefs, scope, kindNames) { completed = it }

    private val familyDatabases = listOf(
        NotionDatabase("db-cal", "Calendario Familia"),
        NotionDatabase("db-todo", "Tareas Familia"),
        NotionDatabase("db-shop", "Compra Familia"),
        NotionDatabase("db-movies", "Películas Familia"),
        NotionDatabase("db-shows", "Series Familia")
    )

    @Test
    fun `a fresh install starts on the token step`() {
        val controller = controller()
        assertEquals(OnboardingStep.TOKEN, controller.state.value.step)
        assertEquals("", controller.state.value.token)
        assertFalse(controller.state.value.discovering)
        assertFalse(controller.isConfigured)
    }

    @Test
    fun `connecting discovers the databases and preselects them`() {
        api.databases = familyDatabases
        api.pages = listOf(NotionDatabase("page-1", "Familia"))
        val controller = controller()
        controller.setToken(" ntn_family ")
        controller.connect()
        val state = controller.state.value
        assertEquals(OnboardingStep.MAPPING, state.step)
        assertEquals("ntn_family", state.token)
        assertEquals(
            NotionDbIds("db-cal", "db-todo", "db-shop", "db-movies", "db-shows"),
            state.selections
        )
        assertEquals(familyDatabases, state.databases)
        assertEquals(listOf(NotionDatabase("page-1", "Familia")), state.pages)
        assertFalse(state.hasSavedToken)
    }

    @Test
    fun `a failed connection stays on the token step with an error`() {
        api.online = false
        val controller = controller()
        controller.setToken("ntn_bad")
        controller.connect()
        assertTrue(controller.state.value.failed)
        assertEquals(OnboardingStep.TOKEN, controller.state.value.step)
    }

    @Test
    fun `retrying after a failure rediscovers`() {
        api.online = false
        val controller = controller()
        controller.setToken("ntn_family")
        controller.connect()
        assertTrue(controller.state.value.failed)
        api.online = true
        api.databases = familyDatabases
        controller.retry()
        assertEquals(OnboardingStep.MAPPING, controller.state.value.step)
        assertFalse(controller.state.value.failed)
    }

    @Test
    fun `a saved token skips the token step and shows the mapping`() {
        prefs.edit().putString("notion_token", "ntn_saved").apply()
        api.databases = familyDatabases
        val controller = controller()
        val state = controller.state.value
        assertTrue(state.hasSavedToken)
        assertEquals("ntn_saved", state.token)
        assertEquals(OnboardingStep.MAPPING, state.step)
        assertEquals(
            NotionDbIds("db-cal", "db-todo", "db-shop", "db-movies", "db-shows"),
            state.selections
        )
    }

    @Test
    fun `an existing install with ids is configured without the onboarded flag`() {
        prefs.edit()
            .putString("notion_token", "ntn_saved")
            .putString("db_todos", "db-todo")
            .apply()
        val controller = controller()
        assertTrue(controller.isConfigured)
    }

    @Test
    fun `finish saves the token and ids, marks onboarded and invokes onCompleted`() {
        api.databases = familyDatabases
        val controller = controller()
        controller.setToken("ntn_family")
        controller.connect()
        controller.select(DatabaseKind.CALENDAR, "")
        controller.finish()
        assertEquals("ntn_family", prefs.getString("notion_token", null))
        val ids = NotionDbIds.fromPrefs(prefs, fallback = null)
        assertEquals("", ids.calendar)
        assertEquals("db-todo", ids.todos)
        assertEquals("db-shows", ids.shows)
        assertTrue(prefs.getBoolean("notion_onboarded", false))
        assertTrue(controller.isConfigured)
        assertEquals(ids, completed)
    }

    @Test
    fun `unmapped kinds with a page get created under the page and mapped`() {
        api.databases = listOf(NotionDatabase("db-cal", "Calendario Familia"))
        api.pages = listOf(NotionDatabase("page-1", "Familia"))
        val controller = controller()
        controller.setToken("ntn_family")
        controller.connect()
        controller.selectPage("page-1")
        controller.finish()
        val created = api.createdDatabases
        assertEquals(4, created.size)
        assertTrue(created.all { it.first == "page-1" })
        assertEquals(
            setOf(DatabaseKind.TODOS, DatabaseKind.SHOPPING, DatabaseKind.MOVIES, DatabaseKind.SHOWS),
            created.map { it.third }.toSet()
        )
        assertEquals(
            setOf("Tareas", "Compra", "Películas", "Series"),
            created.map { it.second }.toSet()
        )
        val ids = NotionDbIds.fromPrefs(prefs, fallback = null)
        assertEquals("db-cal", ids.calendar)
        assertTrue(ids.todos.startsWith("new-db-"))
        assertTrue(ids.shopping.startsWith("new-db-"))
        assertTrue(ids.movies.startsWith("new-db-"))
        assertTrue(ids.shows.startsWith("new-db-"))
        assertTrue(prefs.getBoolean("notion_onboarded", false))
        assertEquals(ids, completed)
        val state = controller.state.value
        assertFalse(state.creating)
        assertEquals(5, state.databases.size)
        assertTrue(state.unmappedKinds.isEmpty())
    }

    @Test
    fun `unmapped kinds without a page are skipped`() {
        api.databases = emptyList()
        api.pages = listOf(NotionDatabase("page-1", "Familia"))
        val controller = controller()
        controller.setToken("ntn_family")
        controller.connect()
        controller.finish()
        assertTrue(api.createdDatabases.isEmpty())
        assertEquals(NotionDbIds.EMPTY, NotionDbIds.fromPrefs(prefs, fallback = null))
        assertTrue(prefs.getBoolean("notion_onboarded", false))
        assertEquals(NotionDbIds.EMPTY, completed)
        assertFalse(controller.state.value.creating)
    }

    @Test
    fun `a creation failure flags the error and stays retryable on the mapping step`() {
        api.databases = emptyList()
        api.pages = listOf(NotionDatabase("page-1", "Familia"))
        val controller = controller()
        controller.setToken("ntn_family")
        controller.connect()
        controller.selectPage("page-1")
        api.online = false
        controller.finish()
        assertTrue(controller.state.value.createFailed)
        assertEquals(OnboardingStep.MAPPING, controller.state.value.step)
        assertFalse(controller.state.value.creating)
        assertTrue(api.createdDatabases.isEmpty())
        assertNull(completed)
        api.online = true
        controller.finish()
        assertEquals(5, api.createdDatabases.size)
        assertFalse(controller.state.value.createFailed)
        assertTrue(prefs.getBoolean("notion_onboarded", false))
        assertTrue(controller.isConfigured)
    }

    @Test
    fun `mapped kinds are untouched when creating the missing ones`() {
        api.databases = listOf(
            NotionDatabase("db-todo", "Tareas Familia"),
            NotionDatabase("db-shows", "Series Familia")
        )
        api.pages = listOf(NotionDatabase("page-1", "Familia"))
        val controller = controller()
        controller.setToken("ntn_family")
        controller.connect()
        controller.selectPage("page-1")
        controller.finish()
        val created = api.createdDatabases
        assertEquals(3, created.size)
        assertEquals(
            setOf(DatabaseKind.CALENDAR, DatabaseKind.SHOPPING, DatabaseKind.MOVIES),
            created.map { it.third }.toSet()
        )
        val ids = NotionDbIds.fromPrefs(prefs, fallback = null)
        assertEquals("db-todo", ids.todos)
        assertEquals("db-shows", ids.shows)
    }
}