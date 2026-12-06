package com.dalmuina.domain.usecase

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime

/** Emits today's date now and again every time the day rolls over at midnight. */
class ObserveCurrentDayUseCase(
    private val clock: Clock,
) {
    operator fun invoke(): Flow<LocalDate> =
        flow {
            while (true) {
                val now = ZonedDateTime.now(clock)
                val today = now.toLocalDate()
                emit(today)
                val nextMidnight = today.plusDays(1).atStartOfDay(clock.zone)
                delay(Duration.between(now, nextMidnight).toMillis())
            }
        }.distinctUntilChanged()
}
