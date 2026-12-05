package com.dalmuina.feature.deck.presentation.deckSelector

import androidx.compose.runtime.Stable
import com.dalmuina.feature.deck.model.DeckUi

@Stable
data class DeckSelectorState(
    val loading: Boolean = false,
    val deckList: List<DeckUi> = emptyList(),
    val deckPendingDelete: DeckUi? = null,
    val showActivateDeckHint: Boolean = false,
)
