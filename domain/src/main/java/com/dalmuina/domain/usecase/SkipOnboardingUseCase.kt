package com.dalmuina.domain.usecase

import com.dalmuina.domain.OnboardingDataSource
import com.dalmuina.domain.model.DataError
import com.dalmuina.domain.model.EmptyResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class SkipOnboardingUseCase(
    private val repository: OnboardingDataSource,
    private val dispatcher: CoroutineDispatcher,
) {
    suspend operator fun invoke(): EmptyResult<DataError> =
        withContext(dispatcher) {
            repository.markAllHintsSeen()
        }
}
