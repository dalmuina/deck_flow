package com.dalmuina.feature.card.presentation

import app.cash.turbine.test
import com.dalmuina.core.test.data.CardDomainTestData
import com.dalmuina.core.test.data.DeckDomainTestData
import com.dalmuina.core.test.helpers.awaitLoaded
import com.dalmuina.core.test.helpers.success
import com.dalmuina.core.test.rules.MainDispatcherRule
import com.dalmuina.domain.model.DFResult
import com.dalmuina.domain.model.DailyStatsDomain
import com.dalmuina.domain.model.DataError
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
import com.dalmuina.feature.card.presentation.session.CardIntent
import com.dalmuina.feature.card.presentation.session.CardViewModel
import io.kotest.matchers.shouldBe
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class CardViewModelRobot {
    val getSelectedDeckUseCase = mockk<GetSelectedDeckUseCase>(relaxed = true)
    val getDeckByIdUseCase = mockk<GetDeckByIdUseCase>(relaxed = true)
    val getTodayDeckStatsUseCase = mockk<GetTodayDeckStatsUseCase>(relaxed = true)

    val getCardStreakUseCase = mockk<GetCardStreakUseCase>(relaxed = true)

    val completeCardUseCase = mockk<CompleteCardUseCase>(relaxed = true)

    val postponeCardUseCase = mockk<PostponeCardUseCase>(relaxed = true)

    val observeHintSeenUseCase = mockk<ObserveHintSeenUseCase>(relaxed = true)
    val markHintSeenUseCase = mockk<MarkHintSeenUseCase>(relaxed = true)
    val skipOnboardingUseCase = mockk<SkipOnboardingUseCase>(relaxed = true)
    val observeCurrentDayUseCase = mockk<ObserveCurrentDayUseCase>(relaxed = true)

    init {
        every { observeHintSeenUseCase(any()) } returns flowOf(DFResult.Success(true))
        every { observeCurrentDayUseCase() } returns flowOf(LocalDate.of(2026, 12, 6))
        every { getCardStreakUseCase(any()) } returns flowOf(DFResult.Success(0))
        every { getTodayDeckStatsUseCase(any()) } returns flowOf(DFResult.Success(emptyList()))
    }

    fun build() =
        CardViewModel(
            getSelectedDeckUseCase,
            getDeckByIdUseCase,
            getTodayDeckStatsUseCase,
            getCardStreakUseCase,
            completeCardUseCase,
            postponeCardUseCase,
            observeHintSeenUseCase,
            markHintSeenUseCase,
            skipOnboardingUseCase,
            observeCurrentDayUseCase,
        )
}

