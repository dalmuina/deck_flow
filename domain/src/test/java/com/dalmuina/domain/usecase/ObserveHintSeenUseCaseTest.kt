package com.dalmuina.domain.usecase

import com.dalmuina.domain.OnboardingDataSource
import com.dalmuina.domain.model.DFResult
import com.dalmuina.domain.model.DataError
import com.dalmuina.domain.model.OnboardingHint
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ObserveHintSeenUseCaseTest {
    private val dataSource: OnboardingDataSource = mockk()

    @Test
    fun `invoke should emit true when hint has been seen`() =
        runTest {
            val expected = DFResult.Success(true)
            every { dataSource.isHintSeen(OnboardingHint.CreateDeck) } returns flowOf(expected)

            val useCase = ObserveHintSeenUseCase(dataSource = dataSource)

            useCase(OnboardingHint.CreateDeck).first() shouldBe expected
        }

    @Test
    fun `invoke should emit false when hint has not been seen`() =
        runTest {
            val expected = DFResult.Success(false)
            every { dataSource.isHintSeen(OnboardingHint.SwipeCard) } returns flowOf(expected)

            val useCase = ObserveHintSeenUseCase(dataSource = dataSource)

            useCase(OnboardingHint.SwipeCard).first() shouldBe expected
        }

    @Test
    fun `invoke should emit error when data source fails`() =
        runTest {
            val expected = DFResult.Error(DataError.Preferences.Unknown(Throwable("read failed")))
            every { dataSource.isHintSeen(OnboardingHint.Welcome) } returns flowOf(expected)

            val useCase = ObserveHintSeenUseCase(dataSource = dataSource)

            useCase(OnboardingHint.Welcome).first() shouldBe expected
        }
}
