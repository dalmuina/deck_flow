package com.dalmuina.feature.card.presentation.timer

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Looper
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.ComponentActivity
import androidx.core.app.NotificationCompat
import com.dalmuina.domain.model.DFResult
import com.dalmuina.domain.model.DataError
import com.dalmuina.domain.model.PersistedTimerState
import com.dalmuina.domain.usecase.ObserveTimerStateUseCase
import com.dalmuina.feature.card.R
import io.kotest.matchers.comparables.shouldBeGreaterThanOrEqualTo
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

private const val TOTAL_MILLIS = 5_000L
private const val COUNTDOWN_MILLIS = 2_000L
private const val MARGIN_MILLIS = 300L
private const val AFTER_END_MILLIS = 1_500L
private const val LONG_COUNTDOWN_MILLIS = 60_000L
private const val CARD_ID = 1

/** Application context whose Vibrator service is a mock, so every vibration can be counted. */
private class VibratingContext(
    base: Context,
    private val vibrator: Vibrator,
) : ContextWrapper(base) {
    override fun getSystemService(name: String): Any? = if (name == VIBRATOR_SERVICE) vibrator else super.getSystemService(name)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TimerVisibilityObserverTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private val clock = LooperClock()
    private val observeTimerState = mockk<ObserveTimerStateUseCase>()
    private val timerStates =
        MutableStateFlow<DFResult<PersistedTimerState, DataError>>(DFResult.Success(PersistedTimerState()))
    private val vibrator = mockk<Vibrator>(relaxed = true)
    private lateinit var activity: ComponentActivity
    private lateinit var observer: TimerVisibilityObserver

    @Before
    fun setUp() {
        every { observeTimerState() } returns timerStates
        observer = TimerVisibilityObserver(VibratingContext(app, vibrator), observeTimerState, clock)
        activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
    }

    @Test
    fun `when stopped while running then starts the service with the end and the time it was watched since`() {
        val now = clock.millis()
        timerStates.value = running(endTimeMillis = now + LONG_COUNTDOWN_MILLIS)
        observer.onStart(activity)
        idle()

        val beforeStop = clock.millis()
        observer.onStop(activity)

        val started = shadowOf(app).nextStartedService
        started.component?.className shouldBe TimerForegroundService::class.java.name
        started.getLongExtra(TimerForegroundService.EXTRA_END_TIME_MILLIS, -1L) shouldBe now + LONG_COUNTDOWN_MILLIS
        started.getLongExtra(TimerForegroundService.EXTRA_WATCHED_SINCE_MILLIS, -1L) shouldBeGreaterThanOrEqualTo beforeStop
    }

    @Test
    fun `when stopped while paused then does not start the service`() {
        timerStates.value = DFResult.Success(PersistedTimerState(totalMillis = TOTAL_MILLIS, elapsedMillis = 1_000L, cardId = CARD_ID))
        observer.onStart(activity)
        idle()

        observer.onStop(activity)

        shadowOf(app).nextStartedService shouldBe null
    }

    @Test
    fun `when stopped while changing configurations then does not start the service`() {
        timerStates.value = running(endTimeMillis = clock.millis() + LONG_COUNTDOWN_MILLIS)
        observer.onStart(activity)
        idle()
        val rotating = mockk<ComponentActivity>(relaxed = true) { every { isChangingConfigurations } returns true }

        observer.onStop(rotating)

        shadowOf(app).nextStartedService shouldBe null
    }

    @Test
    fun `when started then stops the service`() {
        observer.onStart(activity)

        shadowOf(app).nextStoppedService.component?.className shouldBe TimerForegroundService::class.java.name
    }

    @Test
    fun `when started then cancels an alert that is already posted`() {
        val notifications = app.getSystemService(NotificationManager::class.java)
        notifications.notify(
            TimerForegroundService.ALERT_NOTIFICATION_ID,
            NotificationCompat.Builder(app, TimerForegroundService.ALERT_CHANNEL_ID).setSmallIcon(R.drawable.ic_timer_notification).build(),
        )
        shadowOf(notifications).getNotification(TimerForegroundService.ALERT_NOTIFICATION_ID) shouldNotBe null

        observer.onStart(activity)

        shadowOf(notifications).getNotification(TimerForegroundService.ALERT_NOTIFICATION_ID) shouldBe null
    }

    @Test
    fun `when the countdown ends while visible then vibrates exactly once`() {
        val end = clock.millis() + COUNTDOWN_MILLIS
        timerStates.value = running(endTimeMillis = end)
        observer.onStart(activity)

        advanceTo(end - MARGIN_MILLIS)
        verifyNotificationVibrations(0)

        advanceTo(end + AFTER_END_MILLIS)
        verifyNotificationVibrations(1)
    }

    @Test
    fun `when started already in overtime then does not vibrate`() {
        val now = clock.millis()
        timerStates.value = running(endTimeMillis = now - 1_000L, elapsedMillis = TOTAL_MILLIS + 1_000L)
        observer.onStart(activity)

        advanceTo(now + AFTER_END_MILLIS)

        verifyNotificationVibrations(0)
    }

    @Test
    fun `when the countdown ended in the background then does not vibrate`() {
        val now = clock.millis()
        timerStates.value = running(endTimeMillis = now - 500L)
        observer.onStart(activity)

        advanceTo(now + AFTER_END_MILLIS)

        verifyNotificationVibrations(0)
    }

    private fun running(
        endTimeMillis: Long,
        elapsedMillis: Long = 0L,
    ) = DFResult.Success(
        PersistedTimerState(
            totalMillis = TOTAL_MILLIS,
            remainingMillis = TOTAL_MILLIS - elapsedMillis,
            isRunning = true,
            endTimeMillis = endTimeMillis,
            elapsedMillis = elapsedMillis,
            cardId = CARD_ID,
        ),
    )

    /** Counts the vibrations and checks each one was declared with notification usage, so touch feedback does not pass. */
    private fun verifyNotificationVibrations(count: Int) {
        val attributes = mutableListOf<VibrationAttributes>()
        verify(exactly = count) { vibrator.vibrate(any<VibrationEffect>(), capture(attributes)) }
        attributes.forEach { it.usage shouldBe VibrationAttributes.USAGE_NOTIFICATION }
    }

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun advanceTo(millis: Long) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(millis - clock.millis()))
    }
}
