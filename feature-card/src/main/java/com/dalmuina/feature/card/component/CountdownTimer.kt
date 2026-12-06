package com.dalmuina.feature.card.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dalmuina.core.design_system.preview.DFPreview
import com.dalmuina.core.design_system.theme.DeckFlowTheme
import com.dalmuina.core.design_system.tokens.IconSize
import com.dalmuina.feature.card.R
import com.dalmuina.feature.card.presentation.timer.TimerState
import com.dalmuina.feature.card.presentation.timer.toTimerText
import com.dalmuina.core.design_system.tokens.Stroke as StrokeWidth

private val RingMaxSize = 208.dp
private val RingStroke = 8.dp
private val PlayButtonSize = 60.dp
private val ResetButtonSize = 46.dp
private val ControlsSpacing = 16.dp
private val RingToControls = 14.dp
private const val MILLIS_PER_MINUTE = 60_000L

/**
 * Time ring with the remaining time and the play/pause and reset controls.
 * Must be placed inside a [ColumnScope]: the ring shrinks to fit the space left by its siblings.
 */
@Composable
fun ColumnScope.CountdownTimer(
    state: TimerState,
    onPlay: (Boolean) -> Unit,
    onReset: () -> Unit,
) {
    val displayMillis =
        when {
            state.isOvertime -> state.elapsedMillis - state.totalMillis
            state.isRunning || state.remainingMillis < state.totalMillis -> state.remainingMillis
            else -> state.totalMillis
        }
    val fraction = state.ringFraction()
    val isPlaying = state.isRunning
    val colors = DeckFlowTheme.colors
    val surface = MaterialTheme.colorScheme.surface

    BoxWithConstraints(
        modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val side = minOf(maxWidth, maxHeight, RingMaxSize)
        Box(modifier = Modifier.size(side), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (fraction > 0f) {
                    val strokePx = RingStroke.toPx()
                    val inset = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    drawArc(
                        color = surface,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx),
                    )
                    drawArc(
                        color = colors.vivid,
                        startAngle = -90f,
                        sweepAngle = 360f * fraction,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = displayMillis.toTimerText(),
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (state.isOvertime) {
                    Text(
                        text = stringResource(R.string.timer_overtime),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
    Spacer(modifier = Modifier.height(RingToControls))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ControlsSpacing),
    ) {
        Surface(
            onClick = { onPlay(isPlaying) },
            modifier = Modifier.size(PlayButtonSize),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription =
                        stringResource(
                            if (isPlaying) R.string.timer_pause_cd else R.string.timer_play_cd,
                        ),
                    modifier = Modifier.size(IconSize.m),
                )
            }
        }
        Surface(
            onClick = {
                onPlay(false)
                onReset()
            },
            modifier = Modifier.size(ResetButtonSize),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(StrokeWidth.s, colors.cardBorder),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = Icons.Default.Replay,
                    contentDescription = stringResource(R.string.timer_reset_cd),
                    modifier = Modifier.size(IconSize.m),
                )
            }
        }
    }
}

@DFPreview
@Composable
fun CountdownTimerPreview() {
    DeckFlowTheme {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CountdownTimer(
                state =
                    TimerState(
                        totalMillis = 15 * MILLIS_PER_MINUTE,
                        remainingMillis = 10 * MILLIS_PER_MINUTE,
                        isRunning = false,
                    ),
                onPlay = {},
                onReset = {},
            )
        }
    }
}
