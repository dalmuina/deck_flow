package com.dalmuina.feature.deck.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import com.dalmuina.feature.deck.model.CardUi
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val RowMinHeight = 72.dp
private val RowStartPadding = 10.dp
private val RowEndPadding = 8.dp
private val DragHandleWidth = 28.dp
private val DragHandleHeight = 48.dp
private val BadgeSize = 30.dp
private val CheckTouchSize = 48.dp
private val CheckBoxSize = 28.dp
private val CheckBoxShape = RoundedCornerShape(9.dp)
private val BorderWidth = 1.5.dp

/**
 * One row of the deck editor. [position] is the 1-based row number shown in the badge. Only [dragHandleModifier]
 * starts a drag; the rest of the row opens the card editor.
 */
@Composable
fun CardSlot(
    modifier: Modifier = Modifier,
    card: CardUi,
    position: Int,
    dragHandleModifier: Modifier = Modifier,
    onEditCard: (Int) -> Unit,
    onCheckedChanged: (Int) -> Unit,
) {
    val colors = DeckFlowTheme.colors
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    val inRoutine = card.isSelected

    // Both states are opaque so a swipe background behind the row never shows through.
    val surfaceModifier =
        if (inRoutine) {
            Modifier
                .shadow(elevation = Elevation.s, shape = shape)
                .background(colors.card, shape)
                .border(BorderWidth, colors.vivid, shape)
        } else {
            Modifier
                .background(scheme.surface, shape)
                .border(BorderWidth, colors.cardBorder, shape)
        }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = RowMinHeight)
                .then(surfaceModifier)
                .clip(shape)
                .clickable(
                    role = Role.Button,
                    onClickLabel = stringResource(R.string.update_card),
                    onClick = { onEditCard(card.id) },
                ).padding(start = RowStartPadding, end = RowEndPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = dragHandleModifier.width(DragHandleWidth).height(DragHandleHeight),
            contentAlignment = Alignment.Center,
        ) {
            if (inRoutine) {
                Icon(
                    imageVector = Icons.Default.DragHandle,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                )
            }
        }
        NumberBadge(position = position, inRoutine = inRoutine)
        Column(
            modifier = Modifier.weight(1f).padding(vertical = Spacing.m),
        ) {
            Text(
                text = card.name,
                style = MaterialTheme.typography.titleMedium,
                color = if (inRoutine) scheme.onSurface else scheme.onSurface.copy(alpha = 0.75f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle =
                if (inRoutine) {
                    card.description?.takeIf { it.isNotBlank() }
                } else {
                    stringResource(R.string.not_in_routine)
                }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 18.sp),
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        RoutineCheck(
            checked = inRoutine,
            label = stringResource(R.string.include_card_in_routine, card.name),
            onToggle = { onCheckedChanged(card.id) },
        )
    }
}

@Composable
private fun NumberBadge(
    position: Int,
    inRoutine: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier =
            Modifier
                .size(BadgeSize)
                .clip(CircleShape)
                .background(if (inRoutine) scheme.surface else scheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = position.toString(),
            style =
                MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                ),
            color = if (inRoutine) scheme.primary else scheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RoutineCheck(
    checked: Boolean,
    label: String,
    onToggle: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier =
            Modifier
                .size(CheckTouchSize)
                .semantics { contentDescription = label }
                .toggleable(
                    value = checked,
                    role = Role.Checkbox,
                    onValueChange = { onToggle() },
                ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(CheckBoxSize)
                    .clip(CheckBoxShape)
                    .background(if (checked) scheme.primary else scheme.surface)
                    .then(
                        if (checked) Modifier else Modifier.border(2.dp, scheme.onSurfaceVariant, CheckBoxShape),
                    ),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = scheme.onPrimary,
                )
            }
        }
    }
}

@DFPreview
@Composable
fun CardSlotActivePreview() {
    DeckFlowTheme {
        CardSlot(
            card =
                CardUi(
                    id = 0,
                    name = "Reading",
                    duration = 15L.minutes,
                    isSelected = true,
                    description = "Two chapters of the current novel, then write down a short summary of what happened",
                ),
            position = 1,
            onEditCard = {},
            onCheckedChanged = {},
        )
    }
}

@DFPreview
@Composable
fun CardSlotNoActivePreview() {
    DeckFlowTheme {
        CardSlot(
            card = CardUi(id = 0, name = "Reading", duration = 3L.hours + 25L.minutes + 0L.seconds, false),
            position = 2,
            onEditCard = {},
            onCheckedChanged = {},
        )
    }
}

@DFPreview
@Composable
fun CardSlotLongNamePreview() {
    DeckFlowTheme {
        CardSlot(
            card = CardUi(id = 0, name = "Read two chapters of a very long book title before going to sleep", duration = 15L.minutes, true),
            position = 3,
            onEditCard = {},
            onCheckedChanged = {},
        )
    }
}
