package com.dalmuina.feature.card.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dalmuina.core.design_system.preview.DFPreview
import com.dalmuina.core.design_system.theme.DeckFlowTheme
import com.dalmuina.core.design_system.tokens.Spacing
import com.dalmuina.feature.card.R

private val PillHeight = 30.dp
private val FlameSize = 14.dp

@Composable
fun DFStreakBadge(
    modifier: Modifier = Modifier,
    streakDays: Int,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val text =
        if (streakDays > 0) {
            pluralStringResource(R.plurals.streak_days, streakDays, streakDays)
        } else {
            stringResource(R.string.streak_none)
        }

    Row(
        modifier =
            modifier
                .height(PillHeight)
                .clip(RoundedCornerShape(percent = 50))
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.LocalFireDepartment,
            contentDescription = null,
            tint = muted,
            modifier = Modifier.size(FlameSize),
        )
        Spacer(modifier = Modifier.width(Spacing.xs))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = muted,
        )
    }
}

@DFPreview
@Composable
fun DFStreakBadgeActivePreview() {
    DeckFlowTheme {
        DFStreakBadge(streakDays = 7)
    }
}

@DFPreview
@Composable
fun DFStreakBadgeNonePreview() {
    DeckFlowTheme {
        DFStreakBadge(streakDays = 0)
    }
}
