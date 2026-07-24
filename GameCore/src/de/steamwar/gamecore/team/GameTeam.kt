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

package de.steamwar.gamecore.team

import java.util.Locale

/**
 * Minimal team contract shared by all game modes.
 *
 * Membership side effects (teleports, inventories, scoreboards) deliberately
 * stay in the game mode. This contract centralizes lookup and team relations.
 */
interface GameTeam<M> {
    fun teamId(): String

    fun members(): Collection<M>

    fun leader(): M? = null

    fun ready(): Boolean = false

    fun contains(member: M): Boolean = members().contains(member)
}

class TeamRegistry<T : GameTeam<M>, M>(teams: Collection<T>) {
    private val teamsById = LinkedHashMap<String, T>()

    init {
        teams.forEach { team ->
            require(teamsById.put(team.teamId().lowercase(Locale.ROOT), team) == null) {
                "Duplicate team id: ${team.teamId()}"
            }
        }
    }

    val teams: Collection<T>
        get() = teamsById.values.toList()

    fun findTeam(member: M): T? = teamsById.values.firstOrNull { it.contains(member) }

    fun findById(id: String): T? = teamsById[id.lowercase(Locale.ROOT)]

    fun allReady(): Boolean =
        teamsById.isNotEmpty() && teamsById.values.all { it.ready() }

    fun opposite(team: T): T {
        require(teamsById.size == 2) { "opposite() requires exactly two teams" }
        require(teamsById.values.any { it === team }) { "Unknown team: ${team.teamId()}" }
        return teamsById.values.first { it !== team }
    }
}
