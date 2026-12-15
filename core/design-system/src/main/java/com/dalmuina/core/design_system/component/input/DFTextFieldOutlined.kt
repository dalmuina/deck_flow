package com.dalmuina.core.design_system.component.input

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dalmuina.core.design_system.preview.DFPreview
import com.dalmuina.core.design_system.theme.DeckFlowTheme
import com.dalmuina.core.design_system.tokens.Spacing

private val FieldShape = RoundedCornerShape(16.dp)
private val FieldMinHeight = 54.dp

/**
 * Outlined text field with a visible [label] above it. The label is drawn inside the field's decoration
 * box, so TalkBack reads it together with the typed text. Heights are minimums: multi-line fields grow with their text.
 */
@Composable
fun DFTextFieldOutlined(
    modifier: Modifier = Modifier,
    name: String,
    onNameChanged: (String) -> Unit,
    focusRequester: FocusRequester? = null,
    label: String? = null,
    placeholder: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    maxLength: Int? = null,
    maxLines: Int = Int.MAX_VALUE,
) {
    var textFieldValue by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(
            TextFieldValue(
                text = name,
                selection = TextRange(name.length),
            ),
        )
    }

    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    // While focused, the typed text is the source of truth: `name` comes back from the ViewModel with a delay,
    // so a stale echo would overwrite newer keystrokes.
    LaunchedEffect(name, focused) {
        if (!focused && textFieldValue.text != name) {
            textFieldValue =
                textFieldValue.copy(
                    text = name,
                    selection = TextRange(name.length),
                )
        }
    }

    val colorScheme = MaterialTheme.colorScheme

    BasicTextField(
        value = textFieldValue,
        onValueChange = {
            // Text saved before the limit existed may be longer: it can always be shortened.
            if (maxLength == null || it.text.length <= maxLength || it.text.length < textFieldValue.text.length) {
                textFieldValue = it
                onNameChanged(it.text)
            }
        },
        modifier =
            modifier
                .fillMaxWidth()
                .then(
                    if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier,
                ),
        textStyle =
            MaterialTheme.typography.bodyLarge.copy(
                fontSize = 17.sp,
                color = colorScheme.onSurface,
            ),
        cursorBrush = SolidColor(colorScheme.primary),
        keyboardOptions =
            KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Done,
                capitalization = KeyboardCapitalization.Sentences,
            ),
        maxLines = maxLines,
        interactionSource = interactionSource,
        decorationBox = { innerTextField ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                if (label != null) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                        color = colorScheme.onSurfaceVariant,
                    )
                }
                // The box carries the background, border, minimum height and padding, so the whole field
                // (including the side strips) is part of the text field and tappable. Single-line text
                // centres in the box; a multi-line field grows with its text.
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = FieldMinHeight)
                            .background(containerColor, FieldShape)
                            .border(
                                width = 1.5.dp,
                                color = if (focused) colorScheme.primary else colorScheme.outline,
                                shape = FieldShape,
                            ).padding(horizontal = Spacing.l, vertical = 14.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (textFieldValue.text.isEmpty() && placeholder != null) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp),
                            color = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        )
                    }
                    innerTextField()
                }
            }
        },
    )
}

@DFPreview
@Composable
fun DFTextFieldOutlinedPreview() {
    DeckFlowTheme {
        DFTextFieldOutlined(
            name = "",
            focusRequester = null,
            onNameChanged = {},
            label = "Deck name",
            placeholder = "e.g. Morning routine",
        )
    }
}
