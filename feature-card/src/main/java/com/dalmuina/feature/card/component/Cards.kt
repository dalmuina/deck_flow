package com.dalmuina.feature.card.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dalmuina.core.design_system.component.tooltip.DFHintTooltip
import com.dalmuina.core.design_system.preview.DFPreview
import com.dalmuina.core.design_system.theme.DeckFlowTheme
import com.dalmuina.core.design_system.tokens.Corner
import com.dalmuina.core.design_system.tokens.Elevation
import com.dalmuina.core.design_system.tokens.IconSize
import com.dalmuina.core.design_system.tokens.Spacing
import com.dalmuina.feature.card.R
import com.dalmuina.feature.card.model.CardUi
import com.dalmuina.feature.card.presentation.timer.TimerState
import kotlin.math.abs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import com.dalmuina.core.design_system.tokens.Stroke as StrokeWidth

private val CardPadding = 22.dp
private val CompactCardPadding = 14.dp
private val CardInfoSpacing = 14.dp
private val CompactInfoSpacing = 8.dp
private val TimerToPillsSpacing = 12.dp
private val PillHeight = 52.dp
private val CompactPillHeight = 48.dp
private val PillHorizontalPadding = 22.dp
private val SwipeBorderWidth = 3.dp
private val SwipeStripeWidth = 6.dp
private val UpcomingLabelBottom = 18.dp
private val UpcomingOffset = 14.dp
private const val UPCOMING_SCALE = 0.94f

/** Static card peeking out behind the top one. */
@Composable
fun UpcomingCard(
    modifier: Modifier = Modifier,
    name: String,
) {
    val shape = MaterialTheme.shapes.extraLarge
    Box(
        modifier =
            modifier
                .graphicsLayer {
                    scaleX = UPCOMING_SCALE
                    scaleY = UPCOMING_SCALE
                    translationY = UpcomingOffset.toPx()
                }.background(MaterialTheme.colorScheme.surfaceVariant, shape)
                .border(StrokeWidth.s, MaterialTheme.colorScheme.outline, shape),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Text(
            text = stringResource(R.string.card_next_label, name).uppercase(),
            modifier = Modifier.padding(start = Spacing.l, end = Spacing.l, bottom = UpcomingLabelBottom),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Top card of the session. [dragOffset] is the horizontal drag in px, read in the draw phase so the
 * swipe feedback overlay does not recompose while dragging.
 */
@Composable
fun ActivityCard(
    modifier: Modifier = Modifier,
    card: CardUi,
    timerState: TimerState,
    streakDays: Int = 0,
    compact: Boolean = false,
    showSwipeHint: Boolean = false,
    onDismissSwipeHint: () -> Unit = {},
    onSkipOnboarding: () -> Unit = {},
    dragOffset: () -> Float,
    onPlay: (Boolean) -> Unit,
    onReset: () -> Unit,
    onLater: () -> Unit,
    onDone: () -> Unit,
) {
    var showDescription by rememberSaveable { mutableStateOf(false) }
    val colors = DeckFlowTheme.colors
    val shape = MaterialTheme.shapes.extraLarge
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier =
            modifier
                .shadow(elevation = Elevation.m, shape = shape)
                .background(colors.card, shape)
                .border(StrokeWidth.s, colors.cardBorder, shape)
                .clip(shape)
                .drawWithContent {
                    drawContent()
                    drawSwipeFeedback(
                        offset = dragOffset(),
                        vivid = colors.vivid,
                        warmVivid = colors.warmVivid,
                    )
                }.padding(if (compact) CompactCardPadding else CardPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DFStreakBadge(streakDays = streakDays)
            if (!card.description.isNullOrBlank()) {
                IconButton(
                    modifier = Modifier.size(HelpButtonSize),
                    onClick = { showDescription = true },
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                        contentDescription = stringResource(R.string.card_description_show),
                        tint = muted,
                    )
                }
            }
        }
        if (showDescription) {
            CardDescriptionDialog(
                title = card.name,
                description = card.description.orEmpty(),
                onDismiss = { showDescription = false },
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!compact) {
                Text(
                    text = stringResource(R.string.card_activity_label).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = muted,
                )
                Spacer(modifier = Modifier.height(Spacing.s))
            }
            Text(
                text = card.name,
                maxLines = if (compact) 2 else 3,
                overflow = TextOverflow.Ellipsis,
                style =
                    if (compact) {
                        MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp, lineHeight = 34.sp)
                    } else {
                        MaterialTheme.typography.headlineMedium.copy(fontSize = 36.sp)
                    },
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(if (compact) CompactInfoSpacing else CardInfoSpacing))
            // Takes the height left under the name. The swipe hint anchors to this block (ring and controls).
            val timerModifier = Modifier.weight(1f, fill = false).fillMaxWidth()
            if (showSwipeHint) {
                DFHintTooltip(
                    modifier = timerModifier,
                    title = stringResource(R.string.hint_swipe_title),
                    body = stringResource(R.string.hint_swipe_body),
                    onGotIt = onDismissSwipeHint,
                    onSkip = onSkipOnboarding,
                ) {
                    CountdownTimer(
                        modifier = Modifier.fillMaxWidth(),
                        state = timerState,
                        onPlay = onPlay,
                        onReset = onReset,
                        compact = compact,
                    )
                }
            } else {
                CountdownTimer(
                    modifier = timerModifier,
                    state = timerState,
                    onPlay = onPlay,
                    onReset = onReset,
                    compact = compact,
                )
            }
        }
        Spacer(modifier = Modifier.height(TimerToPillsSpacing))
        val pillHeight = if (compact) CompactPillHeight else PillHeight
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LaterPill(height = pillHeight, onClick = onLater)
            DonePill(height = pillHeight, onClick = onDone)
        }
    }
}

