package com.dalmuina.deckflow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.dalmuina.core.design_system.theme.DeckFlowTheme
import com.dalmuina.deckflow.navigation.NavigationRoute
import com.dalmuina.feature.card.presentation.timer.TimerVisibilityObserver
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {
    private val timerVisibilityObserver: TimerVisibilityObserver by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycle.addObserver(timerVisibilityObserver)

        setContent {
            DeckFlowTheme {
                NavigationRoute()
            }
        }
    }
}
