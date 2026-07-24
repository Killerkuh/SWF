package de.steamwar.gamecore.wincondition

import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.equalTo
import org.junit.Test
import java.util.function.ToDoubleFunction

class WinConditionsTest {
    @Test
    fun selectsUniqueHighestScore() {
        val result = WinConditions.winnerByScore(
            listOf("red" to 4.0, "blue" to 7.0),
            ToDoubleFunction { it.second },
        )

        assertThat(result, equalTo(GameResult.Winner("blue" to 7.0)))
    }

    @Test
    fun equalScoresAreADraw() {
        val result = WinConditions.winnerByScore(
            listOf("red" to 7.0, "blue" to 7.0),
            ToDoubleFunction { it.second },
        )

        assertThat(result, equalTo(GameResult.Draw))
    }
}
