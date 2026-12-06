package com.dalmuina.feature.card.presentation.session

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dalmuina.core.design_system.component.input.DFInputTimer
import com.dalmuina.core.design_system.preview.DFPreview
import com.dalmuina.core.design_system.theme.DeckFlowTheme
import com.dalmuina.core.design_system.tokens.Spacing
import com.dalmuina.feature.card.R
import com.dalmuina.feature.card.model.CardCompletionPending
import kotlin.time.Duration.Companion.minutes

private val DialogHorizontalPadding = 24.dp
private val DialogScreenMargin = 24.dp
private val DialogMaxWidth = 480.dp
private val DialogTopPadding = 26.dp
private val DialogBottomPadding = 24.dp
private val SaveButtonHeight = 46.dp

@Composable
fun CardCompletionDialog(
    pending: CardCompletionPending,
    onTimeChanged: (String) -> Unit,
    onMoreTime: () -> Unit,
    onLessTime: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier =
                    Modifier.matchParentSize().clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
            Box(
                modifier = Modifier.fillMaxSize().imePadding().padding(horizontal = DialogScreenMargin),
                contentAlignment = Alignment.Center,
            ) {
                CardCompletionDialogContent(
                    pending = pending,
                    onTimeChanged = onTimeChanged,
                    onMoreTime = onMoreTime,
                    onLessTime = onLessTime,
                    onDismiss = onDismiss,
                    onConfirm = onConfirm,
                )
            }
        }
    }
}

@Composable
fun CardCompletionDialogContent(
    pending: CardCompletionPending,
    onTimeChanged: (String) -> Unit,
    onMoreTime: () -> Unit,
    onLessTime: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    Surface(
        modifier =
            Modifier
                .widthIn(max = DialogMaxWidth)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = DialogHorizontalPadding,
                        top = DialogTopPadding,
                        end = DialogHorizontalPadding,
                        bottom = DialogBottomPadding,
                    ),
        ) {
            Text(
                text = stringResource(R.string.completion_dialog_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = pending.cardName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(Spacing.l))
            DFInputTimer(
                value = pending.spentDuration,
                onValueChanged = onTimeChanged,
                onMoreTime = onMoreTime,
                onLessTime = onLessTime,
            )
            Spacer(modifier = Modifier.height(Spacing.l))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(R.string.cancel_button),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Spacer(modifier = Modifier.width(Spacing.s))
                Button(
                    onClick = onConfirm,
                    enabled = pending.spentDuration.inWholeMinutes > 0,
                    modifier = Modifier.height(SaveButtonHeight),
                    shape = RoundedCornerShape(percent = 50),
                ) {
                    Text(
                        text = stringResource(R.string.save_button),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@DFPreview
@Composable
fun CardCompletionDialogDefaultPreview() {
    DeckFlowTheme {
        CardCompletionDialogContent(
            pending =
                CardCompletionPending(
                    cardId = 1,
                    cardName = "Morning Run",
                    spentDuration = 30.minutes,
                ),
            onTimeChanged = {},
            onMoreTime = {},
            onLessTime = {},
            onDismiss = {},
            onConfirm = {},
        )
    }
}

@DFPreview
@Composable
fun CardCompletionDialogZeroPreview() {
    DeckFlowTheme {
        CardCompletionDialogContent(
            pending =
                CardCompletionPending(
                    cardId = 2,
                    cardName = "Deep Work Session",
                    spentDuration = 0.minutes,
                ),
            onTimeChanged = {},
            onMoreTime = {},
            onLessTime = {},
            onDismiss = {},
            onConfirm = {},
        )
    }
}
