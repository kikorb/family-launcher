package com.familyboard.tv.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.familyboard.tv.data.TmdbResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FamilyRepositoryTest {
    private lateinit var db: FamilyDatabase
    private lateinit var notion: FakeNotionApi
    private lateinit var repository: FamilyRepository
    private var token = "tok"

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, FamilyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        notion = FakeNotionApi()
        repository = FamilyRepository(db, notion) { token }
    }

    private fun run(block: suspend () -> Unit) = runBlocking { block() }

    private fun movies() = runBlocking { repository.watch(false).first() }

    @Test
    fun `offline create stays local and syncs once online`() = run {
        notion.online = false
        repository.addTask("lavar el coche", "Papa")
        val local = repository.tasks().first()
        assertEquals(1, local.size)
        assertTrue(local.single().id.startsWith("local_"))

        repository.sync()
        assertEquals(1, repository.tasks().first().size)
        assertTrue(notion.tasks.isEmpty())

        notion.online = true
        repository.sync()
        val synced = repository.tasks().first()
        assertEquals(1, synced.size)
        assertTrue(synced.single().id.startsWith("n"))
        assertEquals(1, notion.tasks.size)
    }

    @Test
    fun `toggle pushes status to notion`() = run {
        repository.addTask("recoger la mesa", "Mama")
        val id = repository.tasks().first().single().id
        repository.setTaskCompleted(id, true)
        assertTrue(notion.tasks[id]?.completed == true)
        assertTrue(repository.tasks().first().single().completed)
    }

    @Test
    fun `remote edit overwrites clean local row`() = run {
        notion.tasks["n0"] = com.familyboard.tv.data.FamilyTask("n0", "original", "Papa", false, null)
        repository.sync()
        notion.tasks["n0"] = com.familyboard.tv.data.FamilyTask("n0", "editada desde el movil", "Papa", false, null)
        repository.sync()
        val task = repository.tasks().first().single()
        assertEquals("editada desde el movil", task.text)
    }

    @Test
    fun `dirty local edit wins and is pushed`() = run {
        notion.tasks["n0"] = com.familyboard.tv.data.FamilyTask("n0", "original", "Papa", false, null)
        repository.sync()
        notion.online = false
        repository.updateTask("n0", "texto local", "Mama")
        notion.tasks["n0"] = com.familyboard.tv.data.FamilyTask("n0", "edicion remota concurrente", "Papa", false, null)
        notion.online = true
        repository.sync()
        assertEquals("texto local", repository.tasks().first().single().text)
        assertEquals("texto local", notion.tasks["n0"]?.text)
    }

    @Test
    fun `remote delete drops clean local row`() = run {
        notion.tasks["n0"] = com.familyboard.tv.data.FamilyTask("n0", "tarea", "", false, null)
        repository.sync()
        assertEquals(1, repository.tasks().first().size)
        notion.tasks.clear()
        repository.sync()
        assertTrue(repository.tasks().first().isEmpty())
    }

    @Test
    fun `offline create then delete never reaches notion`() = run {
        notion.online = false
        repository.addTask("borrador", "")
        repository.deleteTask(repository.tasks().first().single().id)
        assertTrue(repository.tasks().first().isEmpty())
        notion.online = true
        repository.sync()
        assertTrue(notion.tasks.isEmpty())
        assertTrue(repository.tasks().first().isEmpty())
    }

    @Test
    fun `task due date round trip`() = run {
        repository.addTask("lavar el coche", "Papa", dueDate = "2026-12-28")
        val id = repository.tasks().first().single().id
        assertEquals("2026-12-28", notion.tasks[id]?.dueDate)
        repository.updateTask(id, "lavar el coche", "Papa", dueDate = "2026-12-30")
        assertEquals("2026-12-30", repository.tasks().first().single().dueDate)
        assertEquals("2026-12-30", notion.tasks[id]?.dueDate)
        repository.updateTask(id, "lavar el coche", "Papa", dueDate = "")
        assertNull(repository.tasks().first().single().dueDate)
        assertNull(notion.tasks[id]?.dueDate)
    }

    @Test
    fun `migration v1 to v2 adds the dueDate column`() {
        val helper = db.openHelper.writableDatabase
        helper.execSQL("DROP TABLE TaskEntity")
        helper.execSQL(
            "CREATE TABLE TaskEntity (id TEXT NOT NULL PRIMARY KEY, text TEXT NOT NULL, assignee TEXT, " +
                "completed INTEGER NOT NULL, completedAt INTEGER, dirty INTEGER NOT NULL, deleted INTEGER NOT NULL)"
        )
        helper.execSQL("INSERT INTO TaskEntity VALUES ('n0', 'tarea', 'Papa', 0, NULL, 0, 0)")
        FamilyDatabase.MIGRATION_1_2.migrate(helper)
        helper.execSQL("INSERT INTO TaskEntity VALUES ('n1', 'otra', NULL, 0, NULL, 0, 0, NULL)")
        val cursor = helper.query("SELECT dueDate FROM TaskEntity WHERE id = 'n1'")
        assertTrue(cursor.moveToFirst())
        assertNull(cursor.getString(0))
        cursor.close()
    }

    @Test
    fun `grocery round trip`() = run {
        repository.addGrocery("leche", "Lacteos")
        val id = repository.groceries().first().single().id
        repository.setGroceryCompleted(id, true)
        assertTrue(notion.groceries[id]?.completed == true)
        repository.updateGrocery(id, "leche entera", "Lacteos")
        assertEquals("leche entera", repository.groceries().first().single().text)
    }

    @Test
    fun `event round trip`() = run {
        repository.addEvent("Cumple de Laura", "2026-12-25", "10:00", "Celebracion", repeatsYearly = true)
        val id = repository.events().first().single().id
        assertTrue(id.startsWith("n"))
        assertTrue(notion.events[id]?.repeatsYearly == true)
        repository.updateEvent(id, "Cumple de Laura", "11:00", "Celebracion", repeatsYearly = false)
        assertEquals("11:00", repository.events().first().single().time)
    }

    @Test
    fun `watch round trip`() = run {
        val result = TmdbResult(123L, "Mama", 2013, "poster.jpg", 6.4, "Una familia", isShow = false)
        repository.addWatch(result, isShow = false, who = "Papa")
        val id = movies().single().id
        assertTrue(id.startsWith("n"))
        repository.setWatchWatched(id, true)
        assertTrue(notion.watches[id]?.watched == true)
        assertTrue(movies().single().watched)
        repository.deleteWatch(id)
        assertTrue(movies().isEmpty())
        assertTrue(notion.watches.isEmpty())
    }

    @Test
    fun `no token keeps everything local`() = run {
        token = ""
        repository.addTask("sin sincronizar", "")
        repository.sync()
        assertEquals(1, repository.tasks().first().size)
        assertTrue(notion.tasks.isEmpty())
    }
}