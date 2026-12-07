package com.dalmuina.core.design_system.component.input

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dalmuina.core.design_system.R
import com.dalmuina.core.design_system.preview.DFPreview
import com.dalmuina.core.design_system.theme.DeckFlowTheme
import com.dalmuina.core.design_system.tokens.IconSize
import com.dalmuina.core.design_system.tokens.Spacing
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

private val PresetMinutes = listOf(5, 10, 15, 30)
private val StepButtonSize = 52.dp
private val FieldHeight = 60.dp
private val NumberFieldWidth = 72.dp
private val FieldCorner = 16.dp
private val FieldBorder = 1.5.dp
private val ChipHeight = 36.dp
private val StepperSpacing = 12.dp

/**
 * "Time in minutes" input: a stepper around a numeric field, plus preset chips.
 * Every change is reported as the raw minutes text through [onValueChanged].
 */
@Composable
fun DFInputTimer(
    modifier: Modifier = Modifier,
    value: Duration,
    onValueChanged: (String) -> Unit,
    onMoreTime: () -> Unit,
    onLessTime: () -> Unit,
) {
    val minutes = value.inWholeMinutes
    val externalText = if (value == Duration.ZERO) "" else minutes.toString()

    var text by rememberSaveable { mutableStateOf(externalText) }

    LaunchedEffect(externalText) {
        if (text != externalText) {
            text = externalText
        }
    }

    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val minutesDescription = pluralStringResource(R.plurals.minutes_count, minutes.toInt(), minutes.toInt())

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.minutes_time_label),
            style = MaterialTheme.typography.labelMedium,
            color = muted,
        )
        Spacer(modifier = Modifier.height(Spacing.s))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(StepperSpacing),
        ) {
            StepButton(
                icon = Icons.Default.Remove,
                contentDescription = stringResource(R.string.minutes_less_cd),
                enabled = minutes > 0,
                onClick = onLessTime,
            )
            Row(
                modifier =
                    Modifier
                        .weight(1f)
                        .height(FieldHeight)
                        .border(FieldBorder, primary, RoundedCornerShape(FieldCorner)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = { raw ->
                        val filtered = raw.filter(Char::isDigit)
                        text = filtered
                        onValueChanged(filtered)
                    },
                    modifier = Modifier.width(NumberFieldWidth).semantics { stateDescription = minutesDescription },
                    textStyle =
                        TextStyle(
                            color = onSurface,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                            textAlign = TextAlign.Center,
                        ),
                    singleLine = true,
                    cursorBrush = SolidColor(primary),
                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done,
                        ),
                )
                Spacer(modifier = Modifier.width(Spacing.xs))
                Text(
                    text = stringResource(R.string.minutes_unit),
                    style = MaterialTheme.typography.labelLarge,
                    color = muted,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            StepButton(
                icon = Icons.Default.Add,
                contentDescription = stringResource(R.string.minutes_more_cd),
                enabled = true,
                onClick = onMoreTime,
            )
        }
        Spacer(modifier = Modifier.height(Spacing.m))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            PresetMinutes.forEach { preset ->
                val selected = minutes == preset.toLong()
                Surface(
                    onClick = { onValueChanged(preset.toString()) },
                    modifier = Modifier.weight(1f).height(ChipHeight),
                    shape = RoundedCornerShape(percent = 50),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    contentColor = if (selected) primary else muted,
                    border = BorderStroke(1.dp, if (selected) primary else MaterialTheme.colorScheme.outline),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.s),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.minutes_chip, preset),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(StepButtonSize),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(StepButtonSize),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(IconSize.m),
            )
        }
    }
}

@DFPreview
@Composable
fun DFInputTimerPreview() {
    DeckFlowTheme {
        DFInputTimer(
            value = 30.minutes,
            onValueChanged = {},
            onMoreTime = {},
            onLessTime = {},
        )
    }
}
