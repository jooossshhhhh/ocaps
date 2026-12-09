package io.github.owner.ocaps.core.overlay.bridge

import io.github.owner.ocaps.core.events.IslandEventType
import io.github.owner.ocaps.core.events.IslandStateMachine
import io.github.owner.ocaps.core.events.IslandVisualState
import io.github.owner.ocaps.core.events.TypedActionHandler
import io.github.owner.ocaps.core.overlay.service.OverlayController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Connects [IslandStateMachine] to [OverlayController], ensuring unidirectional data flow:
 * features emit events -> state machine arbitrates -> bridge renders & dispatches actions.
 */
@Singleton
class StateMachineOverlayBridge
    @Inject
    constructor(
        private val stateMachine: IslandStateMachine,
        private val overlayController: OverlayController,
        private val assetRegistry: IslandVisualAssetRegistry,
        private val actionHandlers: Set<@JvmSuppressWildcards TypedActionHandler>,
    ) {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        private var bridgeJob: Job? = null

        fun start() {
            if (bridgeJob != null) return

            overlayController.setInteractionCallbacks(
                onTap = {
                    val current = stateMachine.state.value
                    val active = current.activeEvent
                    if (current.visualState == IslandVisualState.EXPANDED &&
                        active?.type == IslandEventType.NOTIFICATION
                    ) {
                        stateMachine.onAction("open")
                    } else {
                        stateMachine.onTap()
                    }
                },
                onLongPress = { stateMachine.onLongPress() },
                onSwipeDismiss = { stateMachine.onSwipeUpDismiss() },
                onAction = { item -> stateMachine.onAction(item.id) },
            )

            bridgeJob =
                scope.launch {
                    launch {
                        combine(stateMachine.state, assetRegistry.version) { uiState, _ ->
                            uiState
                        }.collect { uiState ->
                            val model = IslandRenderMapper.toRenderModel(uiState)
                            val bitmap = assetRegistry.getBitmap(uiState.activeEvent?.id)
                            overlayController.updateContent(model, bitmap)
                        }
                    }
                    launch {
                        stateMachine.evictedEventIds.collect { eventId ->
                            assetRegistry.remove(eventId)
                        }
                    }
                    launch {
                        stateMachine.actionCommands.collect { command ->
                            actionHandlers.firstOrNull {
                                command.event.type in it.supportedTypes &&
                                    it.handle(command.event, command.actionId)
                            }
                        }
                    }
                }
        }

        fun stop() {
            bridgeJob?.cancel()
            bridgeJob = null
        }
    }
