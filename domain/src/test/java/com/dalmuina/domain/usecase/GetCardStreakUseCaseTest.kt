package com.dalmuina.domain.usecase

import app.cash.turbine.test
import com.dalmuina.domain.CardLocalDataSource
import com.dalmuina.domain.model.DFResult
import com.dalmuina.domain.model.DailyStatsDomain
import com.dalmuina.domain.model.DataError
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class GetCardStreakUseCaseTest {
    private val zone = ZoneId.of("Europe/Madrid")
    private val clock = Clock.fixed(Instant.parse("2026-12-06T10:00:00Z"), zone)
    private val repository: CardLocalDataSource = mockk()

    private fun day(daysAgo: Long) =
        DailyStatsDomain(
            dayStart =
                LocalDate
                    .of(2026, 12, 6)
                    .minusDays(daysAgo)
                    .atStartOfDay(zone)
                    .toInstant()
                    .toEpochMilli(),
            totalSpentMillis = 900_000L,
            completedCount = 1,
        )

    private suspend fun streakOf(vararg stats: DailyStatsDomain): Int {
        every { repository.getDailyStatsForCard(1, 0L, clock.millis()) } returns flowOf(DFResult.Success(stats.toList()))
        var streak = -1
        GetCardStreakUseCase(repository, clock)(1).test {
            streak = (awaitItem() as DFResult.Success).data
            awaitComplete()
        }
        return streak
    }

    @Test
    fun `no history gives no streak`() = runTest { streakOf() shouldBe 0 }

    @Test
    fun `completed today and the two days before counts three`() = runTest { streakOf(day(2), day(1), day(0)) shouldBe 3 }

    @Test
    fun `not yet completed today keeps the streak through yesterday`() = runTest { streakOf(day(2), day(1)) shouldBe 2 }

    @Test
    fun `a missed day breaks the streak`() = runTest { streakOf(day(3), day(2), day(0)) shouldBe 1 }

    @Test
    fun `last completion two days ago gives no streak`() = runTest { streakOf(day(2), day(3)) shouldBe 0 }

    @Test
    fun `database error is passed through`() =
        runTest {
            val error = DFResult.Error(DataError.Local.Unknown(RuntimeException()))
            every { repository.getDailyStatsForCard(1, 0L, clock.millis()) } returns flowOf(error)

            GetCardStreakUseCase(repository, clock)(1).test {
                awaitItem() shouldBe error
                awaitComplete()
            }
        }
}
