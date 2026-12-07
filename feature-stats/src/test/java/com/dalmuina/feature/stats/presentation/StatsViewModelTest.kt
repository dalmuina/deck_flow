package com.dalmuina.feature.stats.presentation

import app.cash.turbine.test
import com.dalmuina.core.test.data.CardDomainTestData
import com.dalmuina.core.test.data.DeckDomainTestData
import com.dalmuina.core.test.helpers.awaitLoaded
import com.dalmuina.core.test.helpers.success
import com.dalmuina.core.test.rules.MainDispatcherRule
import com.dalmuina.domain.model.DailyStatsDomain
import com.dalmuina.domain.usecase.GetAllDecksUseCase
import com.dalmuina.domain.usecase.GetCardStatsUseCase
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val getAllDecksUseCase = mockk<GetAllDecksUseCase>()
    private val getCardStatsUseCase = mockk<GetCardStatsUseCase>()

    @Test
    fun `when a card belongs to two decks then it appears once in activityOptions in first-appearance order`() =
        runTest {
            val sharedCard = CardDomainTestData.card(id = 2, name = "Shared")
            val decks =
                listOf(
                    DeckDomainTestData.deck(
                        id = 1,
                        cards = listOf(CardDomainTestData.card(id = 1), sharedCard),
                    ),
                    DeckDomainTestData.deck(
                        id = 2,
                        cards = listOf(sharedCard, CardDomainTestData.card(id = 3)),
                    ),
                )

            every { getAllDecksUseCase() } returns flowOf(success(decks))
            every { getCardStatsUseCase(any(), any(), any()) } returns
                flowOf(success(emptyList<DailyStatsDomain>()))

            val viewModel = StatsViewModel(getAllDecksUseCase, getCardStatsUseCase)

            viewModel.uiState.test {
                val state = awaitLoaded()

                state.activityOptions.map { it.id } shouldBe listOf(1, 2, 3)

                cancelAndIgnoreRemainingEvents()
            }
        }
}
