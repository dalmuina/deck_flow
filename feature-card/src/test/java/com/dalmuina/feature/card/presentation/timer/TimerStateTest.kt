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

    @Test
    fun `display rounds a running countdown up to the whole second`() {
        TimerState(totalMillis = 900_000L, remainingMillis = 899_998L, isRunning = true)
            .displayMillis() shouldBe 900_000L
    }

    @Test
    fun `display rounds a running countdown up after the first second`() {
        TimerState(totalMillis = 900_000L, remainingMillis = 898_997L, isRunning = true)
            .displayMillis() shouldBe 899_000L
    }

    @Test
    fun `display shows the full duration when paused and untouched`() {
        TimerState(totalMillis = 900_000L, remainingMillis = 900_000L, isRunning = false)
            .displayMillis() shouldBe 900_000L
    }

    @Test
    fun `display counts up the overtime`() {
        TimerState(totalMillis = 900_000L, elapsedMillis = 961_500L, isOvertime = true)
            .displayMillis() shouldBe 61_500L
    }
}

class RoundUpToSecondTest {
    @Test
    fun `zero stays zero`() {
        0L.roundUpToSecond() shouldBe 0L
    }

    @Test
    fun `a whole second stays unchanged`() {
        1_000L.roundUpToSecond() shouldBe 1_000L
    }

    @Test
    fun `a partial second rounds up`() {
        1_001L.roundUpToSecond() shouldBe 2_000L
        1L.roundUpToSecond() shouldBe 1_000L
    }
}
