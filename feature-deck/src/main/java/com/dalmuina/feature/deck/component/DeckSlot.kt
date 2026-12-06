package com.dalmuina.feature.deck.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dalmuina.core.design_system.preview.DFPreview
import com.dalmuina.core.design_system.theme.DeckFlowTheme
import com.dalmuina.core.design_system.tokens.Elevation
import com.dalmuina.core.design_system.tokens.Spacing
import com.dalmuina.feature.deck.R
import com.dalmuina.feature.deck.model.DeckUi

private val CardPadding = 22.dp
private val ChipHeight = 30.dp
private val ChipShape = RoundedCornerShape(15.dp)
private val StatusPillHeight = 36.dp
private val StatusPillShape = RoundedCornerShape(18.dp)

@Composable
fun DeckSlot(
    modifier: Modifier = Modifier,
    deck: DeckUi,
    onEdit: () -> Unit,
    onDeckSelected: (Int) -> Unit,
) {
    val colors = DeckFlowTheme.colors
    val shape = MaterialTheme.shapes.large

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .then(
                    if (deck.isSelected) {
                        Modifier
                            .shadow(elevation = Elevation.m, shape = shape)
                            .background(colors.card, shape)
                            .border(2.dp, colors.vivid, shape)
                    } else {
                        // Opaque, so a swipe background behind the card does not show through.
                        Modifier
                            .background(MaterialTheme.colorScheme.background, shape)
                            .border(1.5.dp, MaterialTheme.colorScheme.outline, shape)
                    },
                ).clip(shape)
                .clickable(onClickLabel = stringResource(R.string.deck_edit), onClick = onEdit)
                .padding(CardPadding),
        verticalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        DeckHeader(deck = deck, onDeckSelected = onDeckSelected)

        if (deck.activityNames.isNotEmpty()) {
            ActivityChips(names = deck.activityNames, active = deck.isSelected)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onEdit) {
                Text(text = stringResource(R.string.deck_edit))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.padding(start = Spacing.xs).size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun DeckHeader(
    deck: DeckUi,
    onDeckSelected: (Int) -> Unit,
) {
    val titleColor =
        if (deck.isSelected) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = deck.name,
                style = MaterialTheme.typography.headlineSmall,
                color = titleColor,
            )
            Text(
                text =
                    stringResource(
                        R.string.deck_meta,
                        pluralStringResource(R.plurals.cards_count, deck.cardCount, deck.cardCount),
                        deck.totalMinutes,
                    ),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        StatusPill(deckName = deck.name, active = deck.isSelected, onClick = { onDeckSelected(deck.id) })
    }
}

@Composable
private fun StatusPill(
    deckName: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val containerColor =
        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val contentColor =
        if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val interactionSource = remember { MutableInteractionSource() }
    val startLabel = if (active) null else stringResource(R.string.deck_start_for, deckName)

    // The touch target is 48dp while the pill itself is 36dp high. The tap always stops here, so it never reaches
    // the card and opens the editor. Active pills do nothing; only the Start pill shows press feedback.
    Box(
        modifier =
            Modifier
                .minimumInteractiveComponentSize()
                .then(if (startLabel != null) Modifier.semantics { contentDescription = startLabel } else Modifier)
                .selectable(
                    selected = active,
                    role = Role.RadioButton,
                    interactionSource = interactionSource,
                    indication = null,
                ) {
                    if (!active) onClick()
                },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier =
                Modifier
                    .heightIn(min = StatusPillHeight)
                    .clip(StatusPillShape)
                    .background(containerColor)
                    .then(
                        if (active) {
                            Modifier
                        } else {
                            Modifier
                                .indication(interactionSource, ripple())
                                .border(1.5.dp, MaterialTheme.colorScheme.outline, StatusPillShape)
                        },
                    ).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Icon(
                imageVector = if (active) Icons.Filled.Check else Icons.Filled.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = contentColor,
            )
            Text(
                text = stringResource(if (active) R.string.deck_active else R.string.deck_start),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                color = contentColor,
            )
        }
    }
}

@Composable
private fun ActivityChips(
    names: List<String>,
    active: Boolean,
) {
    val containerColor =
        if (active) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant
    val contentColor =
        if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        names.forEach { name ->
            Box(
                modifier =
                    Modifier
                        .heightIn(min = ChipHeight)
                        .clip(ChipShape)
                        .background(containerColor)
                        .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = name,
                    style =
                        MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@DFPreview
@Composable
fun DeckSlotActivePreview() {
    DeckFlowTheme {
        DeckSlot(
            deck =
                DeckUi(
                    id = 0,
                    name = "Morning routine",
                    cardCount = 3,
                    isSelected = true,
                    activityNames = listOf("Stretch", "Read", "Journal"),
                    totalMinutes = 45,
                ),
            onEdit = {},
            onDeckSelected = {},
        )
    }
}

@DFPreview
@Composable
fun DeckSlotInactivePreview() {
    DeckFlowTheme {
        DeckSlot(
            deck =
                DeckUi(
                    id = 1,
                    name = "Evening",
                    cardCount = 2,
                    isSelected = false,
                    activityNames = listOf("Tidy up", "Plan tomorrow"),
                    totalMinutes = 30,
                ),
            onEdit = {},
            onDeckSelected = {},
        )
    }
}

@DFPreview
@Composable
fun DeckSlotManyActivitiesPreview() {
    DeckFlowTheme {
        DeckSlot(
            deck =
                DeckUi(
                    id = 2,
                    name = "Full day",
                    cardCount = 6,
                    isSelected = false,
                    activityNames =
                        listOf(
                            "Stretch",
                            "Breakfast",
                            "Read a chapter of a very long book title",
                            "Walk",
                            "Study",
                            "Journal",
                        ),
                    totalMinutes = 90,
                ),
            onEdit = {},
            onDeckSelected = {},
        )
    }
}
