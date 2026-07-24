package de.steamwar.gamecore.countdown

import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.contains
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.nullValue
import org.junit.Test
import java.util.function.IntConsumer

class CountdownMilestonesTest {
    @Test
    fun preservesFightSystemMilestones() {
        assertThat(
            CountdownMilestones.at(900),
            equalTo(CountdownMilestone(CountdownMessage.MINUTES, 15)),
        )
        assertThat(
            CountdownMilestones.at(60),
            equalTo(CountdownMilestone(CountdownMessage.SECONDS, 60)),
        )
        assertThat(
            CountdownMilestones.at(1),
            equalTo(CountdownMilestone(CountdownMessage.SECOND, 1)),
        )
        assertThat(CountdownMilestones.at(0), nullValue())
        assertThat(CountdownMilestones.at(59), nullValue())
    }

    @Test
    fun presentationOwnsMessagesSoundsAndLevelUpdates() {
        val messages = mutableListOf<CountdownMilestone>()
        val pitches = mutableListOf<Float>()
        val levels = mutableListOf<Int>()
        val presentation = CountdownPresentation(
            CountdownMessageSink { message, displayTime ->
                messages += CountdownMilestone(message, displayTime)
            },
            CountdownSoundSink(pitches::add),
            IntConsumer(levels::add),
        )

        presentation.update(120)
        presentation.update(10)
        presentation.finished()

        assertThat(
            messages,
            contains(
                CountdownMilestone(CountdownMessage.MINUTES, 2),
                CountdownMilestone(CountdownMessage.SECONDS, 10),
            ),
        )
        assertThat(pitches, contains(1.0f, 2.0f))
        assertThat(levels, contains(120, 10))
    }
}
