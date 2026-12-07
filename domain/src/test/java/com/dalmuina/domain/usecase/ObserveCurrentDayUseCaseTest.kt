package com.dalmuina.domain.usecase

import app.cash.turbine.test
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class ObserveCurrentDayUseCaseTest {
    // A clock that follows the virtual time of the test scheduler.
    private fun TestScope.virtualClock(start: Instant): Clock =
        object : Clock() {
            override fun getZone(): ZoneId = ZoneOffset.UTC

            override fun withZone(zone: ZoneId): Clock = this

            override fun instant(): Instant = start.plusMillis(currentTime)
        }

    @Test
    fun `emits today and then the next day when midnight passes`() =
        runTest {
            val clock = virtualClock(Instant.parse("2026-12-06T23:59:00Z"))

            ObserveCurrentDayUseCase(clock)().test {
                awaitItem() shouldBe LocalDate.of(2026, 12, 6)
                awaitItem() shouldBe LocalDate.of(2026, 12, 7)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
