package io.github.owner.ocaps.core.overlay.bridge

import io.github.owner.ocaps.core.events.GestureAction
import io.github.owner.ocaps.core.events.IslandEventType
import io.github.owner.ocaps.core.events.IslandStateMachine
import io.github.owner.ocaps.core.events.IslandVisualState
import io.github.owner.ocaps.core.events.TypedActionHandler
import io.github.owner.ocaps.core.overlay.preferences.OverlaySettingsRepository
import io.github.owner.ocaps.core.overlay.service.OverlayController
import io.github.owner.ocaps.core.overlay.service.OverlayInteractionCallbacks
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Connects [IslandStateMachine] to [OverlayController], ensuring unidirectional data flow:
 * features emit events -> state machine arbitrates -> bridge renders & dispatches actions,
 * configurable gestures, auto-collapse timers, and secondary-bubble swaps.
 */
@Singleton
class StateMachineOverlayBridge
    @Inject
    constructor(
        private val stateMachine: IslandStateMachine,
        private val overlayController: OverlayController,
        private val assetRegistry: IslandVisualAssetRegistry,
        private val settingsRepository: OverlaySettingsRepository,
        private val actionHandlers: Set<@JvmSuppressWildcards TypedActionHandler>,
    ) {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        private var bridgeJob: Job? = null
        private var autoCollapseJob: Job? = null

        fun start() {
            if (bridgeJob != null) return

            overlayController.setInteractionCallbacks(
                OverlayInteractionCallbacks(
                    onTap = ::handleTap,
                    onDoubleTap = ::handleDoubleTap,
                    onLongPress = ::handleLongPress,
                    onSwipeDismiss = ::handleSwipeDismiss,
                    onPullDownExpand = ::handlePullDownExpand,
                    onHorizontalSwipe = ::handleHorizontalSwipe,
                    onSecondaryBubbleTap = { stateMachine.swapActiveWithSecondary(expandAfterSwap = true) },
                    onOutsideTouch = ::handleOutsideTouch,
                    onAction = { item -> stateMachine.onAction(item.id) },
                    onReplySubmit = { text ->
                        stateMachine.onAction(IslandStateMachine.ACTION_REPLY, replyText = text)
                    },
                    onSeek = { fraction ->
                        stateMachine.onAction(IslandStateMachine.ACTION_SEEK, seekFraction = fraction)
                    },
                ),
            )

            bridgeJob =
                scope.launch {
                    launch {
                        combine(stateMachine.state, assetRegistry.version) { uiState, _ ->
                            uiState
                        }.collect { uiState ->
                            val model = IslandRenderMapper.toRenderModel(uiState)
                            val bitmap = assetRegistry.getBitmap(uiState.activeEvent?.id)
                            val secondaryBitmap = assetRegistry.getBitmap(uiState.secondaryEvent?.id)
                            overlayController.updateContent(model, bitmap, secondaryBitmap)
                            scheduleAutoCollapseIfNeeded(uiState.visualState)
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
                                    it.handleCommand(command)
                            }
                        }
                    }
                }
        }

        fun stop() {
            autoCollapseJob?.cancel()
            autoCollapseJob = null
            bridgeJob?.cancel()
            bridgeJob = null
        }

        private fun handleTap() {
            val current = stateMachine.state.value
            val settings = settingsRepository.settings.value
            if (current.activeEvent == null) {
                if (settings.behavior.idleExpandEnabled) {
                    stateMachine.toggleIdleExpanded()
                }
                return
            }
            if (current.visualState == IslandVisualState.EXPANDED &&
                current.activeEvent?.type == IslandEventType.NOTIFICATION
            ) {
                stateMachine.onAction("open")
                return
            }
            executeGestureAction(settings.gestures.tapAction)
        }

        private fun handleDoubleTap() {
            executeGestureAction(settingsRepository.settings.value.gestures.doubleTapAction)
        }

        private fun handleLongPress() {
            executeGestureAction(settingsRepository.settings.value.gestures.longPressAction)
        }

        private fun handleSwipeDismiss() {
            if (!settingsRepository.settings.value.gestures.swipeUpToDismiss) return
            val current = stateMachine.state.value
            if (current.visualState == IslandVisualState.EXPANDED ||
                current.visualState == IslandVisualState.QUICK_ACTIONS
            ) {
                stateMachine.collapse()
            } else {
                stateMachine.onSwipeUpDismiss()
            }
        }

        private fun handlePullDownExpand() {
            if (settingsRepository.settings.value.gestures.pullDownToExpand) {
                stateMachine.expand()
            }
        }

        private fun handleHorizontalSwipe(isNext: Boolean) {
            if (!settingsRepository.settings.value.gestures.horizontalSwipeTracks) return
            val active = stateMachine.state.value.activeEvent ?: return
            if (active.type == IslandEventType.MEDIA) {
                stateMachine.onAction(if (isNext) "media_next" else "media_previous")
            }
        }

        private fun handleOutsideTouch() {
            if (!settingsRepository.settings.value.behavior.keepOpenOnOutsideTouch) {
                stateMachine.collapse()
            }
        }

        private fun executeGestureAction(action: GestureAction) {
            when (action) {
                GestureAction.EXPAND -> stateMachine.onTap()
                GestureAction.QUICK_ACTIONS -> stateMachine.onLongPress()
                GestureAction.OPEN_APP -> stateMachine.onAction("open")
                GestureAction.PLAY_PAUSE -> stateMachine.onAction("media_play_pause")
                GestureAction.NEXT_TRACK -> stateMachine.onAction("media_next")
                GestureAction.DISMISS -> stateMachine.dismissActive()
                GestureAction.NONE -> Unit
            }
        }

        private fun scheduleAutoCollapseIfNeeded(visualState: IslandVisualState) {
            autoCollapseJob?.cancel()
            val sec = settingsRepository.settings.value.behavior.autoCollapseSec
            if (sec <= 0 ||
                (visualState != IslandVisualState.EXPANDED && visualState != IslandVisualState.QUICK_ACTIONS)
            ) {
                return
            }
            autoCollapseJob =
                scope.launch {
                    delay(sec * 1_000L)
                    stateMachine.collapse()
                }
        }
    }
