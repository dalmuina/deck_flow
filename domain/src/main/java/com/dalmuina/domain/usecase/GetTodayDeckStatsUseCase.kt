package com.dalmuina.domain.usecase

import com.dalmuina.domain.CardLocalDataSource
import com.dalmuina.domain.model.DFResult
import com.dalmuina.domain.model.DailyStatsDomain
import com.dalmuina.domain.model.DataError
import kotlinx.coroutines.flow.Flow
import java.time.Clock
import java.time.LocalDate

class GetTodayDeckStatsUseCase(
    private val repository: CardLocalDataSource,
    private val clock: Clock,
) {
    operator fun invoke(deckId: Int): Flow<DFResult<List<DailyStatsDomain>, DataError>> {
        val startOfToday =
            LocalDate
                .now(clock)
                .atStartOfDay(clock.zone)
                .toInstant()
                .toEpochMilli()
        return repository.getDailyStatsForDeck(deckId, startOfToday, clock.millis())
    }
}
