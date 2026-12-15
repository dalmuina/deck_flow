package com.dalmuina.feature.deck.presentation.deckCreator

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dalmuina.core.design_system.component.dialog.DFDialogConfirm
import com.dalmuina.core.design_system.component.infoState.DFLoadingCircular
import com.dalmuina.core.design_system.component.input.DFTextFieldOutlined
import com.dalmuina.core.design_system.preview.DFPreview
import com.dalmuina.core.design_system.theme.DeckFlowTheme
import com.dalmuina.core.design_system.tokens.Spacing
import com.dalmuina.domain.model.MAX_NAME_LENGTH
import com.dalmuina.feature.deck.R
import com.dalmuina.feature.deck.component.CardSlot
import com.dalmuina.feature.deck.component.SwipeToDelete
import com.dalmuina.feature.deck.model.CardUi
import kotlinx.coroutines.flow.collect
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val ScreenHorizontalPadding = 24.dp
private val ListSpacing = 10.dp
private val ListBottomPaddingEdit = 96.dp
private val ListBottomPaddingCreate = 160.dp
private val SavePillHeight = 48.dp
private val SavePillShape = RoundedCornerShape(24.dp)
private val EmptyIconCircleSize = 72.dp

@Composable
fun DeckCreatorRoute(
    mode: DeckCreatorMode,
    viewModel: DeckCreatorViewModel = koinViewModel(parameters = { parametersOf(mode) }),
    createdCardId: Int?,
    onCreatedCardConsumed: () -> Unit,
    onEditCard: (Int) -> Unit,
    onDeckSaved: () -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var closing by remember { mutableStateOf(false) }

    LaunchedEffect(createdCardId) {
        createdCardId?.let { cardId ->
            viewModel.process(DeckCreatorIntent.CardCreated(cardId))
            onCreatedCardConsumed()
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                DeckCreatorEvent.DeckSaved -> {
                    if (!closing) {
                        closing = true
                        onDeckSaved()
                    }
                }
            }
        }
    }
    AnimatedContent(targetState = state.loading) { loading ->
        if (loading) {
            DFLoadingCircular()
        } else {
            DeckCreatorScreen(
                items = state.deckCard,
                name = state.name,
                isCreateMode = mode is DeckCreatorMode.Create,
                canSave = state.canSave,
                onSelectedCard = { id -> viewModel.process(DeckCreatorIntent.SelectedCard(id)) },
                onNameChanged = { value -> viewModel.process(DeckCreatorIntent.NameChanged(value)) },
                onSaveDeck = { viewModel.process(DeckCreatorIntent.SaveDeck) },
                onEditCard = onEditCard,
                onDelete = { id -> viewModel.process(DeckCreatorIntent.RequestDeleteCard(id)) },
                onReorder = { from, to -> viewModel.process(DeckCreatorIntent.Reorder(from, to)) },
                onBack = onBack,
            )
        }
    }

    state.cardPendingDelete?.let { card ->
        DFDialogConfirm(
            title = stringResource(R.string.delete_card_dialog_title),
            message = stringResource(R.string.delete_dialog_message, card.name),
            onConfirm = { viewModel.process(DeckCreatorIntent.ConfirmDeleteCard) },
            onDismiss = { viewModel.process(DeckCreatorIntent.DismissDeleteDialog) },
        )
    }
}

/** Items above the cards in the list: header, name field and section header. */
private const val LEADING_ITEMS = 3
private const val EMPTY_STATE_HEIGHT_FRACTION = 0.6f

