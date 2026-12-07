package space.o4bit.projectasteria.ui.theme

import space.o4bit.projectasteria.ui.components.BackgroundType
import java.time.LocalDate
import java.time.Month
import java.time.MonthDay

enum class SeasonalEvent(
    val displayName: String,
    val backgroundType: BackgroundType,
    val greetings: List<String>
) {
    HALLOWEEN(
        displayName = "Halloween",
        backgroundType = BackgroundType.HALLOWEEN,
        greetings = listOf(
            "Haunted Horizons",
            "Phantom Nebula",
            "Eerie Eclipse",
            "Dark Matter Night",
            "Cosmic Apparitions",
            "Shadow of the Void"
        )
    ),
    NEW_YEAR(
        displayName = "New Year",
        backgroundType = BackgroundType.FIREWORKS,
        greetings = listOf(
            "New Orbit Ahead",
            "Happy New Year",
            "Supernova Celebration",
            "Another Trip Around the Sun",
            "Starlight Finale"
        )
    ),
    WINTER_HOLIDAYS(
        displayName = "Winter Holidays",
        backgroundType = BackgroundType.SNOW,
        greetings = listOf(
            "Winter Solstice",
            "Cryogenic Cosmos",
            "Starlight and Frost",
            "Polaris Season",
            "Silent Starfield"
        )
    );

    fun matches(date: LocalDate): Boolean = when (this) {
        HALLOWEEN ->
            (date.month == Month.OCTOBER && date.dayOfMonth >= 24) ||
                (date.month == Month.NOVEMBER && date.dayOfMonth == 1)

        NEW_YEAR ->
            (date.month == Month.DECEMBER && date.dayOfMonth == 31) ||
                (date.month == Month.JANUARY && date.dayOfMonth == 1)

        WINTER_HOLIDAYS ->
            (date.month == Month.DECEMBER && date.dayOfMonth >= 20) ||
                (date.month == Month.JANUARY && date.dayOfMonth <= 7)
    }

    fun endDate(date: LocalDate): LocalDate {
        val finalDay = when (this) {
            HALLOWEEN -> MonthDay.of(11, 1)
            NEW_YEAR -> MonthDay.of(1, 1)
            WINTER_HOLIDAYS -> MonthDay.of(1, 7)
        }
        val thisYear = finalDay.atYear(date.year)
        return if (thisYear >= date) thisYear else finalDay.atYear(date.year + 1)
    }

    fun greetingFor(date: LocalDate = LocalDate.now()): String {
        if (greetings.isEmpty()) return ""
        val seed = date.year * 1000 + date.dayOfYear + ordinal * 31
        val index = ((seed % greetings.size) + greetings.size) % greetings.size
        return greetings[index]
    }

    companion object {
        fun on(date: LocalDate = LocalDate.now()): SeasonalEvent? =
            entries.firstOrNull { it.matches(date) }

        fun SeasonalEvent?.backgroundOver(
            userChoice: BackgroundType,
            seasonalEnabled: Boolean
        ): BackgroundType =
            if (seasonalEnabled && this != null && userChoice != BackgroundType.NONE) backgroundType else userChoice
    }
}
