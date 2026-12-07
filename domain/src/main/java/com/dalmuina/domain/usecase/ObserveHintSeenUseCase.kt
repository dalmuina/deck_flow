package com.dalmuina.domain.usecase

import com.dalmuina.domain.OnboardingDataSource
import com.dalmuina.domain.model.OnboardingHint

class ObserveHintSeenUseCase(
    private val dataSource: OnboardingDataSource,
) {
    operator fun invoke(hint: OnboardingHint) = dataSource.isHintSeen(hint)
}