@Composable
fun DeckCreatorScreen(
    items: List<CardUi>,
    name: String,
    isCreateMode: Boolean,
    canSave: Boolean,
    onSelectedCard: (Int) -> Unit,
    onNameChanged: (String) -> Unit,
    onSaveDeck: () -> Unit,
    onEditCard: (Int) -> Unit,
    onDelete: (Int) -> Unit,
    onReorder: (from: Int, to: Int) -> Unit,
    onBack: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
    ) {
        val selectedCount = items.count { it.isSelected }
        val lazyListState = rememberLazyListState()
        val reorderState =
            rememberReorderableLazyListState(lazyListState) { from, to ->
                val clampedTo = (to.index - LEADING_ITEMS).coerceIn(0, selectedCount - 1)
                onReorder(from.index - LEADING_ITEMS, clampedTo)
            }

        // Header, name field and section header scroll with the list so a long name or a short screen
        // never squeezes the cards or clips the empty state.
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = lazyListState,
            verticalArrangement = Arrangement.spacedBy(ListSpacing),
            contentPadding =
                PaddingValues(
                    bottom = if (isCreateMode) ListBottomPaddingCreate else ListBottomPaddingEdit,
                ),
        ) {
            item(key = "header") {
                DeckCreatorHeader(isCreateMode = isCreateMode, onBack = onBack)
            }
            item(key = "name") {
                DFTextFieldOutlined(
                    modifier = Modifier.padding(start = ScreenHorizontalPadding, top = 18.dp, end = ScreenHorizontalPadding),
                    name = name,
                    label = stringResource(R.string.deck_name_label),
                    placeholder = stringResource(R.string.deck_input_name_hint),
                    onNameChanged = onNameChanged,
                    maxLength = MAX_NAME_LENGTH,
                )
            }
            if (items.isEmpty()) {
                item(key = "empty") {
                    NoCardsYet(modifier = Modifier.fillParentMaxHeight(EMPTY_STATE_HEIGHT_FRACTION))
                }
            } else {
                item(key = "section") { CardsSectionHeader() }
                itemsIndexed(
                    items = items,
                    key = { _, card -> card.id },
                ) { index, card ->
                    ReorderableItem(reorderState, key = card.id) {
                        Box(
                            modifier =
                                Modifier
                                    .padding(horizontal = ScreenHorizontalPadding)
                                    .animateItem(placementSpec = tween(350)),
                        ) {
                            SwipeToDelete(
                                id = card.id,
                                onDelete = onDelete,
                                shape = MaterialTheme.shapes.medium,
                            ) {
                                val actions =
                                    cardAccessibilityActions(
                                        card = card,
                                        index = index,
                                        selectedCount = selectedCount,
                                        onDelete = onDelete,
                                        onReorder = onReorder,
                                    )
                                CardSlot(
                                    modifier = Modifier.semantics { customActions = actions },
                                    card = card,
                                    position = index + 1,
                                    dragHandleModifier = if (card.isSelected) Modifier.draggableHandle() else Modifier,
                                    onEditCard = onEditCard,
                                    onCheckedChanged = { id -> onSelectedCard(id) },
                                )
                            }
                        }
                    }
                }
            }
        }
        if (isCreateMode) {
            SaveDeckPill(
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = Spacing.l, bottom = Spacing.xxl + Spacing.l),
                enabled = canSave,
                onClick = onSaveDeck,
            )
        }
    }
}

@Composable
private fun DeckCreatorHeader(
    isCreateMode: Boolean,
    onBack: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = Spacing.l, end = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.back_to_decks),
            )
        }
        Text(
            text = stringResource(if (isCreateMode) R.string.create_deck else R.string.update_deck),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun CardsSectionHeader() {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = ScreenHorizontalPadding, top = 22.dp, end = ScreenHorizontalPadding, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.cards_section).uppercase(),
            style =
                MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.drag_to_reorder),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun NoCardsYet(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = ScreenHorizontalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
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
                imageVector = Icons.Filled.Timer,
                contentDescription = null,
                modifier = Modifier.size(30.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(modifier = Modifier.height(Spacing.l))
        Text(
            text = stringResource(R.string.no_cards_yet),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * TalkBack alternatives to the swipe-to-delete and drag-to-reorder gestures. Only cards in the routine
 * (the first [selectedCount] rows) can move, and only within that range.
 */
@Composable
private fun cardAccessibilityActions(
    card: CardUi,
    index: Int,
    selectedCount: Int,
    onDelete: (Int) -> Unit,
    onReorder: (from: Int, to: Int) -> Unit,
): List<CustomAccessibilityAction> {
    val deleteLabel = stringResource(R.string.delete_card_dialog_title)
    val moveUpLabel = stringResource(R.string.move_card_up)
    val moveDownLabel = stringResource(R.string.move_card_down)
    return buildList {
        if (card.isSelected && index > 0) {
            add(
                CustomAccessibilityAction(moveUpLabel) {
                    onReorder(index, index - 1)
                    true
                },
            )
        }
        if (card.isSelected && index < selectedCount - 1) {
            add(
                CustomAccessibilityAction(moveDownLabel) {
                    onReorder(index, index + 1)
                    true
                },
            )
        }
        add(
            CustomAccessibilityAction(deleteLabel) {
                onDelete(card.id)
                true
            },
        )
    }
}

@Composable
private fun SaveDeckPill(
    modifier: Modifier = Modifier,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = SavePillHeight).semantics { role = Role.Button },
        shape = SavePillShape,
        color = scheme.surface,
        border =
            BorderStroke(
                width = 1.5.dp,
                color = if (enabled) scheme.primary else scheme.outline,
            ),
    ) {
        Box(
            modifier = Modifier.heightIn(min = SavePillHeight).padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.save_deck),
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) scheme.primary else scheme.onSurfaceVariant,
            )
        }
    }
}

