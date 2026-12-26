package com.familyboard.phone

import androidx.test.core.app.ApplicationProvider
import com.familyboard.tv.data.NotionOptions
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = TestFamilyBoardApp::class)
class SyncControllerTest {

    private lateinit var app: TestFamilyBoardApp

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.prefs.edit().putString("notion_token", "tok").apply()
    }

    @Test
    fun `successful sync marks Synced and caches the options`() = runBlocking {
        app.fake.options = NotionOptions(who = listOf("Papa", "Mama"))
        val controller = SyncController(app, app.repository, { "tok" }, this)
        controller.syncNow()
        controller.status.first { it is SyncStatus.Synced || it is SyncStatus.Error }
        assertEquals(SyncStatus.Synced, controller.status.value)
        assertEquals(listOf("Papa", "Mama"), controller.options.value.who)
        assertEquals("Papa\nMama", app.prefs.getString("opt_who", null))
    }

    @Test
    fun `failed sync reports an error with a message`() = runBlocking {
        app.fake.online = false
        val controller = SyncController(app, app.repository, { "tok" }, this)
        controller.syncNow()
        controller.status.first { it is SyncStatus.Error }
        val status = controller.status.value
        assertTrue(status is SyncStatus.Error)
        assertTrue((status as SyncStatus.Error).message.isNotBlank())
    }

    @Test
    fun `blank token never syncs`() = runBlocking {
        val controller = SyncController(app, app.repository, { "" }, this)
        controller.syncNow()
        assertEquals(SyncStatus.Idle, controller.status.value)
    }
}