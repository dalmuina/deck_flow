package com.dalmuina.domain

import com.dalmuina.domain.model.DFResult
import com.dalmuina.domain.model.DataError
import com.dalmuina.domain.model.EmptyResult
import com.dalmuina.domain.model.OnboardingHint
import kotlinx.coroutines.flow.Flow

interface OnboardingDataSource {
    fun isHintSeen(hint: OnboardingHint): Flow<DFResult<Boolean, DataError>>

    suspend fun markHintSeen(hint: OnboardingHint): EmptyResult<DataError>

    suspend fun markAllHintsSeen(): EmptyResult<DataError>
}
