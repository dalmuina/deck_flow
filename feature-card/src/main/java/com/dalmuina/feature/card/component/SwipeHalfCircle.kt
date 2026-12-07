package com.dalmuina.feature.card.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dalmuina.core.design_system.preview.DFPreview
import com.dalmuina.core.design_system.theme.DeckFlowTheme
import com.dalmuina.feature.card.R

/** Diameter of the circle; its center sits exactly on the screen edge. */
private val CircleDiameter = 200.dp
private val HaloWidth = 14.dp
private val VisibleHalfWidth = 100.dp

/**
 * Feedback shown behind the card while it is dragged. [isDone] places it on the left edge
 * (completing), otherwise on the right edge (postponing). [progress] is read in the draw phase
 * so dragging does not recompose.
 */
@Composable
fun SwipeHalfCircle(
    modifier: Modifier = Modifier,
    isDone: Boolean,
    progress: () -> Float,
) {
    val colors = DeckFlowTheme.colors
    val fill = if (isDone) colors.vivid else colors.warmVivid
    val content = if (isDone) colors.onVivid else colors.onWarmVivid
    val halo = if (isDone) MaterialTheme.colorScheme.primaryContainer else colors.warmContainer

    Box(
        modifier =
            modifier
                .size(CircleDiameter)
                .graphicsLayer {
                    val p = progress()
                    alpha = p
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                    scaleX = 0.35f + 0.65f * p
                    scaleY = scaleX
                }.drawBehind {
                    drawCircle(
                        color = halo,
                        radius = size.minDimension / 2f + HaloWidth.toPx() * progress(),
                    )
                }.background(fill, CircleShape),
    ) {
        Box(
            modifier =
                Modifier
                    .align(if (isDone) Alignment.CenterEnd else Alignment.CenterStart)
                    .width(VisibleHalfWidth)
                    .fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = if (isDone) Icons.Default.Check else Icons.Default.Schedule,
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(if (isDone) DoneIconSize else LaterIconSize),
                )
                Spacer(modifier = Modifier.height(ContentSpacing))
                Text(
                    text = stringResource(if (isDone) R.string.done_label else R.string.later_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = content,
                )
            }
        }
    }
}

private val DoneIconSize = 34.dp
private val LaterIconSize = 32.dp
private val ContentSpacing = 6.dp

@DFPreview
@Composable
fun SwipeHalfCircleDonePreview() {
    DeckFlowTheme {
        Box(modifier = Modifier.size(width = 200.dp, height = 240.dp), contentAlignment = Alignment.CenterStart) {
            SwipeHalfCircle(isDone = true, progress = { 1f })
        }
    }
}

@DFPreview
@Composable
fun SwipeHalfCircleLaterPreview() {
    DeckFlowTheme {
        Box(modifier = Modifier.size(width = 200.dp, height = 240.dp), contentAlignment = Alignment.CenterEnd) {
            SwipeHalfCircle(isDone = false, progress = { 0.6f })
        }
    }
}
