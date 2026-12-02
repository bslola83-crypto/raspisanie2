package app.lessons.widget

import java.time.LocalTime

object Config {
    const val SHEET_ID = "1ir8-XFeAcXx_KzEFNf-PDKLlXmcuUFZog2N_1xLefxM"

    // Твой класс. \u0410 = кириллическая «А» (7 А). Пробелы и латинская A при поиске игнорируются.
    const val CLASS_NAME = "7\u0410"

    // Названия вкладок в таблице: понедельник ... суббота
    val DAY_SHEETS = listOf("ПОНЕДЕЛЬНИК", "ВТОРНИК", "СРЕДА", "ЧЕТВЕРГ", "ПЯТНИЦА", "СУББОТА")

    // Расписание звонков: номер урока -> (начало, конец)
    val BELLS: Map<Int, Pair<LocalTime, LocalTime>> = mapOf(
        0 to (LocalTime.of(13, 10) to LocalTime.of(13, 50)),
        1 to (LocalTime.of(14, 0) to LocalTime.of(14, 40)),
        2 to (LocalTime.of(14, 50) to LocalTime.of(15, 30)),
        3 to (LocalTime.of(15, 40) to LocalTime.of(16, 20)),
        4 to (LocalTime.of(16, 30) to LocalTime.of(17, 10)),
        5 to (LocalTime.of(17, 20) to LocalTime.of(18, 0)),
        6 to (LocalTime.of(18, 5) to LocalTime.of(18, 45)),
    )
}
