package com.dalmuina.feature.card.component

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dalmuina.core.design_system.preview.DFPreview
import com.dalmuina.core.design_system.theme.DeckFlowTheme
import com.dalmuina.core.design_system.tokens.Spacing
import com.dalmuina.feature.card.R

private val DESCRIPTION_MAX_HEIGHT = 240.dp
private val DialogScreenMargin = 24.dp
private val DialogMaxWidth = 480.dp
private val DialogTopPadding = 26.dp
private val DialogEndPadding = 24.dp
private val DialogBottomPadding = 24.dp
private val DialogStartPadding = 18.dp
private val CloseButtonHeight = 46.dp
private val CloseHorizontalPadding = 22.dp

@Composable
fun CardDescriptionDialog(
    title: String,
    description: String,
    onDismiss: () -> Unit,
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
            Surface(
                modifier =
                    Modifier
                        .padding(horizontal = DialogScreenMargin)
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
                        Modifier.padding(
                            start = DialogStartPadding,
                            top = DialogTopPadding,
                            end = DialogEndPadding,
                            bottom = DialogBottomPadding,
                        ),
                ) {
                    Text(
                        text = stringResource(R.string.card_activity_label).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(Spacing.xs))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(Spacing.m))
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(max = DESCRIPTION_MAX_HEIGHT)
                                .verticalScroll(rememberScrollState()),
                    )
                    Spacer(modifier = Modifier.height(Spacing.l))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Surface(
                            onClick = onDismiss,
                            modifier = Modifier.height(CloseButtonHeight),
                            shape = RoundedCornerShape(percent = 50),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary,
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = CloseHorizontalPadding),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.close_button),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@DFPreview
@Composable
fun CardDescriptionDialogPreview() {
    DeckFlowTheme {
        CardDescriptionDialog(
            title = "Reading",
            description = "Read chapter 3 of the book and take notes on the key ideas.",
            onDismiss = {},
        )
    }
}

@DFPreview
@Composable
fun CardDescriptionDialogLongTextPreview() {
    DeckFlowTheme {
        CardDescriptionDialog(
            title = "Reading with a very long activity name that wraps onto two lines",
            description = "Lorem ipsum dolor sit amet, consectetur adipiscing elit. ".repeat(12),
            onDismiss = {},
        )
    }
}
