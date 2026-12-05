package com.dalmuina.deckflow

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.kotest.matchers.shouldBe
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import com.dalmuina.core.design_system.R as DesignSystemR
import com.dalmuina.core.presentation.R as PresentationR
import com.dalmuina.feature.card.R as CardR
import com.dalmuina.feature.deck.R as DeckR
import com.dalmuina.feature.stats.R as StatsR

private data class ExpectedTexts(
    val configPage: String,
    val navStats: String,
    val cancelButton: String,
    val errorNoInternet: String,
    val buttonStart: String,
    val saveDeck: String,
    val statsPreviousMonth: String,
)

private val expectedTexts =
    mapOf(
        "en" to
            ExpectedTexts(
                configPage = "Decks",
                navStats = "Stats",
                cancelButton = "Cancel",
                errorNoInternet = "No internet connection",
                buttonStart = "Start",
                saveDeck = "Save deck",
                statsPreviousMonth = "Previous month",
            ),
        "es" to
            ExpectedTexts(
                configPage = "Mazos",
                navStats = "Estadísticas",
                cancelButton = "Cancelar",
                errorNoInternet = "Sin conexión a internet",
                buttonStart = "Iniciar",
                saveDeck = "Guardar mazo",
                statsPreviousMonth = "Mes anterior",
            ),
        "fr" to
            ExpectedTexts(
                configPage = "Decks",
                navStats = "Statistiques",
                cancelButton = "Annuler",
                errorNoInternet = "Pas de connexion internet",
                buttonStart = "Démarrer",
                saveDeck = "Enregistrer le deck",
                statsPreviousMonth = "Mois précédent",
            ),
        "de" to
            ExpectedTexts(
                configPage = "Decks",
                navStats = "Statistiken",
                cancelButton = "Abbrechen",
                errorNoInternet = "Keine Internetverbindung",
                buttonStart = "Starten",
                saveDeck = "Deck speichern",
                statsPreviousMonth = "Vorheriger Monat",
            ),
    )

// A plain Application skips the app's Koin/Firebase init: this test only loads resources.
// SDK pinned to 36 so the test doesn't depend on Robolectric's support for targetSdk 37.
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class LocaleResourcesTest(
    private val qualifier: String,
    private val language: String,
) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun data(): List<Array<Any>> =
            listOf(
                arrayOf("en-rUS", "en"),
                arrayOf("en-rGB", "en"),
                arrayOf("en-rAU", "en"),
                arrayOf("fr", "fr"),
                arrayOf("fr-rCA", "fr"),
                arrayOf("de", "de"),
                arrayOf("de-rAT", "de"),
                arrayOf("es", "es"),
                arrayOf("es-rMX", "es"),
            )
    }

    @Test
    fun `resolves one string per module to the expected language`() {
        RuntimeEnvironment.setQualifiers(qualifier)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val texts = expectedTexts.getValue(language)

        context.getString(R.string.config_page) shouldBe texts.configPage
        context.getString(StatsR.string.stats_previous_month) shouldBe texts.statsPreviousMonth
        context.getString(DesignSystemR.string.cancel_button) shouldBe texts.cancelButton
        context.getString(PresentationR.string.error_no_internet) shouldBe texts.errorNoInternet
        context.getString(CardR.string.button_start) shouldBe texts.buttonStart
        context.getString(DeckR.string.save_deck) shouldBe texts.saveDeck
        context.getString(R.string.nav_stats) shouldBe texts.navStats
    }
}
