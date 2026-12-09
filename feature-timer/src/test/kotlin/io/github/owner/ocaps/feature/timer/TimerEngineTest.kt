package io.github.owner.ocaps.feature.timer

import io.github.owner.ocaps.core.events.IslandClock
import io.github.owner.ocaps.core.events.IslandEventType
import io.github.owner.ocaps.core.events.IslandPayload
import io.github.owner.ocaps.core.events.IslandStateMachine
import io.github.owner.ocaps.core.events.IslandVisualState
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TimerEngineTest {
    private fun TestScope.createEngine(): Pair<IslandStateMachine, TimerEngine> {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val clock = IslandClock { testScheduler.currentTime + 1_000L }
        val stateMachine = IslandStateMachine(clock = clock, dispatcher = dispatcher)
        val engine = TimerEngine(stateMachine = stateMachine, clock = clock, dispatcher = dispatcher)
        return stateMachine to engine
    }

    @Test
    fun `countdown ticks live in capsule and emits high priority finished alert at zero`() =
        runTest {
            val (machine, engine) = createEngine()

            engine.startCountdown(durationMs = 3_000L, label = "Tea")
            machine.state.value.activeEvent
                ?.type shouldBe IslandEventType.TIMER_RUNNING
            (
                machine.state.value.activeEvent
                    ?.payload as IslandPayload.Timer
            ).badgeText shouldBe "00:03"

            advanceTimeBy(1_000L)
            runCurrent()
            engine.snapshot.value.currentMs shouldBe 2_000L
            (
                machine.state.value.activeEvent
                    ?.payload as IslandPayload.Timer
            ).badgeText shouldBe "00:02"

            advanceTimeBy(2_000L)
            runCurrent()
            engine.snapshot.value.status shouldBe TimerStatus.FINISHED
            machine.state.value.activeEvent
                ?.type shouldBe IslandEventType.TIMER_FINISHED
            machine.state.value.activeEvent
                ?.id shouldBe TimerEngine.TIMER_FINISHED_EVENT_ID

            advanceTimeBy(10_000L)
            runCurrent()
            machine.state.value.visualState shouldBe IslandVisualState.IDLE
        }

    @Test
    fun `pause resume and stop control timer cleanly`() =
        runTest {
            val (machine, engine) = createEngine()

            engine.startCountdown(durationMs = 5_000L, label = "Focus")
            advanceTimeBy(1_000L)
            runCurrent()
            engine.snapshot.value.currentMs shouldBe 4_000L

            engine.handle(machine.state.value.activeEvent!!, TimerEngine.ACTION_PAUSE_RESUME)
            engine.snapshot.value.status shouldBe TimerStatus.PAUSED
            advanceTimeBy(3_000L)
            runCurrent()
            engine.snapshot.value.currentMs shouldBe 4_000L

            engine.handle(machine.state.value.activeEvent!!, TimerEngine.ACTION_PAUSE_RESUME)
            engine.snapshot.value.status shouldBe TimerStatus.RUNNING
            advanceTimeBy(1_000L)
            runCurrent()
            engine.snapshot.value.currentMs shouldBe 3_000L

            engine.handle(machine.state.value.activeEvent!!, TimerEngine.ACTION_STOP)
            engine.snapshot.value.status shouldBe TimerStatus.IDLE
            machine.state.value.activeEvent shouldBe null
        }

    @Test
    fun `stopwatch counts upward each second until stopped`() =
        runTest {
            val (machine, engine) = createEngine()

            engine.startStopwatch(label = "Lap")
            advanceTimeBy(4_000L)
            runCurrent()

            engine.snapshot.value.mode shouldBe TimerMode.STOPWATCH
            engine.snapshot.value.currentMs shouldBe 4_000L
            engine.snapshot.value.formattedTime shouldBe "00:04"
            (
                machine.state.value.activeEvent
                    ?.payload as IslandPayload.Timer
            ).isStopwatch shouldBe true

            engine.stop()
            machine.state.value.visualState shouldBe IslandVisualState.IDLE
        }
}
