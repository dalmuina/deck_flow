package com.dalmuina.domain.usecase

import app.cash.turbine.test
import com.dalmuina.core.test.rules.MainDispatcherRule
import com.dalmuina.domain.CardLocalDataSource
import com.dalmuina.domain.model.DFResult
import com.dalmuina.domain.model.DailyStatsDomain
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class GetTodayDeckStatsUseCaseTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository: CardLocalDataSource = mockk()

    @Test
    fun `invoke should query deck stats from start of today in clock zone until now`() =
        runTest {
            val zone = ZoneId.of("Europe/Madrid")
            // 2026-03-21 10:00 in Madrid (UTC+1) is 09:00Z; start of that local day is 2026-03-20T23:00Z
            val clock = Clock.fixed(Instant.parse("2026-03-21T09:00:00Z"), zone)
            val startOfToday = Instant.parse("2026-03-20T23:00:00Z").toEpochMilli()
            val now = clock.millis()
            val stats = listOf(DailyStatsDomain(dayStart = startOfToday, totalSpentMillis = 900_000L, completedCount = 1))

            every { repository.getDailyStatsForDeck(1, startOfToday, now) } returns
                flowOf(DFResult.Success(stats))

            val useCase = GetTodayDeckStatsUseCase(repository = repository, clock = clock)

            useCase(1).test {
                awaitItem() shouldBe DFResult.Success(stats)
                awaitComplete()
            }

            verify(exactly = 1) { repository.getDailyStatsForDeck(1, startOfToday, now) }
        }
}
