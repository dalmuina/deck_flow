package com.dalmuina.feature.deck.presentation.deckCreator

import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import com.dalmuina.core.presentation.events.UiEventDispatcher
import com.dalmuina.core.test.data.CardDomainTestData
import com.dalmuina.core.test.data.DeckDomainTestData
import com.dalmuina.core.test.data.ErrorTestData
import com.dalmuina.core.test.helpers.awaitLoaded
import com.dalmuina.core.test.helpers.failure
import com.dalmuina.core.test.helpers.success
import com.dalmuina.core.test.rules.MainDispatcherRule
import com.dalmuina.domain.model.DFResult
import com.dalmuina.domain.model.DataError
import com.dalmuina.domain.model.DeckDomain
import com.dalmuina.domain.usecase.CreateDeckUseCase
import com.dalmuina.domain.usecase.DeleteCardUseCase
import com.dalmuina.domain.usecase.GetAllCardsUseCase
import com.dalmuina.domain.usecase.GetDeckByIdUseCase
import com.dalmuina.domain.usecase.SetDeckCardsUseCase
import com.dalmuina.domain.usecase.UpdateDeckNameUseCase
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

class DeckCreatorViewModelRobot {
    val getAllCardsUseCase = mockk<GetAllCardsUseCase>(relaxed = true)
    val createDeckUseCase = mockk<CreateDeckUseCase>(relaxed = true)
    val updateDeckNameUseCase = mockk<UpdateDeckNameUseCase>(relaxed = true)
    val setDeckCardsUseCase = mockk<SetDeckCardsUseCase>(relaxed = true)
    val getDeckByIdUseCase = mockk<GetDeckByIdUseCase>(relaxed = true)
    val deleteCardUseCase = mockk<DeleteCardUseCase>(relaxed = true)
    val uiEventDispatcher = mockk<UiEventDispatcher>(relaxed = true)
    val applicationScope = TestScope()

    fun build(mode: DeckCreatorMode) =
        DeckCreatorViewModel(
            mode = mode,
            getAllCardsUseCase = getAllCardsUseCase,
            createDeckUseCase = createDeckUseCase,
            updateDeckNameUseCase = updateDeckNameUseCase,
            getDeckByIdUseCase = getDeckByIdUseCase,
            deleteCardUseCase = deleteCardUseCase,
            setDeckCardsUseCase = setDeckCardsUseCase,
            uiEventDispatcher = uiEventDispatcher,
            applicationScope = applicationScope,
        )
}

