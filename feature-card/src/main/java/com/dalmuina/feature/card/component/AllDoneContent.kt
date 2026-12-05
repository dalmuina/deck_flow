package com.dalmuina.feature.card.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dalmuina.core.design_system.preview.DFPreview
import com.dalmuina.core.design_system.theme.DeckFlowTheme
import com.dalmuina.core.design_system.tokens.Spacing
import com.dalmuina.feature.card.R

private val BadgeSize = 96.dp
private val BadgeIconSize = 44.dp
private val TitleSpacing = 20.dp
private val StatsButtonHeight = 48.dp

/** Shown in the card area once every card of the deck has been completed. */
@Composable
fun AllDoneContent(
    modifier: Modifier = Modifier,
    doneCount: Int,
    todayMinutes: Int,
    onSeeStats: () -> Unit,
) {
    val activities = pluralStringResource(R.plurals.all_done_activities, doneCount, doneCount)
    val minutes = pluralStringResource(R.plurals.all_done_minutes, todayMinutes, todayMinutes)

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(BadgeSize)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(BadgeIconSize),
            )
        }
        Spacer(modifier = Modifier.height(TitleSpacing))
        Text(
            text = stringResource(R.string.all_done_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(Spacing.s))
        Text(
            text = stringResource(R.string.all_done_summary, activities, minutes),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(Spacing.xl))
        Button(
            onClick = onSeeStats,
            modifier = Modifier.height(StatsButtonHeight),
            shape = RoundedCornerShape(percent = 50),
        ) {
            Text(
                text = stringResource(R.string.see_stats_button),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@DFPreview
@Composable
fun AllDoneContentPreview() {
    DeckFlowTheme {
        AllDoneContent(
            doneCount = 4,
            todayMinutes = 62,
            onSeeStats = {},
        )
    }
}