@Composable
private fun LaterPill(
    height: Dp,
    onClick: () -> Unit,
) {
    val warm = DeckFlowTheme.colors.warm
    Surface(
        onClick = onClick,
        modifier = Modifier.height(height),
        shape = RoundedCornerShape(percent = 50),
        color = MaterialTheme.colorScheme.surface,
        contentColor = warm,
        border = BorderStroke(StrokeWidth.s, DeckFlowTheme.colors.cardBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = PillHorizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = null,
                tint = warm,
                modifier = Modifier.size(IconSize.m),
            )
            Spacer(modifier = Modifier.width(Spacing.s))
            Text(
                text = stringResource(R.string.later_label),
                style = MaterialTheme.typography.labelLarge,
                color = warm,
            )
        }
    }
}

@Composable
private fun DonePill(
    height: Dp,
    onClick: () -> Unit,
) {
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    Surface(
        onClick = onClick,
        modifier = Modifier.height(height),
        shape = RoundedCornerShape(percent = 50),
        color = MaterialTheme.colorScheme.primary,
        contentColor = onPrimary,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = PillHorizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.done_label),
                style = MaterialTheme.typography.labelLarge,
                color = onPrimary,
            )
            Spacer(modifier = Modifier.width(Spacing.s))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = onPrimary,
                modifier = Modifier.size(IconSize.m),
            )
        }
    }
}

private val HelpButtonSize = 44.dp

private fun DrawScope.drawSwipeFeedback(
    offset: Float,
    vivid: Color,
    warmVivid: Color,
) {
    val progress = (abs(offset) / SWIPE_THRESHOLD_PX).coerceIn(0f, 1f)
    if (progress == 0f) return
    val color = (if (offset > 0f) vivid else warmVivid).copy(alpha = progress)
    val borderWidth = SwipeBorderWidth.toPx()
    val inset = borderWidth / 2f
    drawRoundRect(
        color = color,
        topLeft = Offset(inset, inset),
        size = Size(size.width - borderWidth, size.height - borderWidth),
        cornerRadius = CornerRadius(Corner.m.toPx() - inset),
        style = Stroke(width = borderWidth),
    )
    val stripeWidth = SwipeStripeWidth.toPx()
    val stripeX = if (offset > 0f) 0f else size.width - stripeWidth
    drawRect(
        color = color,
        topLeft = Offset(stripeX, 0f),
        size = Size(stripeWidth, size.height),
    )
}

@DFPreview
@Composable
fun UpcomingCardPreview() {
    DeckFlowTheme {
        UpcomingCard(
            modifier = Modifier.fillMaxSize().padding(horizontal = Spacing.l),
            name = "Reading",
        )
    }
}

@DFPreview
@Composable
fun ActivityCardPreview() {
    DeckFlowTheme {
        ActivityCard(
            modifier = Modifier.fillMaxSize().padding(horizontal = Spacing.l),
            card =
                CardUi(
                    id = 0,
                    name = "Read",
                    duration = 45.minutes,
                    isCompleted = false,
                    isPostponed = false,
                    description = "Read chapter 3 and take notes.",
                ),
            timerState =
                TimerState(
                    totalMillis = 45 * 60 * 1000L,
                    remainingMillis = 30 * 60 * 1000L,
                    isRunning = false,
                ),
            dragOffset = { 0f },
            onPlay = {},
            onReset = {},
            onLater = {},
            onDone = {},
        )
    }
}

@DFPreview
@Composable
fun ActivityCardWithoutDescriptionPreview() {
    DeckFlowTheme {
        ActivityCard(
            modifier = Modifier.fillMaxSize().padding(horizontal = Spacing.l),
            card =
                CardUi(
                    id = 1,
                    name = "Writing",
                    duration = Duration.ZERO,
                    isCompleted = false,
                    isPostponed = false,
                ),
            timerState = TimerState(),
            dragOffset = { 0f },
            onPlay = {},
            onReset = {},
            onLater = {},
            onDone = {},
        )
    }
}

@DFPreview
@Composable
fun ActivityCardCompactPreview() {
    DeckFlowTheme {
        ActivityCard(
            modifier = Modifier.fillMaxSize().padding(horizontal = Spacing.l),
            card =
                CardUi(
                    id = 0,
                    name = "Reading a long activity name that wraps",
                    duration = 15.minutes,
                    isCompleted = false,
                    isPostponed = false,
                    description = "Read chapter 3 and take notes.",
                ),
            timerState =
                TimerState(
                    totalMillis = 15 * 60 * 1000L,
                    remainingMillis = 10 * 60 * 1000L,
                    isRunning = false,
                ),
            compact = true,
            dragOffset = { 0f },
            onPlay = {},
            onReset = {},
            onLater = {},
            onDone = {},
        )
    }
}
