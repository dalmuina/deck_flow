package com.dalmuina.core.design_system.component.tooltip

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.RichTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.dalmuina.core.design_system.R
import com.dalmuina.core.design_system.preview.DFPreview
import com.dalmuina.core.design_system.theme.DeckFlowTheme

/**
 * Persistent tooltip anchored above [content]. It is only composed while its hint must show,
 * so it is visible as soon as it enters the composition.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DFHintTooltip(
    title: String,
    body: String,
    onGotIt: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val state = rememberTooltipState(isPersistent = true)
    LaunchedEffect(Unit) { state.show() }
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        state = state,
        onDismissRequest = onGotIt,
        hasAction = true,
        modifier = modifier,
        tooltip = {
            RichTooltip(
                title = { Text(text = title) },
                action = {
                    Row {
                        TextButton(onClick = onSkip) {
                            Text(text = stringResource(R.string.hint_skip))
                        }
                        TextButton(onClick = onGotIt) {
                            Text(text = stringResource(R.string.hint_got_it))
                        }
                    }
                },
            ) {
                Text(text = body)
            }
        },
        content = content,
    )
}

@DFPreview
@Composable
fun DFHintTooltipPreview() {
    DeckFlowTheme {
        DFHintTooltip(
            title = "Create your first deck",
            body = "Start here: tap Create Deck and give your routine a name.",
            onGotIt = {},
            onSkip = {},
        ) {
            Text(text = "Create Deck")
        }
    }
}
