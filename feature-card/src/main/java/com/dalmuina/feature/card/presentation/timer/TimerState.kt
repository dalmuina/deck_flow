package com.dalmuina.feature.card.presentation.timer

data class TimerState(
    val totalMillis: Long = 0,
    val remainingMillis: Long = 0,
    val isRunning: Boolean = false,
    val elapsedMillis: Long = 0L,
    val isOvertime: Boolean = false,
    val cardId: Int? = null,
) {
    /**
     * Share of the time ring that is still filled: 1 at full time, 0 when there is no duration,
     * no time left, or the timer is in overtime.
     */
    fun ringFraction(): Float {
        if (totalMillis <= 0L || isOvertime || remainingMillis <= 0L) return 0f
        return (remainingMillis.toFloat() / totalMillis).coerceIn(0f, 1f)
    }

    /** Millis shown on the timer: the remaining time rounded up to the second, or the overtime counting up. */
    fun displayMillis(): Long =
        when {
            isOvertime -> elapsedMillis - totalMillis
            isRunning || remainingMillis < totalMillis -> remainingMillis.roundUpToSecond()
            else -> totalMillis
        }
}
