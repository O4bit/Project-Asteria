package space.o4bit.projectasteria.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import space.o4bit.projectasteria.ui.components.backgrounds.rememberIsResumed
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlin.random.Random

internal object BackgroundShuffle {
    private var launchChoice: BackgroundType? = null

    @Synchronized
    fun beginLaunch() {
        launchChoice = null
    }

    @Synchronized
    fun choose(
        interval: RandomInterval,
        date: LocalDate,
        matrixUnlocked: Boolean,
        previousLaunch: BackgroundType?
    ): BackgroundType {
        val pool = BackgroundType.selectable(matrixUnlocked).filter { it != BackgroundType.NONE && it != BackgroundType.RANDOM }
        val day = date.toEpochDay()
        return when (interval) {
            RandomInterval.ON_LAUNCH -> launchChoice?.takeIf(pool::contains)
                ?: pool.filterNot { it == previousLaunch }.ifEmpty { pool }.random().also { launchChoice = it }
            RandomInterval.DAILY -> calendarPick(day, pool)
            RandomInterval.EVERY_3_DAYS -> calendarPick(Math.floorDiv(day, 3L), pool)
        }
    }

    private fun calendarPick(period: Long, pool: List<BackgroundType>): BackgroundType {
        val poolSize = pool.size.toLong()
        val round = Math.floorDiv(period, poolSize)
        val index = Math.floorMod(period, poolSize).toInt()
        val order = shuffledRound(pool, round)
        if (index >= 2 || order.first() != shuffledRound(pool, round - 1).last()) return order[index]
        return order[1 - index]
    }

    private fun shuffledRound(pool: List<BackgroundType>, round: Long): List<BackgroundType> =
        pool.shuffled(Random(round xor 0x41535445524941L))
}

@Composable
internal fun rememberBackgroundDate(): LocalDate {
    var date by remember { mutableStateOf(LocalDate.now()) }
    val isResumed by rememberIsResumed()
    LaunchedEffect(isResumed) {
        if (!isResumed) return@LaunchedEffect
        while (true) {
            val now = ZonedDateTime.now()
            date = now.toLocalDate()
            val midnight = date.plusDays(1).atStartOfDay(now.zone)
            delay(Duration.between(now, midnight).toMillis().coerceIn(1L, 60_000L))
        }
    }
    return date
}
