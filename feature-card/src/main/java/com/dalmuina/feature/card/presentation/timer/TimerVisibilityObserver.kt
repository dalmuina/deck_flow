package com.dalmuina.feature.card.presentation.timer

import android.app.Activity
import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.dalmuina.domain.model.DFResult
import com.dalmuina.domain.model.PersistedTimerState
import com.dalmuina.domain.model.pendingCountdownEnd
import com.dalmuina.domain.usecase.ObserveTimerStateUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import java.time.Clock

private const val VIBRATION_MILLIS = 300L

/**
 * While the app is visible it stops the timer service and vibrates when a countdown ends.
 * When the app stops it starts the service, so the countdown can still end in the background.
 */
class TimerVisibilityObserver(
    private val context: Context,
    private val observeTimerState: ObserveTimerStateUseCase,
    private val clock: Clock,
) : DefaultLifecycleObserver {
    private var visibleSince = 0L
    private var watchJob: Job? = null
    private var latestState: PersistedTimerState? = null

    override fun onStart(owner: LifecycleOwner) {
        context.stopService(TimerForegroundService.stopIntent(context))
        NotificationManagerCompat.from(context).cancel(TimerForegroundService.ALERT_NOTIFICATION_ID)
        visibleSince = clock.millis()

        watchJob?.cancel()
        watchJob =
            owner.lifecycleScope.launch {
                observeTimerState()
                    .catch { }
                    .mapNotNull { result -> if (result is DFResult.Success) result.data else null }
                    .distinctUntilChanged()
                    .collectLatest { state ->
                        latestState = state
                        val end = state.pendingCountdownEnd(visibleSince) ?: return@collectLatest
                        delay(end - clock.millis())
                        vibrate()
                    }
            }
    }

    override fun onStop(owner: LifecycleOwner) {
        watchJob?.cancel()
        watchJob = null
        if ((owner as? Activity)?.isChangingConfigurations == true) return

        val state = latestState ?: return
        val endTimeMillis = state.endTimeMillis
        if (!state.isRunning || endTimeMillis == null) return

        ContextCompat.startForegroundService(
            context,
            TimerForegroundService.startIntent(
                context,
                endTimeMillis = endTimeMillis,
                watchedSinceMillis = clock.millis(),
            ),
        )
    }

    private fun vibrate() {
        val vibrator = context.getSystemService(Vibrator::class.java) ?: return
        val effect = VibrationEffect.createOneShot(VIBRATION_MILLIS, VibrationEffect.DEFAULT_AMPLITUDE)
        // Without attributes Android records the vibration as touch feedback, which users can turn off.
        // Declaring notification usage makes it follow the notification settings instead.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_NOTIFICATION))
        } else {
            @Suppress("DEPRECATION") // The AudioAttributes overload is deprecated from API 33 in favour of VibrationAttributes.
            vibrator.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build())
        }
    }
}
