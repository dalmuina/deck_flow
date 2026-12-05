package com.dalmuina.feature.deck.model

import androidx.compose.runtime.Immutable
import com.dalmuina.domain.model.DeckDomain

private const val MILLIS_PER_MINUTE = 60_000L

@Immutable
data class DeckUi(
    val id: Int,
    val name: String,
    val cardCount: Int,
    val isSelected: Boolean,
    val activityNames: List<String>,
    val totalMinutes: Int,
)

fun DeckDomain.toUi(): DeckUi =
    DeckUi(
        id = id,
        name = name,
        cardCount = cards.size,
        isSelected = false,
        activityNames = cards.map { it.name },
        totalMinutes = (cards.sumOf { it.durationMillis } / MILLIS_PER_MINUTE).toInt(),
    )
