package app.gridlauncher.data

import app.gridlauncher.domain.WidgetBounds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitsTest {
    private val today = 20_000L

    @Test
    fun toggleMarksAndUnmarksToday() {
        val read = Habit("Read")
        val done = Habits.toggle(read, today)
        assertTrue(Habits.isDone(done, today))
        assertFalse(Habits.isDone(Habits.toggle(done, today), today))
    }

    @Test
    fun newDayStartsUnticked() {
        val done = Habits.toggle(Habit("Walk"), today)
        assertFalse(Habits.isDone(done, today + 1))
    }

    @Test
    fun streakCountsBackFromTodayOrYesterday() {
        val h = Habit("Stretch", setOf(today - 3, today - 2, today - 1))
        assertEquals(3, Habits.streak(h, today))
        assertEquals(4, Habits.streak(h.copy(done = h.done + today), today))
        assertEquals(0, Habits.streak(h, today + 2))
    }

    @Test
    fun renameKeepsHistoryAndDropsBlanks() {
        val old = listOf(Habit("Read", setOf(today)), Habit("Walk", setOf(today - 1)))
        val renamed = Habits.rename(old, listOf("Walk", "  ", "Read a book", "Water"))
        assertEquals(listOf("Walk", "Read a book", "Water"), renamed.map { it.name })
        assertEquals(setOf(today - 1), renamed[0].done)
        assertEquals(setOf(today), renamed[1].done)
        assertEquals(emptySet<Long>(), renamed[2].done)
    }

    @Test
    fun oldDaysAreTrimmed() {
        val h = Habit("Old", setOf(today - Habits.KEEP_DAYS - 5, today - 1))
        assertEquals(setOf(today - 1, today), Habits.toggle(h, today).done)
    }

    @Test
    fun habitsSurviveEncoding() {
        val w = PlacedWidget(
            uid = "h",
            kind = WidgetKind.HABITS,
            appWidgetId = -1,
            bounds = WidgetBounds(0f, 0f, 300f, 150f),
            habits = listOf(Habit("Read", setOf(today, today - 1)), Habit("Walk")),
        )
        assertEquals(listOf(w), Codec.decodeWidgets(Codec.encodeWidgets(listOf(w))))
    }
}
