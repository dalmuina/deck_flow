package com.dalmuina.di

import com.dalmuina.feature.deck.presentation.cardCreator.CardCreatorViewModel
import com.dalmuina.feature.deck.presentation.deckCreator.DeckCreatorViewModel
import com.dalmuina.feature.deck.presentation.deckSelector.DeckSelectorViewModel
import kotlinx.coroutines.CoroutineScope
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

val featureDeckModule =
    module {
        viewModelOf(::DeckSelectorViewModel)
        viewModel { params ->
            DeckCreatorViewModel(
                mode = params.get(),
                getAllCardsUseCase = get(),
                createDeckUseCase = get(),
                updateDeckNameUseCase = get(),
                getDeckByIdUseCase = get(),
                deleteCardUseCase = get(),
                setDeckCardsUseCase = get(),
                uiEventDispatcher = get(),
                applicationScope = get<CoroutineScope>(named("ApplicationScope")),
            )
        }
        viewModelOf(::CardCreatorViewModel)
    }
