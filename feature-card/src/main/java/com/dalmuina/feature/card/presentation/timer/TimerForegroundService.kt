package com.dalmuina.feature.card.presentation.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.dalmuina.domain.model.DFResult
import com.dalmuina.domain.model.PersistedTimerState
import com.dalmuina.domain.model.pendingCountdownEnd
import com.dalmuina.domain.usecase.GetCardByIdUseCase
import com.dalmuina.domain.usecase.ObserveTimerStateUseCase
import com.dalmuina.feature.card.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import java.time.Clock

class TimerForegroundService : Service() {
    private val observeTimerState: ObserveTimerStateUseCase by inject()
    private val getCardById: GetCardByIdUseCase by inject()
    private val clock: Clock by inject()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var watchJob: Job? = null
    private var tickJob: Job? = null
    private var watchedSince = 0L
    private var pendingAlertEnd: Long? = null
    private var alertedEnd: Long? = null
    private var wakeLock: PowerManager.WakeLock? = null

    /** Name of the active card, looked up on every timer state; null while unknown or when the lookup failed. */
    private var cardName: String? = null

    companion object {
        const val ACTION_START = "com.dalmuina.ACTION_TIMER_START"
        const val ACTION_STOP = "com.dalmuina.ACTION_TIMER_STOP"
        internal const val EXTRA_END_TIME_MILLIS = "extra_end_time_millis"
        internal const val EXTRA_WATCHED_SINCE_MILLIS = "extra_watched_since_millis"
        const val NOTIFICATION_ID = 1001
        const val CHANNEL_ID = "timer_channel"
        const val ALERT_NOTIFICATION_ID = 1002
        const val ALERT_CHANNEL_ID = "timer_finished_channel"
        private const val WAKE_LOCK_TAG = "DeckFlow:TimerAlert"
        private const val WAKE_LOCK_MARGIN_MILLIS = 10_000L

        /** [watchedSinceMillis] is when the app stopped being visible: a countdown ending after it still alerts. */
        fun startIntent(
            context: Context,
            endTimeMillis: Long,
            watchedSinceMillis: Long,
        ): Intent =
            Intent(context, TimerForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_END_TIME_MILLIS, endTimeMillis)
                putExtra(EXTRA_WATCHED_SINCE_MILLIS, watchedSinceMillis)
            }

        fun stopIntent(context: Context): Intent = Intent(context, TimerForegroundService::class.java).apply { action = ACTION_STOP }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        when (intent?.action) {
            ACTION_START -> startForegroundWithTimer(intent)
            ACTION_STOP -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startForegroundWithTimer(intent: Intent) {
        val initialEndTimeMillis = intent.getLongExtra(EXTRA_END_TIME_MILLIS, -1L)
        watchedSince = intent.getLongExtra(EXTRA_WATCHED_SINCE_MILLIS, 0L)

        if (initialEndTimeMillis == -1L) {
            stopSelf()
            return
        }

        createNotificationChannel()
        // Must run synchronously: the name is not known yet, so the first notification shows the default title.
        val initialText = (initialEndTimeMillis - clock.millis()).coerceAtLeast(0L).roundUpToSecond().toTimerText()
        startForeground(NOTIFICATION_ID, buildNotification(isRunning = true, timeText = initialText, cardName = null))

        watchJob?.cancel()
        watchJob =
            serviceScope.launch {
                observeTimerState()
                    .distinctUntilChanged()
                    .catch { }
                    .mapNotNull { result -> if (result is DFResult.Success) result.data else null }
                    // A newer state cancels the handling of an older one, including a name lookup still in progress.
                    .collectLatest { state -> onTimerStateChanged(state) }
            }
    }

    private suspend fun onTimerStateChanged(state: PersistedTimerState) {
        tickJob?.cancel()
        tickJob = null

        val cardId = state.cardId
        if (cardId == null) {
            // No active card left to time (e.g. completed via the notification) - nothing to show.
            releaseWakeLock()
            stopSelf()
            return
        }

        // The wake lock is taken before the lookup suspends, so the CPU cannot sleep in between.
        pendingAlertEnd = state.pendingCountdownEnd(watchedSince)?.takeIf { it != alertedEnd }
        val alertEnd = pendingAlertEnd
        if (alertEnd != null) {
            holdWakeLock(alertEnd - clock.millis())
        } else {
            releaseWakeLock()
        }

        cardName = lookupCardName(cardId)

        val endTimeMillis = state.endTimeMillis
        tickJob =
            if (state.isRunning && endTimeMillis != null) {
                serviceScope.launch { tickWhileRunning(endTimeMillis) }
            } else {
                notify(buildNotification(isRunning = false, timeText = state.remainingMillis.roundUpToSecond().toTimerText(), cardName))
                null
            }
    }

    private suspend fun lookupCardName(cardId: Int): String? =
        when (val result = getCardById(cardId)) {
            is DFResult.Success -> result.data.name
            is DFResult.Error -> null
        }

    private suspend fun tickWhileRunning(endTimeMillis: Long) {
        while (currentCoroutineContext().isActive) {
            val now = clock.millis()
            val remaining = endTimeMillis - now

            val timeText =
                if (remaining > 0) {
                    remaining.roundUpToSecond().toTimerText()
                } else {
                    "+${(-remaining).toTimerText()}"
                }

            notify(buildNotification(isRunning = true, timeText = timeText, cardName))

            if (remaining <= 0 && pendingAlertEnd == endTimeMillis) {
                alertedEnd = endTimeMillis
                pendingAlertEnd = null
                releaseWakeLock()
                postAlert()
            }

            val nextTick = if (remaining > 0) remaining % 1000 else 1000 - (-remaining % 1000)
            delay(if (nextTick > 0L) nextTick else 1000L)
        }
    }

    private fun notify(notification: Notification) {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification)
    }

