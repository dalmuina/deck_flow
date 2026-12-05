package com.dalmuina.feature.deck.presentation.deckSelector

import app.cash.turbine.test
import com.dalmuina.core.presentation.events.UiEventDispatcher
import com.dalmuina.core.test.data.DeckDomainTestData
import com.dalmuina.core.test.data.ErrorTestData
import com.dalmuina.core.test.helpers.awaitLoaded
import com.dalmuina.core.test.helpers.failure
import com.dalmuina.core.test.helpers.success
import com.dalmuina.core.test.rules.MainDispatcherRule
import com.dalmuina.domain.model.DFResult
import com.dalmuina.domain.model.DataError
import com.dalmuina.domain.model.OnboardingHint
import com.dalmuina.domain.usecase.DeleteDeckUseCase
import com.dalmuina.domain.usecase.GetAllDecksUseCase
import com.dalmuina.domain.usecase.GetSelectedDeckUseCase
import com.dalmuina.domain.usecase.MarkHintSeenUseCase
import com.dalmuina.domain.usecase.ObserveHintSeenUseCase
import com.dalmuina.domain.usecase.SetSelectedDeckUseCase
import com.dalmuina.domain.usecase.SkipOnboardingUseCase
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class DeckSelectorViewModelRobot {
    val getAllDecksUseCase = mockk<GetAllDecksUseCase>(relaxed = true)
    val deleteDeckUseCase = mockk<DeleteDeckUseCase>(relaxed = true)
    val getSelectedDeckUseCase = mockk<GetSelectedDeckUseCase>(relaxed = true)
    val setSelectedDeckUseCase = mockk<SetSelectedDeckUseCase>(relaxed = true)
    val uiEventDispatcher = mockk<UiEventDispatcher>(relaxed = true)
    val observeHintSeenUseCase = mockk<ObserveHintSeenUseCase>(relaxed = true)
    val markHintSeenUseCase = mockk<MarkHintSeenUseCase>(relaxed = true)
    val skipOnboardingUseCase = mockk<SkipOnboardingUseCase>(relaxed = true)

    init {
        every { observeHintSeenUseCase(any()) } returns flowOf(DFResult.Success(true))
    }

    fun build() =
        DeckSelectorViewModel(
            getAllDecksUseCase,
            deleteDeckUseCase,
            getSelectedDeckUseCase,
            setSelectedDeckUseCase,
            uiEventDispatcher,
            observeHintSeenUseCase,
            markHintSeenUseCase,
            skipOnboardingUseCase,
        )
}

