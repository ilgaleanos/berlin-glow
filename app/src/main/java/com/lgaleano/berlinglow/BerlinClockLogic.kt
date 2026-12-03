package com.lgaleano.berlinglow

/** Port of src/berlin_clock.py: pure Berlin-clock (Mengenlehreuhr) logic. */
object BerlinClockLogic {

    fun litCount(row: String, value: Int): Int = when (row) {
        "hours_5" -> value / 5
        "hours_1" -> value % 5
        "minutes_5" -> value / 5
        "minutes_1" -> value % 5
        else -> 0
    }

    fun lampOn(row: String, i: Int, value: Int): Boolean = litCount(row, value) > i

    private val redMinutes5 = setOf(2, 5, 8)

    /** "red" or "yellow" */
    fun lampColor(row: String, i: Int): String = when (row) {
        "hours_5", "hours_1" -> "red"
        "minutes_5" -> if (i in redMinutes5) "red" else "yellow"
        else -> "yellow"
    }

    /** week: Calendar.DAY_OF_WEEK style value (1=Sunday..7=Saturday), i: 0..6 = Mon..Sun. */
    enum class WeekState { PAST, TODAY, OFF }

    fun weekState(i: Int, calendarDayOfWeek: Int): WeekState {
        // calendarDayOfWeek: 1=Sunday..7=Saturday -> Xiaomi-style 0=Sunday..6=Saturday
        val week = calendarDayOfWeek - 1
        val today = ((week - 1) % 7 + 7) % 7
        return when {
            i < today -> WeekState.PAST
            i == today -> WeekState.TODAY
            else -> WeekState.OFF
        }
    }
}
