package com.dalmuina.feature.card.presentation.session

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dalmuina.core.design_system.component.dialog.DFDialogConfirm
import com.dalmuina.core.design_system.component.infoState.DFLoadingCircular
import com.dalmuina.core.design_system.component.infoState.EmptyState
import com.dalmuina.core.design_system.preview.DFPreview
import com.dalmuina.core.design_system.theme.DeckFlowTheme
import com.dalmuina.core.design_system.tokens.Spacing
import com.dalmuina.feature.card.R
import com.dalmuina.feature.card.component.ActivityCard
import com.dalmuina.feature.card.component.AllDoneContent
import com.dalmuina.feature.card.component.SWIPE_THRESHOLD_PX
import com.dalmuina.feature.card.component.SwipeCard
import com.dalmuina.feature.card.component.SwipeHalfCircle
import com.dalmuina.feature.card.component.UpcomingCard
import com.dalmuina.feature.card.model.CardUi
import com.dalmuina.feature.card.model.SwipeDirection
import com.dalmuina.feature.card.presentation.timer.TimerIntent
import com.dalmuina.feature.card.presentation.timer.TimerState
import com.dalmuina.feature.card.presentation.timer.TimerViewModel
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

private val HeaderHorizontalPadding = 24.dp
private val HeaderTopPadding = 16.dp
private val HeaderToCardSpacing = 20.dp
private val ProgressHeight = 4.dp
private val ProgressCorner = 2.dp
private val ProgressSpacing = 10.dp
private val CardAreaHorizontalPadding = 24.dp
private val StackedCardInset = 44.dp
private val HalfCircleRadius = 100.dp
private val FooterSpacing = 12.dp
private val MinSessionHeight = 640.dp
private val MinAllDoneHeight = 480.dp
private val CompactMinHeight = 440.dp

// Extra height per unit of font scale above 1: only the text grows with the font, not the rest of the layout.
private val CompactTextAllowance = 150.dp
private val CompactHeaderTopPadding = 8.dp
private val CompactHeaderToCardSpacing = 12.dp
private val CompactStackedCardInset = 36.dp
private val CompactBottomSpacing = 8.dp

@Composable
fun CardRoute(
    cardViewModel: CardViewModel = koinViewModel(),
    timerViewModel: TimerViewModel = koinViewModel(),
    onSeeStats: () -> Unit = {},
) {
    val state by cardViewModel.uiState.collectAsStateWithLifecycle()
    val timerState by timerViewModel.timerState.collectAsStateWithLifecycle()
    val isTimerLoaded by timerViewModel.isLoaded.collectAsStateWithLifecycle()
    val currentCardId = state.cards.firstOrNull()?.id
    val duration =
        state.cards
            .firstOrNull()
            ?.duration
            ?.inWholeMilliseconds ?: 0L

    val context = LocalContext.current
    val activity = context as ComponentActivity

    val promptSeen by cardViewModel.notificationPromptSeen.collectAsStateWithLifecycle()
    var showNotificationPrompt by rememberSaveable { mutableStateOf(false) }
    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            // Android stops showing its own prompt after repeated denials: send the user to the settings instead.
            if (!granted && !activity.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                )
            }
        }

    DisposableEffect(Unit) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_START) timerViewModel.process(TimerIntent.Sync)
            }
        activity.lifecycle.addObserver(observer)
        onDispose { activity.lifecycle.removeObserver(observer) }
    }

    // Taken from the deck, not from `cards`: the session list can be briefly empty while it is being filled.
    val noCardLeft = !state.isDeckSelected || state.doneCount == state.totalCount
    val timerCardId = timerState.cardId

    // The timer belongs to one card: reset it when the top card changes, clear it when none is left.
    LaunchedEffect(currentCardId, isTimerLoaded, state.loading, noCardLeft, timerCardId) {
        if (!isTimerLoaded || state.loading) return@LaunchedEffect
        if (currentCardId == null) {
            if (noCardLeft && (timerCardId != null || timerState.isRunning)) {
                timerViewModel.process(TimerIntent.Clear)
            }
            return@LaunchedEffect
        }
        if (duration > 0L && timerCardId != currentCardId) {
            timerViewModel.process(TimerIntent.Reset(duration, currentCardId))
        }
    }

    when {
        state.loading -> {
            DFLoadingCircular()
        }

        !state.isDeckSelected -> {
            EmptyState(text = stringResource(R.string.no_deck_created))
        }

        state.cards.isEmpty() && state.totalCount == 0 -> {
            EmptyState(text = stringResource(R.string.no_pending_tasks))
        }

        else -> {
            CardScreen(
                deckName = state.name,
                cards = state.cards,
                timerState = timerState,
                doneCount = state.doneCount,
                totalCount = state.totalCount,
                today = state.today,
                todayMinutes = state.todayMinutes,
                streakDays = state.streakDays,
                onSwiped = { direction ->
                    when (direction) {
                        SwipeDirection.RIGHT -> {
                            val elapsed = if (timerState.elapsedMillis > 0L) timerState.elapsedMillis else duration
                            cardViewModel.process(CardIntent.RequestCompleteCard(elapsed))
                        }
                        SwipeDirection.LEFT -> {
                            // Postponing the last card leaves none to time; the deck still counts it as pending.
                            if (state.cards.size == 1) timerViewModel.process(TimerIntent.Clear)
                            cardViewModel.process(CardIntent.SwipeTopCard(direction))
                        }
                    }
                },
                onPlay = { isPLaying ->
                    if (isPLaying) {
                        timerViewModel.process(TimerIntent.Pause)
                    } else {
                        timerViewModel.process(TimerIntent.Resume)
                        // The timer starts either way; the dialog only explains the alert, once.
                        if (!promptSeen && !hasNotificationPermission(context)) {
                            showNotificationPrompt = true
                            cardViewModel.process(CardIntent.NotificationPromptShown)
                        }
                    }
                },
                onReset = {
                    currentCardId?.let { timerViewModel.process(TimerIntent.Reset(duration, it)) }
                },
                showSwipeHint = state.showSwipeHint,
                onDismissSwipeHint = { cardViewModel.process(CardIntent.DismissSwipeHint) },
                onSkipOnboarding = { cardViewModel.process(CardIntent.SkipOnboarding) },
                onSeeStats = onSeeStats,
            )
        }
    }

    if (showNotificationPrompt) {
        DFDialogConfirm(
            title = stringResource(R.string.notification_prompt_title),
            message = stringResource(R.string.notification_prompt_message),
            dismissLabel = stringResource(R.string.notification_prompt_not_now),
            confirmLabel = stringResource(R.string.notification_prompt_allow),
            onConfirm = {
                showNotificationPrompt = false
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            },
            onDismiss = { showNotificationPrompt = false },
        )
    }

    state.completionPending?.let { pending ->
        CardCompletionDialog(
            pending = pending,
            onTimeChanged = { cardViewModel.process(CardIntent.ChangeCompletionTime(it)) },
            onMoreTime = { cardViewModel.process(CardIntent.MoreCompletionTime) },
            onLessTime = { cardViewModel.process(CardIntent.LessCompletionTime) },
            onDismiss = { cardViewModel.process(CardIntent.DismissCompletion) },
            onConfirm = { cardViewModel.process(CardIntent.ConfirmCompletion) },
        )
    }
}

private fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

@Composable
fun CardScreen(
    deckName: String,
    cards: List<CardUi>,
    timerState: TimerState,
    doneCount: Int,
    totalCount: Int,
    today: LocalDate,
    todayMinutes: Int,
    streakDays: Int,
    onSwiped: (SwipeDirection) -> Unit,
    onPlay: (Boolean) -> Unit,
    onReset: () -> Unit,
    showSwipeHint: Boolean = false,
    onDismissSwipeHint: () -> Unit = {},
    onSkipOnboarding: () -> Unit = {},
    onSeeStats: () -> Unit = {},
) {
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    val dragProgress: () -> Float = { (abs(dragOffsetX) / SWIPE_THRESHOLD_PX).coerceIn(0f, 1f) }

    val resolveTopCard: (SwipeDirection) -> Unit = { direction ->
        dragOffsetX = 0f
        onSwiped(direction)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // Short screens use a compact layout. With large font scales the column grows and scrolls instead.
        val compact = cards.isNotEmpty() && maxHeight < MinSessionHeight
        val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
        val columnMinHeight =
            when {
                cards.isEmpty() -> MinAllDoneHeight
                compact -> CompactMinHeight + CompactTextAllowance * (fontScale - 1f)
                else -> MinSessionHeight
            }
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .height(maxOf(maxHeight, columnMinHeight)),
        ) {
            SessionHeader(
                today = today,
                deckName = deckName,
                doneCount = doneCount,
                totalCount = totalCount,
                compact = compact,
            )
            Spacer(modifier = Modifier.height(if (compact) CompactHeaderToCardSpacing else HeaderToCardSpacing))
            if (cards.isEmpty()) {
                AllDoneContent(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    doneCount = doneCount,
                    todayMinutes = todayMinutes,
                    onSeeStats = onSeeStats,
                )
            } else {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    // Z-order: back card, then the swipe feedback circles, then the top card.
                    val hasStack = cards.size > 1
                    if (hasStack) {
                        UpcomingCard(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = CardAreaHorizontalPadding),
                            name = cards[1].name,
                        )
                    }

                    // The circles reach the screen edges because the card area has no horizontal padding.
                    val showDone by remember { derivedStateOf { dragOffsetX > 0f } }
                    val showLater by remember { derivedStateOf { dragOffsetX < 0f } }
                    if (showDone) {
                        SwipeHalfCircle(
                            modifier = Modifier.align(Alignment.CenterStart).offset(x = -HalfCircleRadius),
                            isDone = true,
                            progress = dragProgress,
                        )
                    }
                    if (showLater) {
                        SwipeHalfCircle(
                            modifier = Modifier.align(Alignment.CenterEnd).offset(x = HalfCircleRadius),
                            isDone = false,
                            progress = dragProgress,
                        )
                    }

                    SwipeCard(
                        modifier =
                            Modifier.padding(
                                start = CardAreaHorizontalPadding,
                                end = CardAreaHorizontalPadding,
                                bottom =
                                    when {
                                        !hasStack -> 0.dp
                                        compact -> CompactStackedCardInset
                                        else -> StackedCardInset
                                    },
                            ),
                        onSwiped = resolveTopCard,
                        onDragProgress = { dragOffsetX = it },
                    ) {
                        ActivityCard(
                            modifier = Modifier.fillMaxSize(),
                            card = cards.first(),
                            timerState = timerState,
                            streakDays = streakDays,
                            compact = compact,
                            showSwipeHint = showSwipeHint,
                            onDismissSwipeHint = onDismissSwipeHint,
                            onSkipOnboarding = onSkipOnboarding,
                            dragOffset = { dragOffsetX },
                            onPlay = onPlay,
                            onReset = onReset,
                            onLater = { resolveTopCard(SwipeDirection.LEFT) },
                            onDone = { resolveTopCard(SwipeDirection.RIGHT) },
                        )
                    }
                }
                if (compact) {
                    Spacer(modifier = Modifier.height(CompactBottomSpacing))
                } else {
                    Spacer(modifier = Modifier.height(FooterSpacing))
                    Text(
                        text = stringResource(R.string.swipe_footer_hint),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.l),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(Spacing.l))
                }
            }
        }
    }
}

