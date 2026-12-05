package com.dalmuina.deckflow.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import com.dalmuina.core.design_system.component.button.DFButton
import com.dalmuina.core.design_system.preview.DFPreview
import com.dalmuina.core.design_system.theme.DeckFlowTheme
import com.dalmuina.core.design_system.tokens.Corner
import com.dalmuina.core.design_system.tokens.Spacing
import com.dalmuina.deckflow.R

@Composable
fun WelcomeDialog(
    onStart: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Dismissing outside or via back marks only the Welcome hint as seen, same as "Show me around".
    Dialog(onDismissRequest = onStart) {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(Corner.m),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Spacing.l),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.onboarding_welcome_title),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.padding(top = Spacing.m))
                Text(
                    text = stringResource(R.string.onboarding_welcome_body),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.padding(top = Spacing.xl))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    DFButton(
                        text = { Text(text = stringResource(R.string.onboarding_skip)) },
                        onClick = onSkip,
                    )
                    Spacer(modifier = Modifier.width(Spacing.l))
                    DFButton(
                        text = { Text(text = stringResource(R.string.onboarding_start)) },
                        onClick = onStart,
                    )
                }
            }
        }
    }
}

@DFPreview
@Composable
fun WelcomeDialogPreview() {
    DeckFlowTheme {
        WelcomeDialog(onStart = {}, onSkip = {})
    }
}