@OptIn(ExperimentalCoroutinesApi::class)
class DeckCreatorViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var robot: DeckCreatorViewModelRobot
    private lateinit var viewModel: DeckCreatorViewModel

    @Before
    fun setup() {
        robot = DeckCreatorViewModelRobot()
    }

    @Test
    fun `when cards loaded then emits cards in uiState`() =
        runTest {
            val cards = CardDomainTestData.cards(1, 2, 3)

            every { robot.getAllCardsUseCase() } returns
                flowOf(
                    success(cards),
                )

            viewModel = robot.build(DeckCreatorMode.Create)

            viewModel.uiState.test {
                val state = awaitLoaded()

                state.loading shouldBe false
                state.deckCard.size shouldBe 3

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when first card selected in create mode then createDeckUseCase called`() =
        runTest {
            val cards = CardDomainTestData.cards(1, 2)

            every { robot.getAllCardsUseCase() } returns
                flowOf(
                    success(cards),
                )

            coEvery {
                robot.createDeckUseCase(any(), any())
            } returns DFResult.Success(42)

            viewModel = robot.build(DeckCreatorMode.Create)

            viewModel.process(DeckCreatorIntent.SelectedCard(1))

            advanceUntilIdle()

            coVerify {
                robot.createDeckUseCase(any(), listOf(1))
            }
        }

    @Test
    fun `when second card selected in create mode then setDeckCardsUseCase called with resolved deck id`() =
        runTest {
            val cards = CardDomainTestData.cards(1, 2)

            every { robot.getAllCardsUseCase() } returns
                flowOf(
                    success(cards),
                )

            coEvery {
                robot.createDeckUseCase(any(), any())
            } returns DFResult.Success(42)

            viewModel = robot.build(DeckCreatorMode.Create)

            viewModel.process(DeckCreatorIntent.SelectedCard(1))
            advanceUntilIdle()

            viewModel.process(DeckCreatorIntent.SelectedCard(2))
            advanceUntilIdle()

            coVerify(exactly = 1) {
                robot.createDeckUseCase(any(), any())
            }
            coVerify {
                robot.setDeckCardsUseCase(42, listOf(1, 2))
            }
        }

    @Test
    fun `when name changes in create mode before any card added then updateDeckNameUseCase not called`() =
        runTest {
            every { robot.getAllCardsUseCase() } returns
                flowOf(
                    success(emptyList()),
                )

            viewModel = robot.build(DeckCreatorMode.Create)

            viewModel.process(DeckCreatorIntent.NameChanged("New name"))

            advanceTimeBy(1000.milliseconds)
            advanceUntilIdle()

            coVerify(exactly = 0) {
                robot.updateDeckNameUseCase(any(), any())
            }
        }

    @Test
    fun `when name changes in edit mode then updateDeckNameUseCase called`() =
        runTest {
            every { robot.getAllCardsUseCase() } returns
                flowOf(
                    success(emptyList()),
                )

            viewModel = robot.build(DeckCreatorMode.Edit(5))

            viewModel.process(DeckCreatorIntent.NameChanged("New name"))

            advanceTimeBy(1000.milliseconds)
            advanceUntilIdle()

            coVerify {
                robot.updateDeckNameUseCase(5, "New name")
            }
        }

    @Test
    fun `when name cleared in edit mode then updateDeckNameUseCase is never called with blank name`() =
        runTest {
            every { robot.getAllCardsUseCase() } returns
                flowOf(
                    success(emptyList()),
                )

            viewModel = robot.build(DeckCreatorMode.Edit(5))

            viewModel.process(DeckCreatorIntent.NameChanged(""))

            advanceTimeBy(1000.milliseconds)
            advanceUntilIdle()

            coVerify(exactly = 0) {
                robot.updateDeckNameUseCase(any(), match<String> { it.isBlank() })
            }
        }

    @Test
    fun `when name is only whitespace in edit mode then updateDeckNameUseCase is never called with blank name`() =
        runTest {
            every { robot.getAllCardsUseCase() } returns
                flowOf(
                    success(emptyList()),
                )

            viewModel = robot.build(DeckCreatorMode.Edit(5))

            viewModel.process(DeckCreatorIntent.NameChanged("   "))

            advanceTimeBy(1000.milliseconds)
            advanceUntilIdle()

            coVerify(exactly = 0) {
                robot.updateDeckNameUseCase(any(), match<String> { it.isBlank() })
            }
        }

    @Test
    fun `when name cleared then valid name typed in edit mode then the valid name is saved`() =
        runTest {
            every { robot.getAllCardsUseCase() } returns
                flowOf(
                    success(emptyList()),
                )

            viewModel = robot.build(DeckCreatorMode.Edit(5))

            viewModel.process(DeckCreatorIntent.NameChanged(""))
            advanceTimeBy(1000.milliseconds)
            advanceUntilIdle()

            viewModel.process(DeckCreatorIntent.NameChanged("New name"))
            advanceTimeBy(1000.milliseconds)
            advanceUntilIdle()

            coVerify(exactly = 0) {
                robot.updateDeckNameUseCase(any(), match<String> { it.isBlank() })
            }
            coVerify {
                robot.updateDeckNameUseCase(5, "New name")
            }
        }

    @Test
    fun `when deck re-emits old name after name change then keeps typed name and updates selected cards`() =
        runTest {
            val deckFlow =
                MutableStateFlow<DFResult<DeckDomain, DataError>>(
                    success(
                        DeckDomainTestData.deck(
                            id = 5,
                            name = "Old name",
                            cards = listOf(CardDomainTestData.card(id = 1, order = 0)),
                        ),
                    ),
                )
            every { robot.getAllCardsUseCase() } returns flowOf(success(CardDomainTestData.cards(1, 2)))
            every { robot.getDeckByIdUseCase(5) } returns deckFlow

            viewModel = robot.build(DeckCreatorMode.Edit(5))
            val job = launch { viewModel.uiState.collect() }
            advanceUntilIdle()

            viewModel.process(DeckCreatorIntent.NameChanged("New name"))
            deckFlow.value =
                success(
                    DeckDomainTestData.deck(
                        id = 5,
                        name = "Old name",
                        cards =
                            listOf(
                                CardDomainTestData.card(id = 1, order = 0),
                                CardDomainTestData.card(id = 2, order = 1),
                            ),
                    ),
                )
            advanceUntilIdle()

            val state = viewModel.uiState.value
            state.name shouldBe "New name"
            state.deckCard.filter { it.isSelected }.map { it.id } shouldBe listOf(1, 2)

            job.cancel()
        }

    @Test
    fun `when selecting card in edit mode then addCardToDeckUseCase called`() =
        runTest {
            val cards = CardDomainTestData.cards(1)

            every { robot.getAllCardsUseCase() } returns
                flowOf(
                    success(cards),
                )

            viewModel = robot.build(DeckCreatorMode.Edit(10))

            viewModel.process(DeckCreatorIntent.SelectedCard(1))

            advanceUntilIdle()

            coVerify {
                robot.setDeckCardsUseCase(10, listOf(1))
            }
        }

    @Test
    fun `when an already selected card is reported as created then it is not added again`() =
        runTest {
            val cards = CardDomainTestData.cards(1)

            every { robot.getAllCardsUseCase() } returns
                flowOf(
                    success(cards),
                )

            viewModel = robot.build(DeckCreatorMode.Edit(10))

            viewModel.process(DeckCreatorIntent.CardCreated(1))
            advanceUntilIdle()
            viewModel.process(DeckCreatorIntent.CardCreated(1))
            advanceUntilIdle()

            coVerify(exactly = 1) {
                robot.setDeckCardsUseCase(10, listOf(1))
            }
        }

    @Test
    fun `when reorder then selected cards order is updated`() =
        runTest {
            val cards = CardDomainTestData.cards(1, 2, 3)
            every { robot.getAllCardsUseCase() } returns flowOf(success(cards))
            coEvery { robot.createDeckUseCase(any(), any()) } returns DFResult.Success(1)

            viewModel = robot.build(DeckCreatorMode.Create)

            viewModel.process(DeckCreatorIntent.SelectedCard(1))
            viewModel.process(DeckCreatorIntent.SelectedCard(2))
            viewModel.process(DeckCreatorIntent.SelectedCard(3))
            viewModel.process(DeckCreatorIntent.Reorder(from = 0, to = 2))

            viewModel.uiState.test {
                val state = awaitLoaded()
                val selected = state.deckCard.filter { it.isSelected }
                selected[0].id shouldBe 2
                selected[1].id shouldBe 3
                selected[2].id shouldBe 1
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when reorder in edit mode then setDeckCardsUseCase called with new order`() =
        runTest {
            val cards = CardDomainTestData.cards(1, 2, 3)
            every { robot.getAllCardsUseCase() } returns flowOf(success(cards))

            viewModel = robot.build(DeckCreatorMode.Edit(10))

            viewModel.process(DeckCreatorIntent.SelectedCard(1))
            viewModel.process(DeckCreatorIntent.SelectedCard(2))
            viewModel.process(DeckCreatorIntent.SelectedCard(3))
            viewModel.process(DeckCreatorIntent.Reorder(from = 0, to = 2))

            advanceUntilIdle()

            coVerify {
                robot.setDeckCardsUseCase(10, listOf(2, 3, 1))
            }
        }

    @Test
    fun `when delete card fails then dispatch snackbar`() =
        runTest {
            every { robot.getAllCardsUseCase() } returns
                flowOf(
                    success(CardDomainTestData.cards(1)),
                )
            coEvery { robot.deleteCardUseCase(1) } returns failure(ErrorTestData.unknown)

            viewModel = robot.build(DeckCreatorMode.Create)

            val job = launch { viewModel.uiState.collect() }
            advanceUntilIdle()

            viewModel.process(DeckCreatorIntent.RequestDeleteCard(1))
            viewModel.process(DeckCreatorIntent.ConfirmDeleteCard)

            advanceUntilIdle()

            job.cancel()

            coVerify {
                robot.uiEventDispatcher.dispatch(any())
            }
        }

    @Test
    fun `when name and card are set then canSave is true`() =
        runTest {
            every { robot.getAllCardsUseCase() } returns flowOf(success(CardDomainTestData.cards(1)))
            coEvery { robot.createDeckUseCase(any(), any()) } returns DFResult.Success(42)

            viewModel = robot.build(DeckCreatorMode.Create)

            viewModel.process(DeckCreatorIntent.NameChanged("Morning routine"))
            viewModel.process(DeckCreatorIntent.SelectedCard(1))
            advanceUntilIdle()

            viewModel.uiState.test {
                val state = awaitLoaded()
                state.canSave shouldBe true
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when only name is set then canSave is false`() =
        runTest {
            every { robot.getAllCardsUseCase() } returns flowOf(success(CardDomainTestData.cards(1)))

            viewModel = robot.build(DeckCreatorMode.Create)

            viewModel.process(DeckCreatorIntent.NameChanged("Morning routine"))
            advanceUntilIdle()

            viewModel.uiState.test {
                val state = awaitLoaded()
                state.canSave shouldBe false
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when save deck then deck name is updated and DeckSaved emitted`() =
        runTest {
            every { robot.getAllCardsUseCase() } returns flowOf(success(CardDomainTestData.cards(1)))
            coEvery { robot.createDeckUseCase(any(), any()) } returns DFResult.Success(42)
            coEvery { robot.updateDeckNameUseCase(any(), any()) } returns DFResult.Success(Unit)

            viewModel = robot.build(DeckCreatorMode.Create)

            viewModel.process(DeckCreatorIntent.NameChanged("Morning routine"))
            viewModel.process(DeckCreatorIntent.SelectedCard(1))
            advanceUntilIdle()

            viewModel.events.test {
                viewModel.process(DeckCreatorIntent.SaveDeck)

                awaitItem() shouldBe DeckCreatorEvent.DeckSaved
                cancelAndIgnoreRemainingEvents()
            }

            coVerify {
                robot.updateDeckNameUseCase(42, "Morning routine")
            }
        }

    private fun leaveScreen(viewModel: DeckCreatorViewModel) {
        val store = ViewModelStore()
        store.put("screen", viewModel)
        store.clear()
    }

    private fun stubStoredDeckName(name: String) {
        every { robot.getAllCardsUseCase() } returns flowOf(success(emptyList()))
        every { robot.getDeckByIdUseCase(5) } returns
            flowOf(success(DeckDomainTestData.deck(id = 5, name = name, cards = emptyList())))
    }

    @Test
    fun `when debounce period passes with unchanged stored name then updateDeckNameUseCase is never called`() =
        runTest {
            stubStoredDeckName("Old name")

            viewModel = robot.build(DeckCreatorMode.Edit(5))

            advanceTimeBy(1000.milliseconds)
            advanceUntilIdle()

            coVerify(exactly = 0) {
                robot.updateDeckNameUseCase(any(), any())
            }
        }

    @Test
    fun `when name typed and screen left before debounce then updateDeckNameUseCase called once with typed name`() =
        runTest {
            stubStoredDeckName("Old name")

            viewModel = robot.build(DeckCreatorMode.Edit(5))
            advanceUntilIdle()

            viewModel.process(DeckCreatorIntent.NameChanged("New name"))
            advanceTimeBy(500.milliseconds)
            leaveScreen(viewModel)
            advanceUntilIdle()

            coVerify(exactly = 1) {
                robot.updateDeckNameUseCase(5, "New name")
            }
        }

    @Test
    fun `when screen left without name changes then updateDeckNameUseCase is never called`() =
        runTest {
            stubStoredDeckName("Old name")

            viewModel = robot.build(DeckCreatorMode.Edit(5))
            advanceUntilIdle()

            leaveScreen(viewModel)
            advanceUntilIdle()

            coVerify(exactly = 0) {
                robot.updateDeckNameUseCase(any(), any())
            }
        }

    @Test
    fun `when name cleared and screen left then updateDeckNameUseCase is never called with blank name`() =
        runTest {
            stubStoredDeckName("Old name")

            viewModel = robot.build(DeckCreatorMode.Edit(5))
            advanceUntilIdle()

            viewModel.process(DeckCreatorIntent.NameChanged(""))
            leaveScreen(viewModel)
            advanceUntilIdle()

            coVerify(exactly = 0) {
                robot.updateDeckNameUseCase(any(), match<String> { it.isBlank() })
            }
        }

    @Test
    fun `when name already saved by debounce and screen left then updateDeckNameUseCase is called only once`() =
        runTest {
            stubStoredDeckName("Old name")
            coEvery { robot.updateDeckNameUseCase(any(), any()) } returns DFResult.Success(Unit)

            viewModel = robot.build(DeckCreatorMode.Edit(5))
            advanceUntilIdle()

            viewModel.process(DeckCreatorIntent.NameChanged("New name"))
            advanceTimeBy(1000.milliseconds)
            advanceUntilIdle()

            leaveScreen(viewModel)
            advanceUntilIdle()

            coVerify(exactly = 1) {
                robot.updateDeckNameUseCase(5, "New name")
            }
        }

    @Test
    fun `when deck created by adding a card and name typed then screen left before debounce then name is saved`() =
        runTest {
            every { robot.getAllCardsUseCase() } returns flowOf(success(CardDomainTestData.cards(1)))
            coEvery { robot.createDeckUseCase(any(), any()) } returns DFResult.Success(42)

            viewModel = robot.build(DeckCreatorMode.Create)

            viewModel.process(DeckCreatorIntent.SelectedCard(1))
            advanceUntilIdle()

            viewModel.process(DeckCreatorIntent.NameChanged("Morning routine"))
            advanceTimeBy(500.milliseconds)
            leaveScreen(viewModel)
            advanceUntilIdle()

            coVerify(exactly = 1) {
                robot.updateDeckNameUseCase(42, "Morning routine")
            }
        }

    @Test
    fun `when save deck fails then snackbar dispatched and DeckSaved not emitted`() =
        runTest {
            every { robot.getAllCardsUseCase() } returns flowOf(success(CardDomainTestData.cards(1)))
            coEvery { robot.createDeckUseCase(any(), any()) } returns DFResult.Success(42)
            coEvery { robot.updateDeckNameUseCase(any(), any()) } returns failure(ErrorTestData.unknown)

            viewModel = robot.build(DeckCreatorMode.Create)

            viewModel.process(DeckCreatorIntent.NameChanged("Morning routine"))
            viewModel.process(DeckCreatorIntent.SelectedCard(1))
            advanceUntilIdle()

            viewModel.events.test {
                viewModel.process(DeckCreatorIntent.SaveDeck)
                advanceUntilIdle()

                expectNoEvents()
                cancelAndIgnoreRemainingEvents()
            }

            coVerify {
                robot.uiEventDispatcher.dispatch(any())
            }
        }
}