@DFPreview
@Composable
fun DeckCreatorScreenCreatePreview() {
    DeckFlowTheme {
        DeckCreatorScreen(
            items =
                listOf(
                    CardUi(
                        id = 0,
                        name = "Stretch",
                        duration = 0L.hours + 15L.minutes + 0L.seconds,
                        true,
                        order = 0,
                    ),
                    CardUi(
                        id = 1,
                        name = "Read",
                        duration = 0L.hours + 15L.minutes + 0L.seconds,
                        true,
                        order = 1,
                    ),
                    CardUi(
                        id = 2,
                        name = "Journal",
                        duration = 2L.hours + 20L.minutes + 0L.seconds,
                        false,
                    ),
                ),
            name = "Morning routine",
            isCreateMode = true,
            canSave = true,
            onSelectedCard = {},
            onNameChanged = {},
            onSaveDeck = {},
            onEditCard = {},
            onDelete = {},
            onReorder = { _, _ -> },
            onBack = {},
        )
    }
}

@DFPreview
@Composable
fun DeckCreatorScreenEditPreview() {
    DeckFlowTheme {
        DeckCreatorScreen(
            items =
                listOf(
                    CardUi(
                        id = 0,
                        name = "Stretch",
                        duration = 0L.hours + 15L.minutes + 0L.seconds,
                        true,
                        order = 0,
                    ),
                    CardUi(
                        id = 1,
                        name = "Read",
                        duration = 0L.hours + 15L.minutes + 0L.seconds,
                        false,
                    ),
                ),
            name = "Morning routine",
            isCreateMode = false,
            canSave = true,
            onSelectedCard = {},
            onNameChanged = {},
            onSaveDeck = {},
            onEditCard = {},
            onDelete = {},
            onReorder = { _, _ -> },
            onBack = {},
        )
    }
}

@DFPreview
@Composable
fun DeckCreatorScreenEmptyPreview() {
    DeckFlowTheme {
        DeckCreatorScreen(
            items = emptyList(),
            name = "",
            isCreateMode = true,
            canSave = false,
            onSelectedCard = {},
            onNameChanged = {},
            onSaveDeck = {},
            onEditCard = {},
            onDelete = {},
            onReorder = { _, _ -> },
            onBack = {},
        )
    }
}

@DFPreview
@Composable
fun DeckCreatorScreenLongNamePreview() {
    DeckFlowTheme {
        DeckCreatorScreen(
            items =
                listOf(
                    CardUi(
                        id = 0,
                        name = "Read two chapters of a very long book title before going to sleep",
                        duration = 0L.hours + 15L.minutes + 0L.seconds,
                        true,
                        order = 0,
                    ),
                ),
            name = "Evening",
            isCreateMode = false,
            canSave = true,
            onSelectedCard = {},
            onNameChanged = {},
            onSaveDeck = {},
            onEditCard = {},
            onDelete = {},
            onReorder = { _, _ -> },
            onBack = {},
        )
    }
}
