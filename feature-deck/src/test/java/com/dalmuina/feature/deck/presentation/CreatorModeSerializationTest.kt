package com.dalmuina.feature.deck.presentation

import com.dalmuina.feature.deck.presentation.cardCreator.CardCreatorMode
import com.dalmuina.feature.deck.presentation.deckCreator.DeckCreatorMode
import io.kotest.matchers.shouldBe
import kotlinx.serialization.serializer
import org.junit.Test

/**
 * The modes travel inside navigation routes, which are serialized when the app goes to the background.
 * A missing serializer crashes the app on `onStop`.
 */
class CreatorModeSerializationTest {
    @Test
    fun `every deck creator mode has a generated serializer`() {
        serializer<DeckCreatorMode.Create>().descriptor.serialName shouldBe DeckCreatorMode.Create::class.qualifiedName
        serializer<DeckCreatorMode.Edit>().descriptor.serialName shouldBe DeckCreatorMode.Edit::class.qualifiedName
    }

    @Test
    fun `every card creator mode has a generated serializer`() {
        serializer<CardCreatorMode.Create>().descriptor.serialName shouldBe CardCreatorMode.Create::class.qualifiedName
        serializer<CardCreatorMode.Edit>().descriptor.serialName shouldBe CardCreatorMode.Edit::class.qualifiedName
    }
}
