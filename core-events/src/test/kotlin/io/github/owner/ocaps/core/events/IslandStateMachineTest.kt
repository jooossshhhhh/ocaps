package io.github.owner.ocaps.core.events

import app.cash.turbine.test
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class IslandStateMachineTest {
    private fun TestScope.createMachine(): IslandStateMachine {
        val dispatcher = StandardTestDispatcher(testScheduler)
        return IslandStateMachine(
            clock = IslandClock { testScheduler.currentTime + 1_000L },
            dispatcher = dispatcher,
        )
    }

    private fun notifEvent(
        id: String,
        priority: Int = IslandEventType.NOTIFICATION.defaultPriority,
        ttlMs: Long? = 5_000L,
        title: String = "Message $id",
    ): IslandEvent =
        IslandEvent(
            id = id,
            type = IslandEventType.NOTIFICATION,
            priority = priority,
            ttlMs = ttlMs,
            payload =
                IslandPayload.Notification(
                    packageName = "com.example.chat",
                    appName = "Chat",
                    title = title,
                    subtitle = "Hello from $id",
                ),
        )

    private fun mediaEvent(
        id: String = "media_1",
        isPlaying: Boolean = true,
    ): IslandEvent =
        IslandEvent(
            id = id,
            type = IslandEventType.MEDIA,
            ttlMs = null,
            payload =
                IslandPayload.Media(
                    packageName = "com.example.music",
                    title = "Midnight Drive",
                    subtitle = "Synthwave",
                    isPlaying = isPlaying,
                    positionMs = 30_000L,
                    durationMs = 120_000L,
                ),
        )

    private fun chargingEvent(percent: Int = 82): IslandEvent =
        IslandEvent(
            id = "charging_1",
            type = IslandEventType.CHARGING,
            ttlMs = 3_000L,
            payload =
                IslandPayload.Charging(
                    batteryPercent = percent,
                    isFastCharging = true,
                    title = "SuperVOOC",
                    subtitle = "$percent% charged",
                ),
        )

    private fun timerFinishedEvent(id: String = "timer_done"): IslandEvent =
        IslandEvent(
            id = id,
            type = IslandEventType.TIMER_FINISHED,
            ttlMs = 8_000L,
            payload =
                IslandPayload.Timer(
                    remainingMs = 0L,
                    totalMs = 60_000L,
                    isRunning = false,
                    isFinished = true,
                    title = "Timer Done",
                    subtitle = "00:00",
                    badgeText = "00:00",
                ),
        )

    @Test
    fun `documented priority order matches call over timer finished over nav over notif over media over charging`() {
        val ordered =
            listOf(
                IslandEventType.CALL,
                IslandEventType.TIMER_FINISHED,
                IslandEventType.LOW_BATTERY,
                IslandEventType.NAVIGATION,
                IslandEventType.NOTIFICATION,
                IslandEventType.TIMER_RUNNING,
                IslandEventType.MEDIA,
                IslandEventType.CHARGING,
            )
        ordered.zipWithNext().forEach { (higher, lower) ->
            (higher.defaultPriority > lower.defaultPriority) shouldBe true
        }
    }

    @Test
    fun `higher priority notification preempts persistent media and resumes media after TTL expiry`() =
        runTest {
            val machine = createMachine()

            machine.state.test {
                awaitItem().visualState shouldBe IslandVisualState.IDLE

                val media = mediaEvent()
                machine.submit(media)
                val mediaState = awaitItem()
                mediaState.visualState shouldBe IslandVisualState.COMPACT
                mediaState.activeEvent?.id shouldBe media.id
                mediaState.queuedEvents.shouldBeEmpty()

                val notif = notifEvent("notif_1", ttlMs = 4_000L)
                machine.submit(notif)
                val notifState = awaitItem()
                notifState.activeEvent?.id shouldBe notif.id
                notifState.queuedEvents.map { it.id }.shouldContainExactly(media.id)

                advanceTimeBy(4_000L)
                runCurrent()

                val resumed = awaitItem()
                resumed.visualState shouldBe IslandVisualState.COMPACT
                resumed.activeEvent?.id shouldBe media.id
                resumed.queuedEvents.shouldBeEmpty()
            }
        }

    @Test
    fun `lower priority charging event queues behind active notification and shows after dismissal`() =
        runTest {
            val machine = createMachine()

            val notif = notifEvent("notif_active", ttlMs = 10_000L)
            val charging = chargingEvent()
            machine.submit(notif)
            machine.submit(charging)

            machine.state.value.activeEvent
                ?.id shouldBe notif.id
            machine.state.value.queuedEvents
                .map { it.id }
                .shouldContainExactly(charging.id)

            machine.dismiss(notif.id)
            machine.state.value.activeEvent
                ?.id shouldBe charging.id
            machine.state.value.queuedEvents
                .shouldBeEmpty()
            machine.clearAll()
        }

    @Test
    fun `expired queued events are pruned rather than promoted`() =
        runTest {
            val machine = createMachine()

            val urgent = timerFinishedEvent()
            val shortCharging = chargingEvent() // ttl = 3_000ms
            machine.submit(urgent)
            machine.submit(shortCharging)

            advanceTimeBy(4_000L)
            runCurrent()
            machine.dismiss(urgent.id)

            machine.state.value.activeEvent shouldBe null
            machine.state.value.visualState shouldBe IslandVisualState.IDLE
            machine.state.value.queuedEvents
                .shouldBeEmpty()
        }

    @Test
    fun `in-place update preserves expanded visual state`() =
        runTest {
            val machine = createMachine()

            machine.submit(mediaEvent(isPlaying = true))
            machine.onTap()
            machine.state.value.visualState shouldBe IslandVisualState.EXPANDED

            machine.submit(mediaEvent(isPlaying = false))
            machine.state.value.visualState shouldBe IslandVisualState.EXPANDED
            (
                machine.state.value.activeEvent
                    ?.payload as IslandPayload.Media
            ).isPlaying shouldBe false
        }

    @Test
    fun `tap long press swipe dismiss and action commands behave deterministically`() =
        runTest {
            val machine = createMachine()

            val event =
                notifEvent("n_action").copy(
                    actions = listOf(IslandAction("open", "Open", ActionIconKey.OPEN, isPrimary = true)),
                )

            machine.actionCommands.test {
                machine.submit(event)
                machine.state.value.visualState shouldBe IslandVisualState.COMPACT

                machine.onTap()
                machine.state.value.visualState shouldBe IslandVisualState.EXPANDED

                machine.onLongPress()
                machine.state.value.visualState shouldBe IslandVisualState.QUICK_ACTIONS

                machine.onAction("open")
                val command = awaitItem()
                command.event.id shouldBe "n_action"
                command.actionId shouldBe "open"

                machine.onSwipeUpDismiss()
                machine.state.value.visualState shouldBe IslandVisualState.IDLE
                machine.state.value.activeEvent shouldBe null
            }
        }

    @Test
    fun `per-app boosted notification preempts baseline notification`() =
        runTest {
            val machine = createMachine()

            val normal = notifEvent("normal", priority = IslandEventType.NOTIFICATION.defaultPriority)
            val vip = notifEvent("vip", priority = IslandEventType.NOTIFICATION.defaultPriority + 150)

            machine.submit(normal)
            machine.submit(vip)

            machine.state.value.activeEvent
                ?.id shouldBe "vip"
            machine.state.value.queuedEvents
                .map { it.id }
                .shouldContainExactly("normal")
            machine.clearAll()
        }

    @Test
    fun `swapping active with secondary bubble promotes secondary event and tracks notification history`() =
        runTest {
            val machine = createMachine()
            val media = mediaEvent("media_primary")
            val notif = notifEvent("notif_primary", ttlMs = 10_000L)

            machine.submit(media)
            machine.submit(notif)

            machine.state.value.activeEvent
                ?.id shouldBe "notif_primary"
            machine.state.value.secondaryEvent
                ?.id shouldBe "media_primary"
            machine.state.value.notificationHistory
                .map { it.id }
                .shouldContainExactly("notif_primary")

            machine.swapActiveWithSecondary(expandAfterSwap = true)
            machine.state.value.activeEvent
                ?.id shouldBe "media_primary"
            machine.state.value.secondaryEvent
                ?.id shouldBe "notif_primary"
            machine.state.value.visualState shouldBe IslandVisualState.EXPANDED

            machine.clearAll()
            machine.toggleIdleExpanded()
            machine.state.value.idlePanelExpanded shouldBe true
            machine.state.value.visualState shouldBe IslandVisualState.EXPANDED
            machine.collapse()
            machine.state.value.idlePanelExpanded shouldBe false
            machine.state.value.visualState shouldBe IslandVisualState.IDLE
        }
}
