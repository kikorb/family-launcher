package com.familyboard.phone.ui.watch

import androidx.test.core.app.ApplicationProvider
import com.familyboard.phone.TestFamilyBoardApp
import com.familyboard.tv.data.TmdbResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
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
class WatchViewModelTest {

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

    private fun tmdbResult(
        id: Long = 1L,
        title: String = "Toy Story",
        year: Int? = 1995,
        posterUrl: String = "https://image.tmdb.org/t/p/w342/abc123.jpg",
        rating: Double? = 8.3
    ) = TmdbResult(id, title, year, posterUrl, rating, "Synopsis", isShow = false)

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

    @Test
    fun `search maps TMDB results into the state`() = runBlocking {
        val viewModel = WatchViewModel(app, scope = vmScope, searchFn = { _, _ -> listOf(tmdbResult()) })
        viewModel.search("Toy Story")
        val ui = viewModel.searchUi.first { it.query == "Toy Story" && !it.loading }
        assertEquals(1, ui.results.size)
        assertEquals("Toy Story", ui.results.single().title)
        assertFalse(ui.failed)
    }

    @Test
    fun `search marks the state failed when TMDB returns null`() = runBlocking {
        val viewModel = WatchViewModel(app, scope = vmScope, searchFn = { _, _ -> null })
        viewModel.search("xyz")
        val ui = viewModel.searchUi.first { it.query == "xyz" && !it.loading }
        assertTrue(ui.failed)
        assertTrue(ui.results.isEmpty())
    }

    @Test
    fun `saving with a selection persists poster, tmdbId and rating`() = runBlocking {
        val viewModel = WatchViewModel(app, scope = vmScope, searchFn = { _, _ -> emptyList() })
        viewModel.add("Toy Story", 1995, "Papa", show = false, selected = tmdbResult())
        viewModel.state.first { state ->
            val row = state.items.singleOrNull()
            !state.loading && row != null && !row.id.startsWith("local_")
        }
        val item = viewModel.state.value.items.single()
        assertEquals("Toy Story", item.title)
        assertEquals(1995, item.year)
        assertEquals("https://image.tmdb.org/t/p/w342/abc123.jpg", item.posterUrl)
        assertEquals(1L, item.tmdbId)
        assertEquals(8.3, item.rating)
        val row = app.fake.watches.values.single()
        assertEquals("Toy Story", row.title)
        assertEquals("https://image.tmdb.org/t/p/w342/abc123.jpg", row.posterUrl)
        assertEquals(1L, row.tmdbId)
    }

    @Test
    fun `edited fields win over the selected result`() = runBlocking {
        val viewModel = WatchViewModel(app, scope = vmScope, searchFn = { _, _ -> emptyList() })
        viewModel.add("Toy Story", 2010, "Papa", show = false, selected = tmdbResult())
        viewModel.state.first { state ->
            val row = state.items.singleOrNull()
            !state.loading && row != null && !row.id.startsWith("local_")
        }
        val item = viewModel.state.value.items.single()
        assertEquals(2010, item.year)
        assertEquals("Toy Story", item.title)
        assertEquals(1L, item.tmdbId)
        assertEquals(8.3, item.rating)

        viewModel.update(item.id, "Toy Story 2", 1999, "Papa", show = false, selected = tmdbResult(), existing = item)
        viewModel.state.first { it.items.single().title == "Toy Story 2" }
        val edited = viewModel.state.value.items.single()
        assertEquals("Toy Story 2", edited.title)
        assertEquals(1999, edited.year)
        assertEquals("https://image.tmdb.org/t/p/w342/abc123.jpg", edited.posterUrl)
        assertEquals(1L, edited.tmdbId)
    }

    @Test
    fun `editing without a selection preserves poster, rating and tmdbId`() = runBlocking {
        val viewModel = WatchViewModel(app, scope = vmScope, searchFn = { _, _ -> emptyList() })
        viewModel.add("Toy Story", 1995, "Papa", show = false, selected = tmdbResult())
        viewModel.state.first { state ->
            val row = state.items.singleOrNull()
            !state.loading && row != null && !row.id.startsWith("local_")
        }
        val item = viewModel.state.value.items.single()
        viewModel.update(item.id, "Toy Story", 1995, "Mama", show = false, selected = null, existing = item)
        viewModel.state.first { it.items.single().who == "Mama" }
        val edited = viewModel.state.value.items.single()
        assertEquals("Toy Story", edited.title)
        assertEquals("https://image.tmdb.org/t/p/w342/abc123.jpg", edited.posterUrl)
        assertEquals(1L, edited.tmdbId)
        assertEquals(8.3, edited.rating)
    }

    @Test
    fun `changing the title clears the selection`() {
        val viewModel = WatchViewModel(app, scope = vmScope, searchFn = { _, _ -> emptyList() })
        val result = tmdbResult()
        viewModel.select(result)
        assertEquals(result, viewModel.selected.value)
        viewModel.search("Toy")
        assertNull(viewModel.selected.value)
    }
}