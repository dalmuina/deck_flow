package com.dalmuina.feature.card.presentation.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dalmuina.domain.model.DFResult
import com.dalmuina.domain.model.OnboardingHint
import com.dalmuina.domain.usecase.CompleteCardUseCase
import com.dalmuina.domain.usecase.GetCardStreakUseCase
import com.dalmuina.domain.usecase.GetDeckByIdUseCase
import com.dalmuina.domain.usecase.GetSelectedDeckUseCase
import com.dalmuina.domain.usecase.GetTodayDeckStatsUseCase
import com.dalmuina.domain.usecase.MarkHintSeenUseCase
import com.dalmuina.domain.usecase.ObserveCurrentDayUseCase
import com.dalmuina.domain.usecase.ObserveHintSeenUseCase
import com.dalmuina.domain.usecase.PostponeCardUseCase
import com.dalmuina.domain.usecase.SkipOnboardingUseCase
import com.dalmuina.feature.card.model.CardCompletionPending
import com.dalmuina.feature.card.model.CardUi
import com.dalmuina.feature.card.model.SwipeDirection
import com.dalmuina.feature.card.model.toUi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

class CardViewModel(
    getSelectedDeckUseCase: GetSelectedDeckUseCase,
    private val getDeckByIdUseCase: GetDeckByIdUseCase,
    private val getTodayDeckStatsUseCase: GetTodayDeckStatsUseCase,
    private val getCardStreakUseCase: GetCardStreakUseCase,
    private val completeCardUseCase: CompleteCardUseCase,
    private val postponeCardUseCase: PostponeCardUseCase,
    observeHintSeenUseCase: ObserveHintSeenUseCase,
    private val markHintSeenUseCase: MarkHintSeenUseCase,
    private val skipOnboardingUseCase: SkipOnboardingUseCase,
    private val observeCurrentDayUseCase: ObserveCurrentDayUseCase,
) : ViewModel() {
    private val _sessionCards = MutableStateFlow<List<CardUi>>(emptyList())
    private val _completionPending = MutableStateFlow<CardCompletionPending?>(null)
    private var currentDeckId: Int? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    val deckFlow =
        // Re-subscribing at midnight makes the deck normalization drop yesterday's completed and postponed cards.
        observeCurrentDayUseCase().flatMapLatest {
            getSelectedDeckUseCase()
                .flatMapLatest { result ->
                    when (result) {
                        is DFResult.Error -> flowOf(null)
                        is DFResult.Success -> {
                            val deckId = result.data
                            if (deckId == null) {
                                flowOf(null)
                            } else {
                                getDeckByIdUseCase(deckId)
                            }
                        }
                    }
                }
        }

    // Emits 0 right away so the stats never hold back the combined UI state.
    private val minutesFlow: Flow<TodaySummary> =
        combine(
            deckFlow.map { (it as? DFResult.Success)?.data?.id }.distinctUntilChanged(),
            observeCurrentDayUseCase(),
        ) { deckId, day -> deckId to day }
            .flatMapLatest { (deckId, day) ->
                if (deckId == null) {
                    flowOf(TodaySummary(day, 0))
                } else {
                    getTodayDeckStatsUseCase(deckId)
                        .map { result ->
                            val totalMillis = (result as? DFResult.Success)?.data?.sumOf { it.totalSpentMillis } ?: 0L
                            TodaySummary(day, totalMillis.milliseconds.inWholeMinutes.toInt())
                        }.onStart { emit(TodaySummary(day, 0)) }
                }
            }

    // Streak of the card on top; recomputed at midnight because an untouched day can break it.
    private val streakFlow: Flow<Int> =
        combine(
            _sessionCards.map { cards -> cards.firstOrNull { !it.isCompleted }?.id }.distinctUntilChanged(),
            observeCurrentDayUseCase(),
        ) { cardId, _ -> cardId }
            .flatMapLatest { cardId ->
                if (cardId == null) {
                    flowOf(0)
                } else {
                    getCardStreakUseCase(cardId).map { (it as? DFResult.Success)?.data ?: 0 }
                }
            }

    private val todayFlow: Flow<TodaySummary> =
        combine(minutesFlow, streakFlow) { summary, streakDays -> summary.copy(streakDays = streakDays) }

    init {
        viewModelScope.launch {
            deckFlow.collectLatest { result ->

                if (result is DFResult.Success) {
                    val deckId = result.data.id
                    val dbCards = result.data.cards.map { it.toUi() }

                    val hasStructureChanged =
                        _sessionCards.value.map { it.id } != dbCards.map { it.id }

                    if (currentDeckId != deckId || hasStructureChanged) {
                        currentDeckId = deckId
                        _sessionCards.value = dbCards
                        return@collectLatest
                    }

                    val dbCardsById = dbCards.associateBy { it.id }

                    _sessionCards.update { current ->
                        current.map { card ->
                            dbCardsById[card.id] ?: card
                        }
                    }
                }
            }
        }
    }

    val notificationPromptSeen: StateFlow<Boolean> =
        observeHintSeenUseCase(OnboardingHint.NotificationPermission)
            .map { (it as? DFResult.Success)?.data ?: true }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val uiState: StateFlow<CardState> =
        combine(
            deckFlow,
            _sessionCards,
            _completionPending,
            observeHintSeenUseCase(OnboardingHint.SwipeCard).map { (it as? DFResult.Success)?.data ?: true },
            todayFlow,
        ) { result, session, pending, swipeSeen, today ->
            when (result) {
                is DFResult.Success -> {
                    CardState(
                        loading = false,
                        name = result.data.name,
                        cards = session.filter { !it.isCompleted },
                        isDeckSelected = true,
                        completionPending = pending,
                        showSwipeHint = !swipeSeen && session.any { !it.isCompleted },
                        doneCount = result.data.cards.count { it.completedAt != null },
                        totalCount = result.data.cards.size,
                        today = today.date,
                        todayMinutes = today.minutes,
                        streakDays = today.streakDays,
                    )
                }
                else -> {
                    CardState(
                        loading = false,
                        isDeckSelected = false,
                        completionPending = pending,
                    )
                }
            }
        }.onStart {
            emit(CardState(loading = true))
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            CardState(loading = true),
        )

    fun process(intent: CardIntent) {
        when (intent) {
            is CardIntent.SwipeTopCard -> swipeTopCard(intent.direction)
            CardIntent.DismissSwipeHint -> viewModelScope.launch { markHintSeenUseCase(OnboardingHint.SwipeCard) }
            CardIntent.NotificationPromptShown ->
                viewModelScope.launch { markHintSeenUseCase(OnboardingHint.NotificationPermission) }
            CardIntent.SkipOnboarding -> viewModelScope.launch { skipOnboardingUseCase() }
            is CardIntent.RequestCompleteCard -> requestCompleteCard(intent.totalMillis)
            is CardIntent.ChangeCompletionTime ->
                _completionPending.update {
                    it?.copy(
                        spentDuration =
                            intent.value.toLongOrNull()?.minutes ?: Duration.ZERO,
                    )
                }
            is CardIntent.MoreCompletionTime -> _completionPending.update { it?.copy(spentDuration = (it.spentDuration + 1.minutes)) }
            is CardIntent.LessCompletionTime ->
                _completionPending.update {
                    it?.copy(spentDuration = (it.spentDuration - 1.minutes).coerceAtLeast(Duration.ZERO))
                }
            is CardIntent.ConfirmCompletion -> confirmCompletion()
            is CardIntent.DismissCompletion -> _completionPending.value = null
        }
    }

    private fun swipeTopCard(direction: SwipeDirection) {
        if (direction != SwipeDirection.LEFT) return
        val card = _sessionCards.value.firstOrNull() ?: return
        viewModelScope.launch { postponeCardUseCase(card.id) }
        _sessionCards.update { it.drop(1) }
    }

    private fun requestCompleteCard(totalMillis: Long) {
        if (_completionPending.value != null) return
        val card = _sessionCards.value.firstOrNull() ?: return
        _completionPending.value =
            CardCompletionPending(
                cardId = card.id,
                cardName = card.name,
                spentDuration = totalMillis.milliseconds.inWholeMinutes.minutes,
            )
    }

    private fun confirmCompletion() {
        val pending = _completionPending.value ?: return
        _completionPending.value = null
        viewModelScope.launch { completeCardUseCase(pending.cardId, pending.spentDuration.inWholeMilliseconds) }
        _sessionCards.update { it.drop(1) }
    }
}

private data class TodaySummary(
    val date: LocalDate,
    val minutes: Int,
    val streakDays: Int = 0,
)
