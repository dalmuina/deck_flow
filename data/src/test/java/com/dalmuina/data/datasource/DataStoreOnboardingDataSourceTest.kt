package com.dalmuina.data.datasource

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.dalmuina.core.test.helpers.FakeCrashlyticsLogger
import com.dalmuina.domain.model.DFResult
import com.dalmuina.domain.model.OnboardingHint
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreOnboardingDataSourceTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun TestScope.dataSource() =
        DataStoreOnboardingDataSource(
            PreferenceDataStoreFactory.create(scope = backgroundScope) { tempFolder.newFile("onboarding.preferences_pb") },
            FakeCrashlyticsLogger(),
        )

    private suspend fun DataStoreOnboardingDataSource.seen(hint: OnboardingHint) = (isHintSeen(hint).first() as DFResult.Success).data

    @Test
    fun `when markAllHintsSeen then every tooltip is seen but the notification prompt is not`() =
        runTest {
            val dataSource = dataSource()

            dataSource.markAllHintsSeen()

            OnboardingHint.entries.filter { it != OnboardingHint.NotificationPermission }.forEach {
                dataSource.seen(it) shouldBe true
            }
            dataSource.seen(OnboardingHint.NotificationPermission) shouldBe false
        }

    @Test
    fun `when markHintSeen on the notification prompt then it is seen`() =
        runTest {
            val dataSource = dataSource()

            dataSource.markHintSeen(OnboardingHint.NotificationPermission)

            dataSource.seen(OnboardingHint.NotificationPermission) shouldBe true
        }
}
