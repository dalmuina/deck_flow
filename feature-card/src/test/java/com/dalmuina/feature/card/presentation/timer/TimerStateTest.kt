package com.dalmuina.feature.card.presentation.timer

import io.kotest.matchers.shouldBe
import org.junit.Test

class TimerStateTest {
    @Test
    fun `ring is full when no time has been spent`() {
        TimerState(totalMillis = 900_000L, remainingMillis = 900_000L).ringFraction() shouldBe 1f
    }

    @Test
    fun `ring is half filled when half of the time is left`() {
        TimerState(totalMillis = 900_000L, remainingMillis = 450_000L).ringFraction() shouldBe 0.5f
    }

    @Test
    fun `ring is empty when no time is left`() {
        TimerState(totalMillis = 900_000L, remainingMillis = 0L).ringFraction() shouldBe 0f
    }

    @Test
    fun `ring is empty in overtime`() {
        TimerState(totalMillis = 900_000L, remainingMillis = 0L, elapsedMillis = 960_000L, isOvertime = true)
            .ringFraction() shouldBe 0f
    }

    @Test
    fun `ring is empty when total is zero`() {
        TimerState(totalMillis = 0L, remainingMillis = 0L).ringFraction() shouldBe 0f
    }
}