@OptIn(ExperimentalCoroutinesApi::class)
class DeckSelectorViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var robot: DeckSelectorViewModelRobot
    private lateinit var viewModel: DeckSelectorViewModel

    @Before
    fun setup() {
        robot = DeckSelectorViewModelRobot()
    }

    @Test
    fun `when decks loaded then emits decks with selected`() =
        runTest {
            val decks = DeckDomainTestData.decks(1, 2, 3)

            every { robot.getAllDecksUseCase() } returns
                flowOf(
                    success(decks),
                )

            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(2))

            viewModel = robot.build()

            viewModel.uiState.test {
                val state = awaitLoaded()

                state.loading shouldBe false
                state.deckList.size shouldBe 3
                state.deckList.first { it.id == 2 }.isSelected shouldBe true

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when SelectDeck intent then calls setSelectedDeckUseCase`() =
        runTest {
            viewModel = robot.build()
            viewModel.process(DeckSelectorIntent.SelectDeck(2))

            advanceUntilIdle()

            coVerify(exactly = 1) {
                robot.setSelectedDeckUseCase(2)
            }
        }

    @Test
    fun `when deleting selected deck selects next deck`() =
        runTest {
            val decks = DeckDomainTestData.decks(1, 2, 3)

            every { robot.getAllDecksUseCase() } returns
                flowOf(
                    success(decks),
                )

            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(2))

            coEvery { robot.deleteDeckUseCase(2) } returns DFResult.Success(3)

            viewModel = robot.build()

            viewModel.uiState.test {
                awaitLoaded()

                viewModel.process(DeckSelectorIntent.RequestDeleteDeck(2))
                viewModel.process(DeckSelectorIntent.ConfirmDeleteDeck)

                advanceUntilIdle()

                coVerify { robot.deleteDeckUseCase(2) }
                coVerify { robot.setSelectedDeckUseCase(3) }

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when delete fails then dispatch snackbar`() =
        runTest {
            val decks = DeckDomainTestData.decks(1)

            every { robot.getAllDecksUseCase() } returns flowOf(success(decks))
            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(1))
            coEvery { robot.deleteDeckUseCase(1) } returns failure(ErrorTestData.unknown)

            viewModel = robot.build()

            val job = launch { viewModel.uiState.collect() }
            advanceUntilIdle()

            viewModel.process(DeckSelectorIntent.RequestDeleteDeck(1))
            viewModel.process(DeckSelectorIntent.ConfirmDeleteDeck)

            advanceUntilIdle()

            job.cancel()

            coVerify {
                robot.uiEventDispatcher.dispatch(any())
            }
        }

    @Test
    fun `when no selected deck then first deck becomes selected`() =
        runTest {
            val decks = DeckDomainTestData.decks(1, 2, 3)

            every { robot.getAllDecksUseCase() } returns
                flowOf(
                    success(decks),
                )

            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(null))

            viewModel = robot.build()
            viewModel.uiState.test {
                val state = awaitLoaded()

                state.deckList.first { it.id == 1 }.isSelected shouldBe true

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when activate deck hint not seen and decks exist then shows hint`() =
        runTest {
            val decks = DeckDomainTestData.decks(1, 2)

            every { robot.getAllDecksUseCase() } returns flowOf(success(decks))
            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(1))
            every { robot.observeHintSeenUseCase(OnboardingHint.ActivateDeck) } returns flowOf(DFResult.Success(false))

            viewModel = robot.build()

            viewModel.uiState.test {
                val state = awaitLoaded()

                state.showActivateDeckHint shouldBe true

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when no decks then activate deck hint is hidden`() =
        runTest {
            every { robot.getAllDecksUseCase() } returns flowOf(success(emptyList()))
            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(null))
            every { robot.observeHintSeenUseCase(OnboardingHint.ActivateDeck) } returns flowOf(DFResult.Success(false))

            viewModel = robot.build()

            viewModel.uiState.test {
                val state = awaitLoaded()

                state.showActivateDeckHint shouldBe false

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when activate deck hint read fails then activate deck hint is hidden`() =
        runTest {
            val decks = DeckDomainTestData.decks(1, 2)

            every { robot.getAllDecksUseCase() } returns flowOf(success(decks))
            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(1))
            every { robot.observeHintSeenUseCase(OnboardingHint.ActivateDeck) } returns
                flowOf(DFResult.Error(DataError.Preferences.Unknown()))

            viewModel = robot.build()

            viewModel.uiState.test {
                val state = awaitLoaded()

                state.showActivateDeckHint shouldBe false

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when DismissActivateDeckHint intent then marks activate deck hint as seen`() =
        runTest {
            viewModel = robot.build()
            viewModel.process(DeckSelectorIntent.DismissActivateDeckHint)

            advanceUntilIdle()

            coVerify(exactly = 1) { robot.markHintSeenUseCase(OnboardingHint.ActivateDeck) }
        }

    @Test
    fun `when SkipOnboarding intent then skips all hints`() =
        runTest {
            viewModel = robot.build()
            viewModel.process(DeckSelectorIntent.SkipOnboarding)

            advanceUntilIdle()

            coVerify(exactly = 1) { robot.skipOnboardingUseCase() }
        }
}