@Composable
private fun SessionHeader(
    today: LocalDate,
    deckName: String,
    doneCount: Int,
    totalCount: Int,
    compact: Boolean,
) {
    val locale = LocalConfiguration.current.locales[0]
    val dateText =
        remember(locale, today) {
            val pattern = DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM")
            today.format(DateTimeFormatter.ofPattern(pattern, locale))
        }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val progress by animateFloatAsState(
        targetValue = if (totalCount > 0) (doneCount.toFloat() / totalCount).coerceIn(0f, 1f) else 0f,
        label = "sessionProgress",
    )

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    start = HeaderHorizontalPadding,
                    top = if (compact) CompactHeaderTopPadding else HeaderTopPadding,
                    end = HeaderHorizontalPadding,
                ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = dateText,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                color = muted,
            )
            Spacer(modifier = Modifier.width(Spacing.s))
            Text(
                text = pluralStringResource(R.plurals.session_progress, doneCount, doneCount, totalCount),
                style = MaterialTheme.typography.labelMedium,
                color = muted,
            )
        }
        Text(
            text = deckName,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(ProgressSpacing))
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(ProgressHeight)
                    .clip(RoundedCornerShape(ProgressCorner))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(progress)
                        .height(ProgressHeight)
                        .background(DeckFlowTheme.colors.vivid),
            )
        }
    }
}

@DFPreview
@Composable
fun CardScreenPreview() {
    DeckFlowTheme {
        CardScreen(
            deckName = "Morning routine",
            cards =
                listOf(
                    CardUi(
                        id = 0,
                        name = "Reading",
                        duration = 15L.minutes,
                        isCompleted = false,
                        isPostponed = false,
                        description = "Read chapter 3 and take notes.",
                    ),
                    CardUi(
                        id = 1,
                        name = "Writing",
                        duration = 30L.minutes,
                        isCompleted = false,
                        isPostponed = false,
                    ),
                    CardUi(
                        id = 2,
                        name = "Studying",
                        duration = 1L.hours,
                        isCompleted = false,
                        isPostponed = true,
                    ),
                ),
            timerState =
                TimerState(
                    totalMillis = 15 * 60 * 1000L,
                    remainingMillis = 10 * 60 * 1000L,
                    isRunning = false,
                ),
            doneCount = 1,
            totalCount = 4,
            today = LocalDate.of(2026, 12, 6),
            todayMinutes = 22,
            streakDays = 7,
            onSwiped = {},
            onPlay = {},
            onReset = {},
        )
    }
}

@DFPreview
@Composable
fun CardScreenAllDonePreview() {
    DeckFlowTheme {
        CardScreen(
            deckName = "Morning routine",
            cards = emptyList(),
            timerState = TimerState(),
            doneCount = 4,
            totalCount = 4,
            today = LocalDate.of(2026, 12, 6),
            todayMinutes = 62,
            streakDays = 0,
            onSwiped = {},
            onPlay = {},
            onReset = {},
        )
    }
}
