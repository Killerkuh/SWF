/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2024  SteamWar.de-Serverteam
 *
 *   This program is free software: you can redistribute it and/or modify
 *   it under the terms of the GNU Affero General Public License as published by
 *   the Free Software Foundation, either version 3 of the License, or
 *   (at your option) any later version.
 *
 *   This program is distributed in the hope that it will be useful,
 *   but WITHOUT ANY WARRANTY; without even the implied warranty of
 *   MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *   GNU Affero General Public License for more details.
 *
 *   You should have received a copy of the GNU Affero General Public License
 *   along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.tntleague.util

import de.steamwar.scoreboard.ScoreboardCallback
import de.steamwar.tntleague.colorByTeam
import de.steamwar.tntleague.config.targetedBlocks
import de.steamwar.tntleague.game.TNTLeagueGame
import de.steamwar.tntleague.game.TNTLeagueTeam
import de.steamwar.tntleague.message
import de.steamwar.tntleague.tntLeaguePrefix
import net.kyori.adventure.text.Component
import org.bukkit.entity.Player
import kotlin.collections.HashMap

data class TNTLeagueScoreboard(val p: Player): ScoreboardCallback {
    override fun getData(): HashMap<String, Int> {
        val lines = mutableListOf<String>()

        lines.add("§1")

        val minutes = TNTLeagueGame.gameTimeRemaining.floorDiv(60)
        val seconds = TNTLeagueGame.gameTimeRemaining.rem(60).toString().padStart(2, '0')
        lines.add(message.parse("scoreboardTime", p, minutes, seconds))

        lines.add("§2")

        when (val team = TNTLeagueGame.getTeam(p)) {
            is TNTLeagueTeam -> lines.add(message.parse("scoreboardCoins", p, team.coins))
            else -> lines.add(message.parse("scoreboardCoins", p,
                "§${TNTLeagueGame.blueTeam.color}${TNTLeagueGame.blueTeam.coins}§8:§${TNTLeagueGame.redTeam.color}${TNTLeagueGame.redTeam.coins}"))
        }

        lines.add("§3")

        with(TNTLeagueGame.redTeam) {
            lines.add(message.parse("scoreboardTeam", p, message.parse(name, p).colorByTeam(this), targetedBlocks - damagedBlocks))
        }
        with(TNTLeagueGame.blueTeam) {
            lines.add(message.parse("scoreboardTeam", p, message.parse(name, p).colorByTeam(this), targetedBlocks - damagedBlocks))
        }

        lines.add("§4")

        return lines
            .foldIndexed(HashMap()) { index, acc, component -> acc.also { it[component] = index } }
    }

    override fun getTitle(): String = message.parse("PREFIX", p)
}
