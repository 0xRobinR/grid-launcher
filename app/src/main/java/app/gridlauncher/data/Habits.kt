package app.gridlauncher.data

import java.time.LocalDate

data class Habit(val name: String, val done: Set<Long> = emptySet())

object Habits {
    const val MAX = 6
    const val NAME_LENGTH = 40
    const val KEEP_DAYS = 400L

    fun today(): Long = LocalDate.now().toEpochDay()

    fun isDone(habit: Habit, today: Long): Boolean = today in habit.done

    fun toggle(habit: Habit, today: Long): Habit {
        val done = if (today in habit.done) habit.done - today else habit.done + today
        return habit.copy(done = trim(done, today))
    }

    fun streak(habit: Habit, today: Long): Int {
        var day = if (today in habit.done) today else today - 1
        var count = 0
        while (day in habit.done) {
            count++
            day--
        }
        return count
    }

    fun doneToday(habits: List<Habit>, today: Long): Int = habits.count { today in it.done }

    fun rename(old: List<Habit>, names: List<String>): List<Habit> {
        val wanted = names.map { it.trim().take(NAME_LENGTH) }.filter { it.isNotEmpty() }.take(MAX)
        val byName = wanted.map { name -> old.firstOrNull { it.name == name } }
        val spare = old.filter { it !in byName }.toMutableList()
        return wanted.mapIndexed { i, name ->
            val match = byName[i] ?: spare.removeFirstOrNull()
            Habit(name, match?.done.orEmpty())
        }
    }

    fun trim(done: Set<Long>, today: Long): Set<Long> = done.filterTo(HashSet()) { it in (today - KEEP_DAYS)..today }
}