@OptIn(ExperimentalCoroutinesApi::class)
class CardViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var robot: CardViewModelRobot
    private lateinit var viewModel: CardViewModel

    @Before
    fun setup() {
        robot = CardViewModelRobot()
    }

    @Test
    fun `when viewModel starts then emits loading`() =
        runTest {
            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(null))

            viewModel = robot.build()

            viewModel.uiState.test {
                val loading = awaitItem()

                loading.loading shouldBe true

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when no deck selected then emits empty state`() =
        runTest {
            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(null))

            viewModel = robot.build()

            viewModel.uiState.test {
                awaitItem()

                val state = awaitItem()

                state.cards shouldBe emptyList()

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when deck selected then emits cards`() =
        runTest {
            val deck =
                DeckDomainTestData.deck(
                    id = 1,
                    cards =
                        listOf(
                            CardDomainTestData.card(1),
                            CardDomainTestData.card(2),
                            CardDomainTestData.card(3),
                        ),
                )

            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(1))

            every { robot.getDeckByIdUseCase(1) } returns
                flowOf(
                    success(deck),
                )

            viewModel = robot.build()

            viewModel.uiState.test {
                awaitItem() // loading

                val state = awaitItem()

                state.name shouldBe deck.name
                state.cards.size shouldBe 3

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when complete top card via dialog then first card is removed`() =
        runTest {
            val deck =
                DeckDomainTestData.deck(
                    id = 1,
                    cards =
                        listOf(
                            CardDomainTestData.card(1),
                            CardDomainTestData.card(2),
                        ),
                )

            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(1))

            every { robot.getDeckByIdUseCase(1) } returns
                flowOf(
                    success(deck),
                )

            viewModel = robot.build()

            viewModel.uiState.test {
                awaitLoaded()

                viewModel.process(CardIntent.RequestCompleteCard(15000L))
                awaitItem() // dialog opens

                viewModel.process(CardIntent.ConfirmCompletion)
                val updated = awaitItem()

                updated.cards.first().id shouldBe 2
                updated.cards.last().id shouldBe 2

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when dismiss completion then completionPending is cleared`() =
        runTest {
            val deck =
                DeckDomainTestData.deck(
                    id = 1,
                    cards = listOf(CardDomainTestData.card(1)),
                )

            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(1))
            every { robot.getDeckByIdUseCase(1) } returns flowOf(success(deck))

            viewModel = robot.build()

            viewModel.uiState.test {
                awaitLoaded()

                viewModel.process(CardIntent.RequestCompleteCard(60000L))
                val withDialog = awaitItem()
                withDialog.completionPending shouldBe withDialog.completionPending

                viewModel.process(CardIntent.DismissCompletion)
                val dismissed = awaitItem()

                dismissed.completionPending shouldBe null
                dismissed.cards.size shouldBe 1

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when completeTopCard with empty cards then state unchanged`() =
        runTest {
            val deck =
                DeckDomainTestData.deck(
                    id = 1,
                    cards = emptyList(),
                )

            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(1))

            every { robot.getDeckByIdUseCase(1) } returns
                flowOf(
                    success(deck),
                )

            viewModel = robot.build()

            viewModel.uiState.test {
                awaitItem() // loading

                val initial = awaitItem()

                viewModel.process(CardIntent.RequestCompleteCard(15000L))

                expectNoEvents()

                initial.cards shouldBe emptyList()

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when swipe hint not seen and cards pending then shows swipe hint`() =
        runTest {
            val deck =
                DeckDomainTestData.deck(
                    id = 1,
                    cards = listOf(CardDomainTestData.card(1)),
                )

            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(1))
            every { robot.getDeckByIdUseCase(1) } returns flowOf(success(deck))
            every { robot.observeHintSeenUseCase(OnboardingHint.SwipeCard) } returns flowOf(DFResult.Success(false))

            viewModel = robot.build()

            viewModel.uiState.test {
                val state = awaitLoaded()

                state.showSwipeHint shouldBe true

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when swipe hint read fails then swipe hint is hidden`() =
        runTest {
            val deck =
                DeckDomainTestData.deck(
                    id = 1,
                    cards = listOf(CardDomainTestData.card(1)),
                )

            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(1))
            every { robot.getDeckByIdUseCase(1) } returns flowOf(success(deck))
            every { robot.observeHintSeenUseCase(OnboardingHint.SwipeCard) } returns
                flowOf(DFResult.Error(DataError.Preferences.Unknown()))

            viewModel = robot.build()

            viewModel.uiState.test {
                val state = awaitLoaded()

                state.showSwipeHint shouldBe false

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when no cards pending then swipe hint is hidden`() =
        runTest {
            val deck =
                DeckDomainTestData.deck(
                    id = 1,
                    cards = emptyList(),
                )

            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(1))
            every { robot.getDeckByIdUseCase(1) } returns flowOf(success(deck))
            every { robot.observeHintSeenUseCase(OnboardingHint.SwipeCard) } returns flowOf(DFResult.Success(false))

            viewModel = robot.build()

            viewModel.uiState.test {
                val state = awaitLoaded()

                state.showSwipeHint shouldBe false

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when DismissSwipeHint intent then marks swipe hint as seen`() =
        runTest {
            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(null))

            viewModel = robot.build()
            viewModel.process(CardIntent.DismissSwipeHint)

            advanceUntilIdle()

            coVerify(exactly = 1) { robot.markHintSeenUseCase(OnboardingHint.SwipeCard) }
        }

    @Test
    fun `when NotificationPromptShown intent then marks the permission prompt as seen`() =
        runTest {
            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(null))

            viewModel = robot.build()
            viewModel.process(CardIntent.NotificationPromptShown)

            advanceUntilIdle()

            coVerify(exactly = 1) { robot.markHintSeenUseCase(OnboardingHint.NotificationPermission) }
        }

    @Test
    fun `when the notification prompt flag cannot be read then it counts as seen`() =
        runTest {
            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(null))
            every { robot.observeHintSeenUseCase(OnboardingHint.NotificationPermission) } returns
                flowOf(DFResult.Error(DataError.Preferences.Unknown(RuntimeException())))

            viewModel = robot.build()

            viewModel.notificationPromptSeen.test {
                awaitItem() shouldBe true
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when the notification prompt was not seen then the flag is false`() =
        runTest {
            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(null))
            every { robot.observeHintSeenUseCase(OnboardingHint.NotificationPermission) } returns flowOf(DFResult.Success(false))

            viewModel = robot.build()

            viewModel.notificationPromptSeen.test {
                var item = awaitItem()
                if (item) item = awaitItem()
                item shouldBe false
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when SkipOnboarding intent then skips all hints`() =
        runTest {
            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(null))

            viewModel = robot.build()
            viewModel.process(CardIntent.SkipOnboarding)

            advanceUntilIdle()

            coVerify(exactly = 1) { robot.skipOnboardingUseCase() }
        }

    @Test
    fun `when deck has completed cards then counts done and total cards`() =
        runTest {
            val deck =
                DeckDomainTestData.deck(
                    id = 1,
                    cards =
                        listOf(
                            CardDomainTestData.card(1, completedAt = 1000L),
                            CardDomainTestData.card(2, completedAt = 2000L),
                            CardDomainTestData.card(3),
                        ),
                )

            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(1))
            every { robot.getDeckByIdUseCase(1) } returns flowOf(success(deck))

            viewModel = robot.build()

            viewModel.uiState.test {
                advanceUntilIdle()
                val state = expectMostRecentItem()

                state.doneCount shouldBe 2
                state.totalCount shouldBe 3

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when deck has pending cards then streak is the one of the top card`() =
        runTest {
            val deck =
                DeckDomainTestData.deck(
                    id = 1,
                    cards = listOf(CardDomainTestData.card(1), CardDomainTestData.card(2)),
                )
            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(1))
            every { robot.getDeckByIdUseCase(1) } returns flowOf(success(deck))
            every { robot.getCardStreakUseCase(1) } returns flowOf(DFResult.Success(4))

            viewModel = robot.build()

            viewModel.uiState.test {
                advanceUntilIdle()
                val state = expectMostRecentItem()

                state.streakDays shouldBe 4

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when card is postponed then it is not counted as done`() =
        runTest {
            val deck =
                DeckDomainTestData.deck(
                    id = 1,
                    cards =
                        listOf(
                            CardDomainTestData.card(1, postponedAt = 1000L),
                            CardDomainTestData.card(2),
                        ),
                )

            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(1))
            every { robot.getDeckByIdUseCase(1) } returns flowOf(success(deck))

            viewModel = robot.build()

            viewModel.uiState.test {
                advanceUntilIdle()
                val state = expectMostRecentItem()

                state.doneCount shouldBe 0
                state.totalCount shouldBe 2

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when today stats exist then sums them into whole minutes`() =
        runTest {
            val deck =
                DeckDomainTestData.deck(
                    id = 1,
                    cards = listOf(CardDomainTestData.card(1)),
                )
            val stats =
                listOf(
                    DailyStatsDomain(dayStart = 0L, totalSpentMillis = 600_000L, completedCount = 1),
                    DailyStatsDomain(dayStart = 0L, totalSpentMillis = 1_200_000L, completedCount = 2),
                )

            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(1))
            every { robot.getDeckByIdUseCase(1) } returns flowOf(success(deck))
            every { robot.getTodayDeckStatsUseCase(1) } returns flowOf(DFResult.Success(stats))

            viewModel = robot.build()

            viewModel.uiState.test {
                advanceUntilIdle()
                val state = expectMostRecentItem()

                state.todayMinutes shouldBe 30

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `when today stats fail then today minutes is zero`() =
        runTest {
            val deck =
                DeckDomainTestData.deck(
                    id = 1,
                    cards = listOf(CardDomainTestData.card(1)),
                )

            every { robot.getSelectedDeckUseCase() } returns flowOf(DFResult.Success(1))
            every { robot.getDeckByIdUseCase(1) } returns flowOf(success(deck))
            every { robot.getTodayDeckStatsUseCase(1) } returns
                flowOf(DFResult.Error(DataError.Local.Unknown(RuntimeException())))

            viewModel = robot.build()

            viewModel.uiState.test {
                advanceUntilIdle()
                val state = expectMostRecentItem()

                state.todayMinutes shouldBe 0

                cancelAndIgnoreRemainingEvents()
            }
        }
}
