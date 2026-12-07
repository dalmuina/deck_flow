package com.dalmuina.deckflow.navigation

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.ui.NavDisplay
import com.dalmuina.core.design_system.animation.DFAnimations
import com.dalmuina.core.design_system.component.button.DFButtonFloating
import com.dalmuina.core.design_system.component.infoState.DFLoadingCircular
import com.dalmuina.core.design_system.component.tooltip.DFHintTooltip
import com.dalmuina.core.design_system.component.topbar.DFTopBar
import com.dalmuina.core.presentation.events.UiEvent
import com.dalmuina.core.presentation.events.UiEventDispatcher
import com.dalmuina.deckflow.R
import com.dalmuina.deckflow.navigation.component.DFNavigationBar
import com.dalmuina.deckflow.onboarding.WelcomeDialog
import com.dalmuina.domain.model.DFResult
import com.dalmuina.domain.model.OnboardingHint
import com.dalmuina.domain.usecase.GetSelectedDeckUseCase
import com.dalmuina.domain.usecase.MarkHintSeenUseCase
import com.dalmuina.domain.usecase.ObserveHintSeenUseCase
import com.dalmuina.domain.usecase.SkipOnboardingUseCase
import com.dalmuina.feature.card.presentation.session.CardRoute
import com.dalmuina.feature.deck.presentation.cardCreator.CardCreatorDialogNavRoute
import com.dalmuina.feature.deck.presentation.cardCreator.CardCreatorMode
import com.dalmuina.feature.deck.presentation.deckCreator.DeckCreatorMode
import com.dalmuina.feature.deck.presentation.deckCreator.DeckCreatorRoute
import com.dalmuina.feature.deck.presentation.deckSelector.DeckSelectorRoute
import com.dalmuina.feature.stats.presentation.StatsRoute
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
fun NavigationRoute(
    modifier: Modifier = Modifier,
    uiEventDispatcher: UiEventDispatcher = koinInject(),
    getSelectedDeckUseCase: GetSelectedDeckUseCase = koinInject(),
    observeHintSeenUseCase: ObserveHintSeenUseCase = koinInject(),
    markHintSeenUseCase: MarkHintSeenUseCase = koinInject(),
    skipOnboardingUseCase: SkipOnboardingUseCase = koinInject(),
) {
    var startRoute by remember { mutableStateOf<Route?>(null) }

    LaunchedEffect(Unit) {
        val hasSelectedDeck = (getSelectedDeckUseCase().first() as? DFResult.Success)?.data != null
        startRoute = if (hasSelectedDeck) Route.Card else Route.DeckSelector
    }

    // Initial value true so no dialog or hint flashes before the stored flag is read.
    val welcomeSeen by remember {
        observeHintSeenUseCase(OnboardingHint.Welcome).map { (it as? DFResult.Success)?.data ?: true }
    }.collectAsStateWithLifecycle(initialValue = true)
    val createDeckSeen by remember {
        observeHintSeenUseCase(OnboardingHint.CreateDeck).map { (it as? DFResult.Success)?.data ?: true }
    }.collectAsStateWithLifecycle(initialValue = true)
    val createCardSeen by remember {
        observeHintSeenUseCase(OnboardingHint.CreateCard).map { (it as? DFResult.Success)?.data ?: true }
    }.collectAsStateWithLifecycle(initialValue = true)
    val scope = rememberCoroutineScope()

    val resolvedStartRoute = startRoute
    if (resolvedStartRoute == null) {
        DFLoadingCircular(modifier = Modifier.fillMaxSize())
        return
    }

    val navigationState =
        rememberNavigationState(
            startRoute = resolvedStartRoute,
            topLevelRoutes = TOP_LEVEL_DESTINATIONS.keys,
        )
    val navigator =
        remember {
            Navigator(navigationState)
        }

    // Dialog entries (the card editor) render in a Dialog over the entry below them.
    val sceneStrategies =
        remember {
            listOf<SceneStrategy<NavKey>>(DialogSceneStrategy(), SinglePaneSceneStrategy())
        }
    val snackBarHostState = remember { SnackbarHostState() }
    val context by rememberUpdatedState(LocalContext.current)
    var createdCardId by remember { mutableStateOf<Int?>(null) }

    @SuppressLint("LocalContextGetResourceValueCall")
    LaunchedEffect(Unit) {
        uiEventDispatcher.events.collect { event ->
            when (event) {
                is UiEvent.ShowSnackBar -> {
                    val message = context.getString(event.messageRes)

                    val action =
                        event.actionLabelRes?.let {
                            context.getString(it)
                        }

                    snackBarHostState.showSnackbar(
                        message = message,
                        actionLabel = action,
                    )
                }
            }
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            val currentRoute = navigationState.currentRoute
            if (currentRoute !is Route.Card &&
                currentRoute !is Route.DeckSelector &&
                currentRoute !is Route.DeckCreator &&
                currentRoute !is Route.CardCreator
            ) {
                DFTopBar(
                    title = if (currentRoute != null) stringResource(currentRoute.titleRes()) else "",
                    showBack = currentRoute !in TOP_LEVEL_DESTINATIONS,
                    onBack = navigator::goBack,
                )
            }
        },
        snackbarHost = {
            SnackbarHost(snackBarHostState)
        },
        bottomBar = {
            DFNavigationBar(
                selectedKey = navigationState.topLevelRoute,
                onSelectedKey = {
                    navigator.navigate(it)
                },
            )
        },
        floatingActionButton = {
            FabArea(
                state = navigationState,
                navigate = { route -> navigator.navigate(route) },
                showCreateDeckHint = welcomeSeen && !createDeckSeen,
                showCreateCardHint = !createCardSeen,
                onHintSeen = { hint -> scope.launch { markHintSeenUseCase(hint) } },
                onSkipHints = { scope.launch { skipOnboardingUseCase() } },
            )
        },
    ) { innerPadding ->
        NavDisplay(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            onBack = navigator::goBack,
            sceneStrategies = sceneStrategies,
            entries =
                navigationState.toEntries(
                    entryProvider =
                        entryProvider {
                            entry<Route.Card> {
                                CardRoute(
                                    onSeeStats = { navigator.navigate(Route.Stats) },
                                )
                            }
                            entry<Route.DeckSelector> {
                                DeckSelectorRoute(
                                    onEditDeck = { deckId ->
                                        navigator.navigate(
                                            Route.DeckCreator(
                                                DeckCreatorMode.Edit(deckId),
                                            ),
                                        )
                                    },
                                )
                            }
                            entry<Route.DeckCreator> { backStackEntry ->
                                DeckCreatorRoute(
                                    mode = backStackEntry.mode,
                                    onBack = navigator::goBack,
                                    onEditCard = { cardId ->
                                        navigator.navigate(
                                            Route.CardCreator(
                                                CardCreatorMode.Edit(cardId),
                                            ),
                                        )
                                    },
                                    onCreatedCardConsumed = { createdCardId = null },
                                    createdCardId = createdCardId,
                                    onDeckSaved = navigator::goBack,
                                )
                            }
                            entry<Route.CardCreator>(
                                metadata = DialogSceneStrategy.dialog(DialogProperties(decorFitsSystemWindows = false)),
                            ) { backStackEntry ->
                                CardCreatorDialogNavRoute(
                                    mode = backStackEntry.mode,
                                    // The outside tap and system back pop this entry through the scene strategy.
                                    // Ignore a late CloseScreen so it cannot pop the editor underneath too.
                                    onCardSaved = { cardId ->
                                        if (navigationState.currentRoute == backStackEntry) createdCardId = cardId
                                    },
                                    onDismiss = {
                                        if (navigationState.currentRoute == backStackEntry) navigator.goBack()
                                    },
                                )
                            }
                            entry<Route.Stats> {
                                StatsRoute()
                            }
                        },
                ),
        )
    }

    if (!welcomeSeen) {
        WelcomeDialog(
            onStart = { scope.launch { markHintSeenUseCase(OnboardingHint.Welcome) } },
            onSkip = { scope.launch { skipOnboardingUseCase() } },
        )
    }
}

