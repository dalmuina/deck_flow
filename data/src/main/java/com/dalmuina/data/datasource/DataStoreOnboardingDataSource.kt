package com.dalmuina.data.datasource

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.dalmuina.core.data.helpers.CrashlyticsLogger
import com.dalmuina.core.data.helpers.safePreferencesCall
import com.dalmuina.domain.OnboardingDataSource
import com.dalmuina.domain.model.DFResult
import com.dalmuina.domain.model.DataError
import com.dalmuina.domain.model.EmptyResult
import com.dalmuina.domain.model.OnboardingHint
import com.dalmuina.domain.model.asEmptyResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class DataStoreOnboardingDataSource(
    private val dataStore: DataStore<Preferences>,
    private val logger: CrashlyticsLogger,
) : OnboardingDataSource {
    private fun keyOf(hint: OnboardingHint) = booleanPreferencesKey("onboarding_hint_${hint.name.lowercase()}")

    override fun isHintSeen(hint: OnboardingHint): Flow<DFResult<Boolean, DataError>> =
        dataStore.data
            .map<Preferences, DFResult<Boolean, DataError>> { prefs -> DFResult.Success(prefs[keyOf(hint)] ?: false) }
            .catch { emit(DFResult.Error(DataError.Preferences.Unknown(it))) }

    override suspend fun markHintSeen(hint: OnboardingHint): EmptyResult<DataError> =
        safePreferencesCall(logger) {
            dataStore.edit { prefs ->
                prefs[keyOf(hint)] = true
            }
        }.asEmptyResult()

    override suspend fun markAllHintsSeen(): EmptyResult<DataError> =
        safePreferencesCall(logger) {
            dataStore.edit { prefs ->
                // The permission prompt is not a tooltip: skipping the tutorial must not hide it.
                OnboardingHint.entries
                    .filter { it != OnboardingHint.NotificationPermission }
                    .forEach { hint -> prefs[keyOf(hint)] = true }
            }
        }.asEmptyResult()
}
