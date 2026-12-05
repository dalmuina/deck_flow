package com.dalmuina.domain.usecase

import com.dalmuina.core.test.rules.MainDispatcherRule
import com.dalmuina.domain.OnboardingDataSource
import com.dalmuina.domain.model.DFResult
import com.dalmuina.domain.model.DataError
import com.dalmuina.domain.model.OnboardingHint
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MarkHintSeenUseCaseTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository: OnboardingDataSource = mockk()

    @Test
    fun `invoke should return success when repository marks hint as seen`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val useCase =
                MarkHintSeenUseCase(
                    repository = repository,
                    dispatcher = dispatcher,
                )

            val expected = DFResult.Success(Unit)

            coEvery { repository.markHintSeen(OnboardingHint.CreateDeck) } returns expected

            val result = useCase(OnboardingHint.CreateDeck)

            result shouldBe expected
            coVerify(exactly = 1) { repository.markHintSeen(OnboardingHint.CreateDeck) }
        }

    @Test
    fun `invoke should return error when repository fails marking hint as seen`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val useCase =
                MarkHintSeenUseCase(
                    repository = repository,
                    dispatcher = dispatcher,
                )

            val throwable = Throwable("write failed")
            val expected = DFResult.Error(DataError.Preferences.Unknown(throwable))

            coEvery { repository.markHintSeen(OnboardingHint.SwipeCard) } returns expected

            val result = useCase(OnboardingHint.SwipeCard)

            result shouldBe expected
            coVerify(exactly = 1) { repository.markHintSeen(OnboardingHint.SwipeCard) }
        }
}