    private fun postAlert() {
        createAlertChannel()
        getSystemService(NotificationManager::class.java).notify(ALERT_NOTIFICATION_ID, buildAlertNotification(cardName))
    }

    private fun holdWakeLock(remainingMillis: Long) {
        val lock =
            wakeLock ?: getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
                .apply { setReferenceCounted(false) }
                .also { wakeLock = it }
        lock.acquire(remainingMillis.coerceAtLeast(0L) + WAKE_LOCK_MARGIN_MILLIS)
    }

    private fun releaseWakeLock() {
        wakeLock?.takeIf { it.isHeld }?.release()
    }

    private fun openAppIntent(): PendingIntent =
        PendingIntent.getActivity(
            this,
            0,
            packageManager.getLaunchIntentForPackage(packageName),
            PendingIntent.FLAG_IMMUTABLE,
        )

    private fun buildNotification(
        isRunning: Boolean,
        timeText: String,
        cardName: String?,
    ): Notification {
        val toggleAction =
            if (isRunning) {
                NotificationCompat.Action(
                    R.drawable.ic_notification_pause,
                    getString(R.string.timer_action_pause),
                    TimerNotificationActionReceiver.togglePendingIntent(this),
                )
            } else {
                NotificationCompat.Action(
                    R.drawable.ic_notification_play,
                    getString(R.string.timer_action_play),
                    TimerNotificationActionReceiver.togglePendingIntent(this),
                )
            }

        val completeAction =
            NotificationCompat.Action(
                R.drawable.ic_notification_check,
                getString(R.string.timer_action_complete),
                TimerNotificationActionReceiver.completePendingIntent(this),
            )

        // Without a known name the title is the channel name, never an unfinished "In progress: ".
        val title =
            cardName?.let { getString(R.string.timer_notification_title, it) } ?: getString(R.string.timer_notification_channel_name)

        return NotificationCompat
            .Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle(title)
            .setContentText(getString(R.string.timer_notification_text, timeText))
            .setContentIntent(openAppIntent())
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(toggleAction)
            .addAction(completeAction)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel =
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.timer_notification_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply { setShowBadge(false) }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildAlertNotification(cardName: String?): Notification {
        // Without a known name the title is the channel name, never an unfinished "Time's up: ".
        val title =
            cardName?.let { getString(R.string.timer_finished_notification_title, it) } ?: getString(R.string.timer_finished_channel_name)
        return NotificationCompat
            .Builder(this, ALERT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle(title)
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
    }

    private fun createAlertChannel() {
        // The channel carries the phone's default sound and vibration; no sound is set here.
        val channel =
            NotificationChannel(
                ALERT_CHANNEL_ID,
                getString(R.string.timer_finished_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply { enableVibration(true) }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        tickJob?.cancel()
        watchJob?.cancel()
        serviceScope.cancel()
        releaseWakeLock()
        val notifications = NotificationManagerCompat.from(this)
        notifications.cancel(NOTIFICATION_ID)
        notifications.cancel(ALERT_NOTIFICATION_ID)
        super.onDestroy()
    }
}
