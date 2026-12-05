package com.dalmuina.domain.usecase

import com.dalmuina.domain.OnboardingDataSource
import com.dalmuina.domain.model.DataError
import com.dalmuina.domain.model.EmptyResult
import com.dalmuina.domain.model.OnboardingHint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class MarkHintSeenUseCase(
    private val repository: OnboardingDataSource,
    private val dispatcher: CoroutineDispatcher,
) {
    suspend operator fun invoke(hint: OnboardingHint): EmptyResult<DataError> =
        withContext(dispatcher) {
            repository.markHintSeen(hint)
        }
}
