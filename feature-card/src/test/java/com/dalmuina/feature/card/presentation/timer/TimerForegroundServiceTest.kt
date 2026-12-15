package com.dalmuina.feature.card.presentation.timer

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.os.Looper
import com.dalmuina.domain.model.CardDomain
import com.dalmuina.domain.model.DFResult
import com.dalmuina.domain.model.DataError
import com.dalmuina.domain.model.PersistedTimerState
import com.dalmuina.domain.usecase.GetCardByIdUseCase
import com.dalmuina.domain.usecase.ObserveTimerStateUseCase
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowPowerManager
import java.time.Clock
import java.time.Duration

private const val TOTAL_MILLIS = 5_000L
private const val COUNTDOWN_MILLIS = 2_000L
private const val MARGIN_MILLIS = 300L
private const val CARD_ID = 1
private const val CARD_NAME = "Reading"
private const val RENAMED_CARD_NAME = "Reading (renamed)"

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TimerForegroundServiceTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private val clock = LooperClock()
    private val observeTimerState = mockk<ObserveTimerStateUseCase>()
    private val getCardById = mockk<GetCardByIdUseCase>()
    private val timerStates =
        MutableStateFlow<DFResult<PersistedTimerState, DataError>>(DFResult.Success(PersistedTimerState()))
    private val notificationManager get() = app.getSystemService(NotificationManager::class.java)
    private var controller: ServiceController<TimerForegroundService>? = null

    @Before
    fun setUp() {
        every { observeTimerState() } returns timerStates
        coEvery { getCardById(CARD_ID) } returns DFResult.Success(cardDomain(CARD_NAME))
        startKoin {
            modules(
                module {
                    single<ObserveTimerStateUseCase> { observeTimerState }
                    single<GetCardByIdUseCase> { getCardById }
                    single<Clock> { clock }
                },
            )
        }
    }

    @After
    fun tearDown() {
        controller?.destroy()
        stopKoin()
    }

    @Test
    fun `when the countdown ends then posts the alert once and not again in overtime`() {
        val end = startCountdown()

        advanceTo(end - MARGIN_MILLIS)
        alertNotification() shouldBe null

        advanceTo(end + MARGIN_MILLIS)
        alertNotification() shouldNotBe null
        alertNotification()?.extras?.getCharSequence(Notification.EXTRA_TITLE) shouldBe "Time's up: $CARD_NAME"

        notificationManager.cancel(TimerForegroundService.ALERT_NOTIFICATION_ID)
        advanceTo(end + COUNTDOWN_MILLIS)
        alertNotification() shouldBe null
    }

    @Test
    fun `when the lookup gives the name then the ongoing title uses it`() {
        startCountdown()
        advanceTo(clock.millis() + MARGIN_MILLIS)

        ongoingNotification()?.extras?.getCharSequence(Notification.EXTRA_TITLE) shouldBe "In progress: $CARD_NAME"
    }

    @Test
    fun `when the lookup fails then the alert title falls back to the channel name`() {
        coEvery { getCardById(CARD_ID) } returns DFResult.Error(DataError.Local.NotFound)
        val end = startCountdown()

        advanceTo(end + MARGIN_MILLIS)

        alertNotification()?.extras?.getCharSequence(Notification.EXTRA_TITLE) shouldBe "Timer finished"
    }

    @Test
    fun `when the card is renamed then the next timer state shows the new name`() {
        startCountdown()
        advanceTo(clock.millis() + MARGIN_MILLIS)
        coEvery { getCardById(CARD_ID) } returns DFResult.Success(cardDomain(RENAMED_CARD_NAME))

        pauseAt(elapsedMillis = 1_000L)

        ongoingNotification()?.extras?.getCharSequence(Notification.EXTRA_TITLE) shouldBe "In progress: $RENAMED_CARD_NAME"
    }

    @Test
    fun `when paused before the countdown ends then no alert is posted`() {
        val end = startCountdown()
        advanceTo(end - COUNTDOWN_MILLIS + MARGIN_MILLIS)

        pauseAt(elapsedMillis = 1_000L)
        advanceTo(end + MARGIN_MILLIS)

        alertNotification() shouldBe null
    }

    @Test
    fun `when paused and resumed in the countdown then the alert fires once at the new end`() {
        val firstEnd = startCountdown()
        pauseAt(elapsedMillis = 1_000L)
        advanceTo(firstEnd + MARGIN_MILLIS)
        alertNotification() shouldBe null

        val resumedEnd = clock.millis() + COUNTDOWN_MILLIS
        timerStates.value = DFResult.Success(runningState(endTimeMillis = resumedEnd, elapsedMillis = 1_000L))

        advanceTo(resumedEnd - MARGIN_MILLIS)
        alertNotification() shouldBe null

        advanceTo(resumedEnd + MARGIN_MILLIS)
        alertNotification() shouldNotBe null

        notificationManager.cancel(TimerForegroundService.ALERT_NOTIFICATION_ID)
        advanceTo(resumedEnd + COUNTDOWN_MILLIS)
        alertNotification() shouldBe null
    }

    @Test
    fun `when resumed in overtime after the alert then no alert is posted again`() {
        val end = startCountdown()
        advanceTo(end + MARGIN_MILLIS)
        alertNotification() shouldNotBe null
        notificationManager.cancel(TimerForegroundService.ALERT_NOTIFICATION_ID)

        pauseAt(elapsedMillis = TOTAL_MILLIS + 500L)
        timerStates.value =
            DFResult.Success(runningState(endTimeMillis = clock.millis() - 500L, elapsedMillis = TOTAL_MILLIS + 500L))
        advanceTo(clock.millis() + COUNTDOWN_MILLIS)

        alertNotification() shouldBe null
    }

    @Test
    fun `when the countdown ended before watchedSince then no alert is posted`() {
        val now = clock.millis()
        timerStates.value = DFResult.Success(runningState(endTimeMillis = now - 1_000L, elapsedMillis = 0L))
        startService(endTimeMillis = now - 1_000L, watchedSinceMillis = now)

        advanceTo(now + COUNTDOWN_MILLIS)

        alertNotification() shouldBe null
    }

    @Test
    fun `when started already in overtime then no alert is posted`() {
        val now = clock.millis()
        timerStates.value =
            DFResult.Success(runningState(endTimeMillis = now - 1_000L, elapsedMillis = TOTAL_MILLIS + 1_000L))
        startService(endTimeMillis = now - 1_000L, watchedSinceMillis = now - 60_000L)

        advanceTo(now + COUNTDOWN_MILLIS)

        alertNotification() shouldBe null
    }

    @Test
    fun `when destroyed after the alert then the alert is cancelled`() {
        val end = startCountdown()
        advanceTo(end + MARGIN_MILLIS)
        alertNotification() shouldNotBe null

        controller?.destroy()
        controller = null

        alertNotification() shouldBe null
    }

    @Test
    fun `when destroyed while a countdown is pending then the wake lock is released`() {
        startCountdown()
        advanceTo(clock.millis() + MARGIN_MILLIS)
        ShadowPowerManager.getLatestWakeLock().isHeld shouldBe true

        controller?.destroy()
        controller = null

        ShadowPowerManager.getLatestWakeLock().isHeld shouldBe false
    }

    @Test
    fun `when the countdown is running then the wake lock is held until the alert is posted`() {
        val end = startCountdown()
        advanceTo(end - MARGIN_MILLIS)
        ShadowPowerManager.getLatestWakeLock().isHeld shouldBe true

        advanceTo(end + MARGIN_MILLIS)

        alertNotification() shouldNotBe null
        ShadowPowerManager.getLatestWakeLock().isHeld shouldBe false
    }

    @Test
    fun `when paused then the wake lock is released`() {
        val end = startCountdown()
        advanceTo(end - MARGIN_MILLIS)
        ShadowPowerManager.getLatestWakeLock().isHeld shouldBe true

        pauseAt(elapsedMillis = 1_000L)

        ShadowPowerManager.getLatestWakeLock().isHeld shouldBe false
    }

    @Test
    fun `when the countdown ends while the name lookup is pending then the alert waits for the lookup and releases the wake lock`() {
        val gate = lookupGate()
        val end = startCountdown()
        ShadowPowerManager.getLatestWakeLock().isHeld shouldBe true

        advanceTo(end + MARGIN_MILLIS)
        alertNotification() shouldBe null
        ShadowPowerManager.getLatestWakeLock().isHeld shouldBe true

        gate.complete(Unit)
        shadowOf(Looper.getMainLooper()).idle()

        alertNotification()?.extras?.getCharSequence(Notification.EXTRA_TITLE) shouldBe "Time's up: $CARD_NAME"
        ShadowPowerManager.getLatestWakeLock().isHeld shouldBe false

        notificationManager.cancel(TimerForegroundService.ALERT_NOTIFICATION_ID)
        advanceTo(end + COUNTDOWN_MILLIS)
        alertNotification() shouldBe null
    }

    @Test
    fun `when a paused state arrives while the name lookup is pending then no alert is posted after the lookup`() {
        val gate = lookupGate()
        val end = startCountdown()
        ShadowPowerManager.getLatestWakeLock().isHeld shouldBe true

        pauseAt(elapsedMillis = 1_000L)
        ShadowPowerManager.getLatestWakeLock().isHeld shouldBe false

        advanceTo(end + MARGIN_MILLIS)
        gate.complete(Unit)
        shadowOf(Looper.getMainLooper()).idle()
        advanceTo(end + COUNTDOWN_MILLIS)

        alertNotification() shouldBe null
        ShadowPowerManager.getLatestWakeLock().isHeld shouldBe false
    }

    /** Makes every name lookup wait until the returned gate is completed. */
    private fun lookupGate(): CompletableDeferred<Unit> {
        val gate = CompletableDeferred<Unit>()
        coEvery { getCardById(CARD_ID) } coAnswers {
            gate.await()
            DFResult.Success(cardDomain(CARD_NAME))
        }
        return gate
    }

    /** Sets a running countdown ending in [COUNTDOWN_MILLIS] and starts the service on it, as the observer does. */
    private fun startCountdown(): Long {
        val now = clock.millis()
        val end = now + COUNTDOWN_MILLIS
        timerStates.value = DFResult.Success(runningState(endTimeMillis = end, elapsedMillis = 0L))
        startService(endTimeMillis = end, watchedSinceMillis = now)
        return end
    }

    /**
     * Starts the service. [endTimeMillis] is the countdown end the observer read from the timer state and
     * [watchedSinceMillis] is when the app stopped being visible.
     */
    private fun startService(
        endTimeMillis: Long,
        watchedSinceMillis: Long,
    ) {
        val intent =
            TimerForegroundService.startIntent(
                app,
                endTimeMillis = endTimeMillis,
                watchedSinceMillis = watchedSinceMillis,
            )
        controller = Robolectric.buildService(TimerForegroundService::class.java, intent).create().startCommand(0, 1)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun pauseAt(elapsedMillis: Long) {
        timerStates.value =
            DFResult.Success(runningState(endTimeMillis = null, elapsedMillis = elapsedMillis, isRunning = false))
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun runningState(
        endTimeMillis: Long?,
        elapsedMillis: Long,
        isRunning: Boolean = true,
    ) = PersistedTimerState(
        totalMillis = TOTAL_MILLIS,
        remainingMillis = TOTAL_MILLIS - elapsedMillis,
        isRunning = isRunning,
        endTimeMillis = endTimeMillis,
        elapsedMillis = elapsedMillis,
        cardId = CARD_ID,
    )

    private fun cardDomain(name: String) =
        CardDomain(
            id = CARD_ID,
            name = name,
            durationMillis = TOTAL_MILLIS,
            completedAt = null,
            postponedAt = null,
            order = null,
        )

    private fun alertNotification(): Notification? =
        shadowOf(notificationManager).getNotification(TimerForegroundService.ALERT_NOTIFICATION_ID)

    private fun ongoingNotification(): Notification? = shadowOf(notificationManager).getNotification(TimerForegroundService.NOTIFICATION_ID)

    private fun advanceTo(millis: Long) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(millis - clock.millis()))
    }
}
