package com.dalmuina.feature.card.presentation.timer

import android.os.SystemClock
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

private const val START_MILLIS = 1_000_000_000_000L

/**
 * Clock that moves with Robolectric's main looper, so the time the code reads and its delays always agree.
 * System.currentTimeMillis() does not follow the looper.
 */
class LooperClock : Clock() {
    override fun instant(): Instant = Instant.ofEpochMilli(START_MILLIS + SystemClock.uptimeMillis())

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this
}
