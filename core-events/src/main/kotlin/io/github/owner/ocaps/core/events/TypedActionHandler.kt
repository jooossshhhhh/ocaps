package io.github.owner.ocaps.core.events

/**
 * Feature-provided handler bound into Hilt multibindings (`@IntoSet`) to execute capsule
 * actions (e.g. opening a notification PendingIntent, toggling media playback, pausing a timer)
 * without coupling feature modules to UI or overlay internals.
 */
interface TypedActionHandler {
    val supportedTypes: Set<IslandEventType>

    fun handle(
        event: IslandEvent,
        actionId: String,
    ): Boolean

    fun handleCommand(command: IslandActionCommand): Boolean = handle(command.event, command.actionId)
}
