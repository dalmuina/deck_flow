package com.dalmuina.domain.usecase

import com.dalmuina.domain.CardLocalDataSource
import com.dalmuina.domain.model.DFResult
import com.dalmuina.domain.model.DataError
import com.dalmuina.domain.model.map
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import java.time.LocalDate

/**
 * Consecutive days, ending today, on which the card was completed. A card not yet completed today
 * keeps the streak it had through yesterday, so the streak only breaks once a full day is missed.
 */
class GetCardStreakUseCase(
    private val repository: CardLocalDataSource,
    private val clock: Clock,
) {
    operator fun invoke(cardId: Int): Flow<DFResult<Int, DataError>> =
        repository
            .getDailyStatsForCard(cardId, fromDay = 0L, toDay = clock.millis())
            .map { result ->
                result.map { stats ->
                    val completedDays =
                        stats
                            .filter { it.completedCount > 0 }
                            .map { Instant.ofEpochMilli(it.dayStart).atZone(clock.zone).toLocalDate() }
                            .toSet()
                    countStreak(completedDays, LocalDate.now(clock))
                }
            }

    private fun countStreak(
        completedDays: Set<LocalDate>,
        today: LocalDate,
    ): Int {
        var day = if (today in completedDays) today else today.minusDays(1)
        var streak = 0
        while (day in completedDays) {
            streak++
            day = day.minusDays(1)
        }
        return streak
    }
}
