package com.dalmuina.domain.model

import io.kotest.matchers.shouldBe
import org.junit.Test

class PersistedTimerStateTest {
    @Test
    fun `when pausedAt while running then freezes remaining and elapsed`() {
        val now = 10_000L
        val state =
            PersistedTimerState(
                totalMillis = 5_000L,
                endTimeMillis = now + 2_000L,
                isRunning = true,
                cardId = 1,
            )

        val paused = state.pausedAt(now)

        paused.isRunning shouldBe false
        paused.endTimeMillis shouldBe null
        paused.elapsedMillis shouldBe 3_000L
        paused.remainingMillis shouldBe 2_000L
        paused.cardId shouldBe 1
    }

    @Test
    fun `when resumedAt while paused then recomputes endTimeMillis from elapsed`() {
        val now = 10_000L
        val state =
            PersistedTimerState(
                totalMillis = 5_000L,
                elapsedMillis = 3_000L,
                remainingMillis = 2_000L,
                isRunning = false,
                cardId = 2,
            )

        val resumed = state.resumedAt(now)

        resumed.isRunning shouldBe true
        resumed.endTimeMillis shouldBe now - 3_000L + 5_000L
        resumed.cardId shouldBe 2
    }

    @Test
    fun `when resumedAt with no totalMillis then does nothing`() {
        val state = PersistedTimerState(isRunning = false)

        val resumed = state.resumedAt(10_000L)

        resumed shouldBe state
    }

    @Test
    fun `when resumedAt while already running then does nothing`() {
        val state = PersistedTimerState(totalMillis = 5_000L, isRunning = true, endTimeMillis = 12_000L)

        val resumed = state.resumedAt(10_000L)

        resumed shouldBe state
    }

    @Test
    fun `when pendingCountdownEnd while running then returns endTimeMillis`() {
        val state = PersistedTimerState(totalMillis = 5_000L, elapsedMillis = 0L, isRunning = true, endTimeMillis = 15_000L)

        state.pendingCountdownEnd(watchedSince = 10_000L) shouldBe 15_000L
    }

    @Test
    fun `when pendingCountdownEnd while paused then returns null`() {
        val state = PersistedTimerState(totalMillis = 5_000L, elapsedMillis = 3_000L, isRunning = false, endTimeMillis = null)

        state.pendingCountdownEnd(watchedSince = 0L) shouldBe null
    }

    @Test
    fun `when pendingCountdownEnd resumed in overtime then returns null`() {
        val state = PersistedTimerState(totalMillis = 5_000L, elapsedMillis = 6_000L, isRunning = true, endTimeMillis = 9_000L)

        state.pendingCountdownEnd(watchedSince = 0L) shouldBe null
    }

    @Test
    fun `when pendingCountdownEnd ended before watchedSince then returns null`() {
        val state = PersistedTimerState(totalMillis = 5_000L, elapsedMillis = 0L, isRunning = true, endTimeMillis = 15_000L)

        state.pendingCountdownEnd(watchedSince = 15_000L) shouldBe null
    }

    @Test
    fun `when pendingCountdownEnd started again after a previous countdown ended then returns the new end`() {
        val restarted = PersistedTimerState(totalMillis = 5_000L, elapsedMillis = 0L, isRunning = true, endTimeMillis = 30_000L)

        restarted.pendingCountdownEnd(watchedSince = 20_000L) shouldBe 30_000L
    }
}
