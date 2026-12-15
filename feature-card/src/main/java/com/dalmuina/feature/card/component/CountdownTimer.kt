package com.dalmuina.feature.card.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
private val CompactControlSize = 48.dp
private val CompactControlsSpacing = 8.dp
private val CompactRingToControls = 14.dp
private val MinTimeFontSize = 8.sp
private val TimeFontStep = 0.5.sp

/** Share of the ring's inner diameter that the time text may use. */
private const val TIME_WIDTH_FRACTION = 0.78f
private const val MILLIS_PER_MINUTE = 60_000L

/** Test tag of the time ring, used by the Compose layout tests. */
internal const val COUNTDOWN_RING_TEST_TAG = "countdown_ring"

/**
 * Time ring with the remaining time and the play/pause and reset controls.
 *
 * Regular: the ring above a row of controls, the ring taking the height left by the controls.
 * Compact: the ring beside a column of controls, for short screens. Both fill the space given by [modifier].
 */
@Composable
fun CountdownTimer(
    modifier: Modifier = Modifier,
    state: TimerState,
    onPlay: (Boolean) -> Unit,
    onReset: () -> Unit,
    compact: Boolean = false,
) {
    val isPlaying = state.isRunning
    val onPlayClick = { onPlay(isPlaying) }
    if (compact) {
        BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
            val side = minOf(maxHeight, maxWidth - CompactControlSize - CompactRingToControls, RingMaxSize)
            Row(verticalAlignment = Alignment.CenterVertically) {
                TimerRing(state = state, side = side)
                Spacer(modifier = Modifier.width(CompactRingToControls))
                Column(verticalArrangement = Arrangement.spacedBy(CompactControlsSpacing)) {
                    PlayButton(size = CompactControlSize, isPlaying = isPlaying, onClick = onPlayClick)
                    ResetButton(size = CompactControlSize, onClick = onReset)
                }
            }
        }
    } else {
        Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            BoxWithConstraints(
                modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                TimerRing(state = state, side = minOf(maxWidth, maxHeight, RingMaxSize))
            }
            Spacer(modifier = Modifier.height(RingToControls))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ControlsSpacing),
            ) {
                PlayButton(size = PlayButtonSize, isPlaying = isPlaying, onClick = onPlayClick)
                ResetButton(size = ResetButtonSize, onClick = onReset)
            }
        }
    }
}

@Composable
private fun TimerRing(
    state: TimerState,
    side: Dp,
) {
    val colors = DeckFlowTheme.colors
    val surface = MaterialTheme.colorScheme.surface
    val fraction = state.ringFraction()
    val timeStyle = MaterialTheme.typography.displayMedium

    Box(modifier = Modifier.size(side).testTag(COUNTDOWN_RING_TEST_TAG), contentAlignment = Alignment.Center) {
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
            // Auto-sized to the widest step that fits the ring, so the text never touches the stroke. The
            // lineHeight is reset so the line box follows the size the text gets, not the 52sp design size.
            BasicText(
                text = state.displayMillis().toTimerText(),
                modifier = Modifier.width((side - RingStroke * 2) * TIME_WIDTH_FRACTION),
                style =
                    timeStyle.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = TextUnit.Unspecified,
                        textAlign = TextAlign.Center,
                    ),
                maxLines = 1,
                autoSize =
                    TextAutoSize.StepBased(
                        minFontSize = MinTimeFontSize,
                        maxFontSize = timeStyle.fontSize,
                        stepSize = TimeFontStep,
                    ),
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

@Composable
private fun PlayButton(
    size: Dp,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(size),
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
}

@Composable
private fun ResetButton(
    size: Dp,
    onClick: () -> Unit,
) {
    val colors = DeckFlowTheme.colors
    Surface(
        onClick = onClick,
        modifier = Modifier.size(size),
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

@DFPreview
@Composable
fun CountdownTimerPreview() {
    DeckFlowTheme {
        CountdownTimer(
            modifier = Modifier.fillMaxSize(),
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
