package com.familyboard.phone.ui.calendar

import androidx.test.core.app.ApplicationProvider
import com.familyboard.phone.TestFamilyBoardApp
import com.familyboard.phone.ui.tasks.TasksViewModel
import com.familyboard.tv.data.dayHasAnything
import com.familyboard.tv.data.dueOn
import com.familyboard.tv.data.orderedForDay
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
import java.time.LocalDate
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@Config(application = TestFamilyBoardApp::class)
class CalendarViewModelTest {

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
    fun `add event lands on the chosen day`() = runBlocking {
        val viewModel = CalendarViewModel(app, scope = vmScope)
        viewModel.add("Cumple de Laura", LocalDate.of(2026, 12, 25), "10:00", "Celebracion", true)
        viewModel.events.first { it.isNotEmpty() }
        val event = viewModel.events.value.single()
        assertEquals("Cumple de Laura", event.title)
        assertEquals("2026-12-25", event.date)
        assertEquals("10:00", event.time)
        assertEquals("Celebracion", event.type)
        assertTrue(event.repeatsYearly)
        assertEquals(1, viewModel.events.value.orderedForDay("2026-12-25").size)
    }

    @Test
    fun `day summary includes due tasks`() = runBlocking {
        val tasksViewModel = TasksViewModel(app, scope = vmScope)
        val calendarViewModel = CalendarViewModel(app, scope = vmScope)
        tasksViewModel.add("lavar el coche", "Papa", "2026-12-28")
        calendarViewModel.tasks.first { it.isNotEmpty() }
        assertTrue(calendarViewModel.tasks.value.dueOn("2026-12-28").isNotEmpty())
        assertTrue(dayHasAnything(emptyList(), calendarViewModel.tasks.value, "2026-12-28"))
        assertFalse(dayHasAnything(emptyList(), calendarViewModel.tasks.value, "2026-12-29"))
    }

    @Test
    fun `day selection and month navigation`() = runBlocking {
        val viewModel = CalendarViewModel(app, scope = vmScope)
        viewModel.selectDay(LocalDate.of(2027, 1, 2))
        assertEquals(LocalDate.of(2027, 1, 2), viewModel.selectedDate.value)
        viewModel.nextMonth()
        assertEquals(YearMonth.now().plusMonths(1), viewModel.month.value)
        viewModel.previousMonth()
        assertEquals(YearMonth.now(), viewModel.month.value)
        viewModel.goToday()
        assertEquals(LocalDate.now(), viewModel.selectedDate.value)
    }
}