package com.dalmuina.feature.deck.presentation.deckSelector

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dalmuina.core.design_system.component.dialog.DFDialogConfirm
import com.dalmuina.core.design_system.component.infoState.DFLoadingCircular
import com.dalmuina.core.design_system.component.tooltip.DFHintTooltip
import com.dalmuina.core.design_system.preview.DFPreview
import com.dalmuina.core.design_system.theme.DeckFlowTheme
import com.dalmuina.core.design_system.tokens.IconSize
import com.dalmuina.core.design_system.tokens.Spacing
import com.dalmuina.feature.deck.R
import com.dalmuina.feature.deck.component.DeckSlot
import com.dalmuina.feature.deck.component.SwipeToDelete
import com.dalmuina.feature.deck.model.DeckUi
import org.koin.androidx.compose.koinViewModel

private val ListHorizontalPadding = 24.dp
private val ListTopPadding = 16.dp
private val ListBottomPadding = 96.dp
private val CardSpacing = 14.dp
private val EmptyIconCircleSize = 84.dp
private val EmptyBodyMaxWidth = 280.dp

@Composable
fun DeckSelectorRoute(
    viewModel: DeckSelectorViewModel = koinViewModel(),
    onEditDeck: (Int) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    AnimatedContent(targetState = state.loading) { loading ->

        if (loading) {
            DFLoadingCircular()
        } else {
            DeckSelectorScreen(
                items = state.deckList,
                onEditDeck = onEditDeck,
                onDelete = { id -> viewModel.process(DeckSelectorIntent.RequestDeleteDeck(id)) },
                onDeckSelected = { id -> viewModel.process(DeckSelectorIntent.SelectDeck(id)) },
                showActivateDeckHint = state.showActivateDeckHint,
                onDismissActivateDeckHint = { viewModel.process(DeckSelectorIntent.DismissActivateDeckHint) },
                onSkipOnboarding = { viewModel.process(DeckSelectorIntent.SkipOnboarding) },
            )
        }
    }

    state.deckPendingDelete?.let { deck ->
        DFDialogConfirm(
            title = stringResource(R.string.delete_deck_dialog_title),
            message = stringResource(R.string.delete_dialog_message, deck.name),
            onConfirm = { viewModel.process(DeckSelectorIntent.ConfirmDeleteDeck) },
            onDismiss = { viewModel.process(DeckSelectorIntent.DismissDeleteDialog) },
        )
    }
}

@Composable
fun DeckSelectorScreen(
    items: List<DeckUi>,
    onEditDeck: (Int) -> Unit,
    onDelete: (Int) -> Unit,
    onDeckSelected: (Int) -> Unit,
    showActivateDeckHint: Boolean = false,
    onDismissActivateDeckHint: () -> Unit = {},
    onSkipOnboarding: () -> Unit = {},
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(CardSpacing),
        contentPadding =
            PaddingValues(
                start = ListHorizontalPadding,
                top = ListTopPadding,
                end = ListHorizontalPadding,
                bottom = ListBottomPadding,
            ),
    ) {
        item(key = "header") {
            DecksHeader()
        }

        if (items.isEmpty()) {
            item(key = "empty") {
                NoDecks()
            }
        }

        itemsIndexed(
            items,
            key = { _, deck -> deck.id },
        ) { index, deck ->
            Box(
                modifier =
                    Modifier.animateItem(
                        placementSpec = tween(350),
                    ),
            ) {
                val deleteLabel = stringResource(R.string.delete_deck_dialog_title)
                val deleteAction =
                    CustomAccessibilityAction(deleteLabel) {
                        onDelete(deck.id)
                        true
                    }
                SwipeToDelete(
                    id = deck.id,
                    onDelete = onDelete,
                ) {
                    val slot: @Composable () -> Unit = {
                        DeckSlot(
                            modifier = Modifier.semantics { customActions = listOf(deleteAction) },
                            deck = deck,
                            onEdit = {
                                onEditDeck(deck.id)
                            },
                            onDeckSelected = { id ->
                                onDeckSelected(id)
                            },
                        )
                    }
                    if (index == 0 && showActivateDeckHint) {
                        DFHintTooltip(
                            title = stringResource(R.string.hint_activate_deck_title),
                            body = stringResource(R.string.hint_activate_deck_body),
                            onGotIt = onDismissActivateDeckHint,
                            onSkip = onSkipOnboarding,
                        ) {
                            slot()
                        }
                    } else {
                        slot()
                    }
                }
            }
        }
    }
}

@Composable
private fun DecksHeader() {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.decks_overline),
            style =
                MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.decks_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun NoDecks() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        Box(
            modifier =
                Modifier
                    .size(EmptyIconCircleSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Style,
                contentDescription = null,
                modifier = Modifier.size(IconSize.l),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            text = stringResource(R.string.decks_empty_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp, lineHeight = 30.sp),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.decks_empty_body),
            modifier = Modifier.widthIn(max = EmptyBodyMaxWidth),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@DFPreview
@Composable
fun DeckSelectorPreview() {
    DeckFlowTheme {
        DeckSelectorScreen(
            items =
                listOf(
                    DeckUi(
                        id = 0,
                        name = "Morning routine",
                        cardCount = 3,
                        isSelected = true,
                        activityNames = listOf("Stretch", "Read", "Journal"),
                        totalMinutes = 45,
                    ),
                    DeckUi(
                        id = 1,
                        name = "Evening",
                        cardCount = 2,
                        isSelected = false,
                        activityNames = listOf("Tidy up", "Plan tomorrow"),
                        totalMinutes = 30,
                    ),
                ),
            onEditDeck = {},
            onDelete = {},
            onDeckSelected = {},
        )
    }
}

@DFPreview
@Composable
fun DeckSelectorEmptyPreview() {
    DeckFlowTheme {
        DeckSelectorScreen(
            onEditDeck = {},
            onDelete = {},
            items = emptyList(),
            onDeckSelected = {},
        )
    }
}
