package de.steamwar.gamecore.state

import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.contains
import org.hamcrest.Matchers.equalTo
import org.junit.Test

class GameStateMachineTest {
    private enum class ConsumerState {
        WAITING,
        RUNNING,
        END,
    }

    @Test
    fun transitionsNotifyListenersOnce() {
        val state = GameStateMachine(ConsumerState.WAITING)
        val transitions = mutableListOf<Pair<ConsumerState, ConsumerState>>()
        state.addListener { oldState, newState -> transitions.add(oldState to newState) }

        state.transitionTo(ConsumerState.RUNNING)
        state.transitionTo(ConsumerState.RUNNING)

        assertThat(state.currentState, equalTo(ConsumerState.RUNNING))
        assertThat(transitions, contains(ConsumerState.WAITING to ConsumerState.RUNNING))
    }

    @Test
    fun consumerEnumDrivesRegisteredStateDependents() {
        val lifecycle = GameStateMachine(ConsumerState.WAITING)
        var enables = 0
        var disables = 0
        val feature = object : IStateDependent<ConsumerState> {
            override fun enabled() = setOf(ConsumerState.RUNNING)

            override fun enable() {
                enables++
            }

            override fun disable() {
                disables++
            }
        }

        lifecycle.registerStateDependent(feature)
        lifecycle.transitionTo(ConsumerState.RUNNING)
        lifecycle.transitionTo(ConsumerState.END)

        assertThat(enables, equalTo(1))
        assertThat(disables, equalTo(1))
        assertThat(lifecycle.currentState, equalTo(ConsumerState.END))
    }
}
