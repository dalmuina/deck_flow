package com.dalmuina.feature.deck.presentation.cardCreator

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dalmuina.core.presentation.events.UiEvent
import com.dalmuina.core.presentation.events.UiEventDispatcher
import com.dalmuina.core.presentation.mappers.toUiText
import com.dalmuina.domain.model.CardDomain
import com.dalmuina.domain.model.FIXED_CARD_DURATION_MILLIS
import com.dalmuina.domain.model.MAX_CARD_DESCRIPTION_LENGTH
import com.dalmuina.domain.model.onFailure
import com.dalmuina.domain.model.onSuccess
import com.dalmuina.domain.usecase.GetCardByIdUseCase
import com.dalmuina.domain.usecase.SaveCardUseCase
import com.dalmuina.domain.usecase.UpdateCardUseCase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CardCreatorViewModel(
    private val mode: CardCreatorMode,
    private val saveCardUseCase: SaveCardUseCase,
    private val updateCardUseCase: UpdateCardUseCase,
    private val getCardByIdUseCase: GetCardByIdUseCase,
    private val uiEventDispatcher: UiEventDispatcher,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    // Present only when the user typed before the process was killed.
    private val restoredName: String? = savedStateHandle[KEY_NAME]
    private val restoredDescription: String? = savedStateHandle[KEY_DESCRIPTION]
    private val hasRestoredInput = restoredName != null

    private val _uiState =
        MutableStateFlow(
            CardCreatorState(
                loading = mode is CardCreatorMode.Edit && !hasRestoredInput,
                name = restoredName.orEmpty(),
                description = restoredDescription.orEmpty(),
            ),
        )
    val uiState: StateFlow<CardCreatorState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<CardCreatorEvent>()
    val events = _events.asSharedFlow()

    init {
        if (!hasRestoredInput) {
            mode.cardId?.let {
                loadCard(it)
            }
        }
    }

    fun process(intent: CardCreatorIntent) {
        when (intent) {
            is CardCreatorIntent.NameChanged -> changeName(intent.value)
            is CardCreatorIntent.DescriptionChanged -> changeDescription(intent.value)
            is CardCreatorIntent.SaveActivity -> if (!_uiState.value.processing) saveCard()
            CardCreatorIntent.Cancel -> if (!_uiState.value.processing) cancel()
        }
    }

    private fun loadCard(cardId: Int) {
        viewModelScope.launch {
            reduce {
                copy(
                    loading = true,
                )
            }
            getCardByIdUseCase(cardId)
                .onSuccess { card ->
                    reduce {
                        copy(
                            loading = false,
                            name = card.name,
                            description = card.description.orEmpty(),
                        )
                    }
                }.onFailure { error ->
                    uiEventDispatcher.dispatch(
                        UiEvent.ShowSnackBar(error.toUiText()),
                    )
                    reduce {
                        copy(
                            loading = false,
                        )
                    }
                }
        }
    }

    private fun changeName(value: String) {
        reduce {
            copy(
                name = value,
            )
        }
        persistInput()
    }

    private fun changeDescription(value: String) {
        reduce {
            copy(
                description = value.take(MAX_CARD_DESCRIPTION_LENGTH),
            )
        }
        persistInput()
    }

    // Both fields are saved together so an edited name cannot restore next to a blank description.
    private fun persistInput() {
        val state = _uiState.value
        savedStateHandle[KEY_NAME] = state.name
        savedStateHandle[KEY_DESCRIPTION] = state.description
    }

    private fun saveCard() {
        // Set before launching so a second tap cannot slip in before the coroutine starts.
        reduce { copy(processing = true) }
        viewModelScope.launch {
            val card = buildCard()
            val result =
                when (mode) {
                    CardCreatorMode.Create ->
                        saveCardUseCase(card)

                    is CardCreatorMode.Edit ->
                        updateCardUseCase(card)
                }
            result
                .onSuccess { cardId ->
                    _events.emit(CardCreatorEvent.CloseScreen(cardId))
                }.onFailure { error ->
                    uiEventDispatcher.dispatch(
                        UiEvent.ShowSnackBar(error.toUiText()),
                    )
                    reduce { copy(processing = false) }
                }
        }
    }

    private fun buildCard(): CardDomain {
        val state = _uiState.value
        return CardDomain(
            id = mode.cardId ?: 0,
            name = state.name,
            durationMillis = FIXED_CARD_DURATION_MILLIS,
            description = state.description.ifBlank { null },
        )
    }

    private fun cancel() {
        reduce { copy(processing = true) }
        viewModelScope.launch {
            _events.emit(CardCreatorEvent.CloseScreen(null))
        }
    }

    private inline fun reduce(reducer: CardCreatorState.() -> CardCreatorState) {
        _uiState.update {
            it.reducer()
        }
    }
}

private const val KEY_NAME = "card_creator_name"
private const val KEY_DESCRIPTION = "card_creator_description"
