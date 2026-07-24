/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2026 SteamWar.de-Serverteam
 *
 *   This program is free software: you can redistribute it and/or modify
 *   it under the terms of the GNU Affero General Public License as published by
 *   the Free Software Foundation, either version 3 of the License, or
 *   (at your option) any later version.
 */

package de.steamwar.gamecore.wincondition

import java.util.function.ToDoubleFunction

interface WinCondition<T> {
    fun id(): String

    fun active(): Boolean = true
}

sealed interface GameResult<out T> {
    data class Winner<T>(val winner: T) : GameResult<T>

    data object Draw : GameResult<Nothing>
}

object WinConditions {
    /**
     * Selects the unique highest scoring entry or returns a draw.
     */
    @JvmStatic
    fun <T> winnerByScore(
        entries: Collection<T>,
        score: ToDoubleFunction<T>,
    ): GameResult<T> {
        require(entries.isNotEmpty()) { "At least one entry is required" }
        val highestScore = entries.maxOf(score::applyAsDouble)
        val winners = entries.filter { score.applyAsDouble(it) == highestScore }
        return if (winners.size == 1) GameResult.Winner(winners.single()) else GameResult.Draw
    }

    /**
     * Selects the only remaining entry or returns a draw.
     */
    @JvmStatic
    fun <T> lastRemaining(entries: Collection<T>): GameResult<T> =
        if (entries.size == 1) GameResult.Winner(entries.single()) else GameResult.Draw
}
