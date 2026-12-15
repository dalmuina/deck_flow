package com.dalmuina.feature.deck.presentation.cardCreator

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dalmuina.core.design_system.component.button.DFButton
import com.dalmuina.core.design_system.component.infoState.DFLoadingCircular
import com.dalmuina.core.design_system.component.input.DFTextFieldOutlined
import com.dalmuina.core.design_system.preview.DFPreview
import com.dalmuina.core.design_system.theme.DeckFlowTheme
import com.dalmuina.core.design_system.tokens.Spacing
import com.dalmuina.domain.model.MAX_CARD_DESCRIPTION_LENGTH
import com.dalmuina.domain.model.MAX_NAME_LENGTH
import com.dalmuina.feature.deck.R
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

private val ContentTopPadding = 26.dp
private val ContentHorizontalPadding = 24.dp
private val ContentBottomPadding = 20.dp
private val ButtonMinHeight = 46.dp

/**
 * Content of the card dialog. The window itself comes from `DialogSceneStrategy` in `:app`, so this composable
 * must not open its own `Dialog`. Closing paths: outside tap and system back pop the entry through the
 * navigator; Cancel and a successful save go through the ViewModel and then pop once.
 */
@Composable
fun CardCreatorDialogNavRoute(
    mode: CardCreatorMode,
    viewModel: CardCreatorViewModel = koinViewModel(parameters = { parametersOf(mode) }),
    onCardSaved: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var closing by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is CardCreatorEvent.CloseScreen -> {
                    if (!closing) {
                        closing = true
                        // Only a newly created card joins the deck; editing one must not re-add it.
                        if (mode is CardCreatorMode.Create && event.cardId != null) onCardSaved(event.cardId)
                        onDismiss()
                    }
                }
            }
        }
    }

    CardCreatorDialog(
        loading = state.loading,
        processing = state.processing,
        isEdit = mode is CardCreatorMode.Edit,
        activity = state.name,
        description = state.description,
        onNameChanged = { value -> viewModel.process(CardCreatorIntent.NameChanged(value)) },
        onDescriptionChanged = { value -> viewModel.process(CardCreatorIntent.DescriptionChanged(value)) },
        onSaved = {
            if (!closing) {
                viewModel.process(CardCreatorIntent.SaveActivity)
            }
        },
        onCancel = {
            if (!closing) {
                viewModel.process(CardCreatorIntent.Cancel)
            }
        },
    )
}

@Composable
fun CardCreatorDialog(
    loading: Boolean,
    processing: Boolean,
    isEdit: Boolean,
    activity: String,
    description: String,
    onNameChanged: (String) -> Unit,
    onDescriptionChanged: (String) -> Unit,
    onSaved: () -> Unit,
    onCancel: () -> Unit,
) {
    // safeDrawingPadding keeps the dialog clear of the keyboard, system bars and cutouts; the content scrolls when it does not fit.
    Surface(
        modifier = Modifier.fillMaxWidth().safeDrawingPadding(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        AnimatedContent(targetState = loading) { loading ->
            if (loading) {
                Box(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    DFLoadingCircular()
                }
            } else {
                CardCreatorContent(
                    processing = processing,
                    isEdit = isEdit,
                    activity = activity,
                    description = description,
                    onNameChanged = onNameChanged,
                    onDescriptionChanged = onDescriptionChanged,
                    onSaved = onSaved,
                    onCancel = onCancel,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
fun CardCreatorContent(
    processing: Boolean,
    activity: String,
    description: String,
    onNameChanged: (String) -> Unit,
    onDescriptionChanged: (String) -> Unit,
    onSaved: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    isEdit: Boolean = false,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(
                    start = ContentHorizontalPadding,
                    top = ContentTopPadding,
                    end = ContentHorizontalPadding,
                    bottom = ContentBottomPadding,
                ),
        verticalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        Text(
            text = stringResource(if (isEdit) R.string.update_card else R.string.create_card),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        DFTextFieldOutlined(
            name = activity,
            onNameChanged = onNameChanged,
            focusRequester = focusRequester,
            label = stringResource(R.string.card_input_name_label),
            placeholder = stringResource(R.string.card_input_name_hint),
            containerColor = MaterialTheme.colorScheme.background,
            maxLength = MAX_NAME_LENGTH,
        )
        DFTextFieldOutlined(
            name = description,
            onNameChanged = onDescriptionChanged,
            label = stringResource(R.string.card_input_description_label),
            placeholder = stringResource(R.string.card_input_description_hint),
            containerColor = MaterialTheme.colorScheme.background,
            maxLength = MAX_CARD_DESCRIPTION_LENGTH,
            maxLines = 4,
        )
        Text(
            text = stringResource(R.string.card_timer_note),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onCancel,
                enabled = !processing,
                modifier = Modifier.heightIn(min = ButtonMinHeight),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            ) {
                Text(text = stringResource(R.string.cancel_button))
            }
            Spacer(modifier = Modifier.width(Spacing.s))
            DFButton(
                modifier = Modifier.heightIn(min = ButtonMinHeight),
                isLoading = processing,
                text = { Text(text = stringResource(if (isEdit) R.string.save_card else R.string.add_card)) },
                isEnable = activity.isNotEmpty() && !processing,
                onClick = onSaved,
            )
        }
    }
}

@DFPreview
@Composable
fun CardCreatorWithDescriptionPreview() {
    DeckFlowTheme {
        CardCreatorContent(
            processing = false,
            activity = "Fitness",
            description = "Morning routine",
            onNameChanged = {},
            onDescriptionChanged = {},
            onCancel = {},
            onSaved = {},
        )
    }
}

@DFPreview
@Composable
fun CardCreatorButtonEnabledPreview() {
    DeckFlowTheme {
        CardCreatorContent(
            processing = true,
            activity = "Fitness",
            description = "",
            onNameChanged = {},
            onDescriptionChanged = {},
            onCancel = {},
            onSaved = {},
        )
    }
}

@DFPreview
@Composable
fun CardCreatorNoTitlePreview() {
    DeckFlowTheme {
        CardCreatorContent(
            processing = false,
            activity = "",
            description = "Some description",
            onNameChanged = {},
            onDescriptionChanged = {},
            onCancel = {},
            onSaved = {},
        )
    }
}

@DFPreview
@Composable
fun CardCreatorEditPreview() {
    DeckFlowTheme {
        CardCreatorContent(
            processing = false,
            isEdit = true,
            activity = "Reading",
            description = "20 pages of a book",
            onNameChanged = {},
            onDescriptionChanged = {},
            onCancel = {},
            onSaved = {},
        )
    }
}
