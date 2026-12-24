package com.familyboard.tv.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "es")
class ChangeBadgeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun task(id: String, completed: Boolean) = FamilyTask(id, "Tarea", "", completed)

    @Test
    fun countsUnseenItemsAsNew() {
        val previous = mapOf("a" to false, "b" to true)
        val fresh = listOf(task("a", false), task("b", true), task("c", false))
        val delta = diffSync(previous, fresh, FamilyTask::id, FamilyTask::completed)
        assertEquals(1, delta.newItems)
        assertEquals(0, delta.newlyDone)
    }

    @Test
    fun countsItemsCompletedSinceLastSync() {
        val delta = diffSync(
            mapOf("a" to false),
            listOf(task("a", true)),
            FamilyTask::id,
            FamilyTask::completed
        )
        assertEquals(0, delta.newItems)
        assertEquals(1, delta.newlyDone)
    }

    @Test
    fun ignoresUnchangedItems() {
        val previous = mapOf("a" to true, "b" to false)
        val fresh = listOf(task("a", true), task("b", false))
        val delta = diffSync(previous, fresh, FamilyTask::id, FamilyTask::completed)
        assertEquals(0, delta.newItems)
        assertEquals(0, delta.newlyDone)
    }

    @Test
    fun worksWithGroceryItems() {
        val delta = diffSync(
            emptyMap(),
            listOf(GroceryItem("g", "Leche", "", false)),
            GroceryItem::id,
            GroceryItem::completed
        )
        assertEquals(1, delta.newItems)
    }

    @Test
    fun labelsUseSingularAndPlural() {
        assertEquals("1 tarea nueva", ChangeBadge(newTasks = 1).label(context))
        assertEquals("2 tareas nuevas", ChangeBadge(newTasks = 2).label(context))
        assertEquals("1 compra nueva", ChangeBadge(newGroceries = 1).label(context))
        assertEquals("3 compras nuevas", ChangeBadge(newGroceries = 3).label(context))
        assertEquals("1 tarea hecha", ChangeBadge(doneTasks = 1).label(context))
        assertEquals("2 compras hechas", ChangeBadge(doneGroceries = 2).label(context))
    }

    @Test
    fun joinsMultipleLabels() {
        assertEquals(
            "2 tareas nuevas · 1 compra nueva",
            ChangeBadge(newTasks = 2, newGroceries = 1).label(context)
        )
        assertEquals(
            "1 tarea nueva · 2 compras hechas",
            ChangeBadge(newTasks = 1, doneGroceries = 2).label(context)
        )
    }

    @Test
    fun emptyBadgeHasNoLabel() {
        assertTrue(ChangeBadge().isEmpty)
        assertNull(ChangeBadge().label(context))
    }

    @Test
    fun accumulatingBadgesAddsCounts() {
        val badge = ChangeBadge(newTasks = 1) + ChangeBadge(newTasks = 1, doneGroceries = 2)
        assertEquals(ChangeBadge(newTasks = 2, doneGroceries = 2), badge)
    }

    @Test
    fun encodesAndDecodesBadge() {
        val badge = ChangeBadge(newTasks = 2, newGroceries = 1, doneTasks = 3, doneGroceries = 4)
        assertEquals(badge, ChangeBadge.decode(ChangeBadge.encode(badge)))
        assertNull(ChangeBadge.decode(null))
        assertNull(ChangeBadge.decode("basura"))
        assertNull(ChangeBadge.decode("1,2,3"))
    }
}