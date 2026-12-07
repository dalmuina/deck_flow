package com.dalmuina.deckflow.navigation.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation3.runtime.NavKey
import com.dalmuina.core.design_system.preview.DFPreview
import com.dalmuina.core.design_system.theme.DeckFlowTheme
import com.dalmuina.core.design_system.tokens.Elevation
import com.dalmuina.core.design_system.tokens.Spacing
import com.dalmuina.deckflow.navigation.Route
import com.dalmuina.deckflow.navigation.TOP_LEVEL_DESTINATIONS

@Composable
fun DFNavigationBar(
    modifier: Modifier = Modifier,
    selectedKey: NavKey,
    onSelectedKey: (NavKey) -> Unit,
) {
    Surface(
        modifier =
            modifier
                .navigationBarsPadding()
                .padding(Spacing.l)
                .fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = Elevation.m,
    ) {
        NavigationBar(
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0),
        ) {
            TOP_LEVEL_DESTINATIONS.forEach { (topLevelDestination, data) ->
                val isSelected = selectedKey == topLevelDestination
                val label = stringResource(data.nameRes)
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onSelectedKey(topLevelDestination) },
                    icon = {
                        Icon(
                            imageVector = data.icon,
                            contentDescription = label,
                        )
                    },
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                        )
                    },
                    colors =
                        NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                )
            }
        }
    }
}

@DFPreview
@Composable
fun DFNavigationBarPreview() {
    DeckFlowTheme {
        DFNavigationBar(selectedKey = Route.Card) { }
    }
}
