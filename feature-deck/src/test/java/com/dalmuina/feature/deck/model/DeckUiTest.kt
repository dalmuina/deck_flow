package com.dalmuina.feature.deck.model

import com.dalmuina.core.test.data.CardDomainTestData
import com.dalmuina.core.test.data.DeckDomainTestData
import io.kotest.matchers.shouldBe
import org.junit.Test

class DeckUiTest {
    @Test
    fun `toUi keeps activity names in routine order and sums card durations in minutes`() {
        val deck =
            DeckDomainTestData.deck(
                id = 3,
                name = "Morning",
                cards =
                    listOf(
                        CardDomainTestData.card(id = 1, name = "Stretch", durationMillis = 15 * 60_000L),
                        CardDomainTestData.card(id = 2, name = "Read", durationMillis = 15 * 60_000L),
                        CardDomainTestData.card(id = 3, name = "Journal", durationMillis = 30 * 60_000L),
                    ),
            )

        deck.toUi() shouldBe
            DeckUi(
                id = 3,
                name = "Morning",
                cardCount = 3,
                isSelected = false,
                activityNames = listOf("Stretch", "Read", "Journal"),
                totalMinutes = 60,
            )
    }

    @Test
    fun `toUi maps a deck without cards to zero cards and zero minutes`() {
        DeckDomainTestData.deck(id = 1, name = "Empty").toUi() shouldBe
            DeckUi(
                id = 1,
                name = "Empty",
                cardCount = 0,
                isSelected = false,
                activityNames = emptyList(),
                totalMinutes = 0,
            )
    }
}
