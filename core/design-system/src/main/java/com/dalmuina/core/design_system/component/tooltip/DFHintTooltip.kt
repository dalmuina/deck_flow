package com.dalmuina.core.design_system.component.tooltip

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.RichTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupPositionProvider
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
        positionProvider = rememberHintPositionProvider(),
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

/** Gap between the hint and its anchor, the same as Material 3's default tooltip spacing. */
private val HintAnchorSpacing = 4.dp

/**
 * Places the hint with [hintTooltipOffset]. The popup's own window size is not used: Popup passes the visible
 * display frame, which excludes the system bars, while the anchor is in window coordinates that include them.
 * The window size is therefore the root view's size, and the insets are subtracted once, from the same window.
 */
@Composable
private fun rememberHintPositionProvider(): PopupPositionProvider {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val rootView = LocalView.current.rootView
    val insets = WindowInsets.safeDrawing
    val topInset = insets.getTop(density)
    val bottomInset = insets.getBottom(density)
    val leftInset = insets.getLeft(density, layoutDirection)
    val rightInset = insets.getRight(density, layoutDirection)
    val spacing = with(density) { HintAnchorSpacing.roundToPx() }
    return remember(rootView, topInset, bottomInset, leftInset, rightInset, spacing) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset =
                hintTooltipOffset(
                    anchor = anchorBounds,
                    windowSize = IntSize(rootView.width, rootView.height),
                    popupSize = popupContentSize,
                    topInset = topInset,
                    bottomInset = bottomInset,
                    spacing = spacing,
                    leftInset = leftInset,
                    rightInset = rightInset,
                )
        }
    }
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