@Composable
fun FabArea(
    state: NavigationState,
    navigate: (Route) -> Unit,
    showCreateDeckHint: Boolean = false,
    showCreateCardHint: Boolean = false,
    onHintSeen: (OnboardingHint) -> Unit = {},
    onSkipHints: () -> Unit = {},
) {
    val showFab =
        when (state.currentRoute) {
            is Route.DeckSelector -> true
            is Route.Card -> false
            is Route.DeckCreator -> true
            else -> false
        }

    AnimatedVisibility(
        visible = showFab,
        enter = DFAnimations.ScaleFadeIn,
        exit = DFAnimations.ScaleFadeOut,
    ) {
        when (state.currentRoute) {
            Route.DeckSelector -> {
                val createDeckButton: @Composable () -> Unit = {
                    DFButtonFloating(
                        label = stringResource(R.string.create_deck_action),
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                            )
                        },
                    ) {
                        if (showCreateDeckHint) onHintSeen(OnboardingHint.CreateDeck)
                        navigate(Route.DeckCreator(DeckCreatorMode.Create))
                    }
                }
                if (showCreateDeckHint) {
                    DFHintTooltip(
                        title = stringResource(R.string.hint_create_deck_title),
                        body = stringResource(R.string.hint_create_deck_body),
                        onGotIt = { onHintSeen(OnboardingHint.CreateDeck) },
                        onSkip = onSkipHints,
                    ) {
                        createDeckButton()
                    }
                } else {
                    createDeckButton()
                }
            }

            Route.Card -> {
                DFButtonFloating(
                    label = stringResource(R.string.select_deck_action),
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                        )
                    },
                ) {
                }
            }

            is Route.DeckCreator -> {
                val createCardButton: @Composable () -> Unit = {
                    DFButtonFloating(
                        label = stringResource(R.string.create_card_action),
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                            )
                        },
                    ) {
                        if (showCreateCardHint) onHintSeen(OnboardingHint.CreateCard)
                        navigate(
                            Route.CardCreator(
                                CardCreatorMode.Create,
                            ),
                        )
                    }
                }
                if (showCreateCardHint) {
                    DFHintTooltip(
                        title = stringResource(R.string.hint_create_card_title),
                        body = stringResource(R.string.hint_create_card_body),
                        onGotIt = { onHintSeen(OnboardingHint.CreateCard) },
                        onSkip = onSkipHints,
                    ) {
                        createCardButton()
                    }
                } else {
                    createCardButton()
                }
            }

            else -> Unit
        }
    }
}
