/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2024 SteamWar.de-Serverteam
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

package de.steamwar.tntleague.game

import de.steamwar.kotlin.message.*
import de.steamwar.tntleague.colorByTeam
import de.steamwar.tntleague.config.TNTLeagueWorldConfig
import de.steamwar.tntleague.config.targetedBlocks
import de.steamwar.tntleague.plugin
import net.kyori.adventure.sound.Sound
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor
import org.bukkit.GameMode
import org.bukkit.Material
import org.bukkit.enchantments.Enchantment
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

data class TNTLeagueTeam(val config: TNTLeagueWorldConfig.TeamConfig, private val team: Team) {

    var leader: Player? = null
        set(player) {
            field = player
            if (player != null) {
                with(player.inventory) {
                    clear()
                    setItem(4, readyItem())
                }
            }
        }

    val members = mutableListOf<Player>()
    val invites = mutableListOf<Player>()

    val name: String
        get() = team.name.lowercase()

    val color: TextColor
        get() = team.color

    var isReady: Boolean = false
        set(value) {
            field = value
            leader?.inventory?.setItem(4, readyItem())
            leader?.playSound(Sound.sound(org.bukkit.Sound.BLOCK_NOTE_BLOCK_PLING.key, Sound.Source.MASTER, 1f, 1f))

            plugin.server.onlinePlayers.forEach { it.sendActionBar(translate(if (value) "isReady" else "isNotReady", translate(this.name).colorByTeam(this)).let { cmp ->
                if (value) {
                    cmp.green()
                } else {
                    cmp.red()
                }
            }) }

            if (value && opposite.isReady) {
                TNTLeagueGame.checkStart()
            }
        }

    var damagedBlocks: Int = 0
        set(value) {
            field = value
            if (value >= targetedBlocks) {
                TNTLeagueGame.win(this, TNTLeagueGame.WinReason.DESTROYED)
            }
        }

    var coins: Int = 0

    val opposite: TNTLeagueTeam
        get() = when (team) {
            Team.BLUE -> TNTLeagueGame.redTeam
            Team.RED -> TNTLeagueGame.blueTeam
        }

    fun join(player: Player): Boolean {
        members.add(player)

        with(player) {
            teleport(config.spawnLocation)
            gameMode = GameMode.ADVENTURE
            inventory.clear()
            plugin.server.broadcast(translate("joinTeam", name().colorByTeam(this@TNTLeagueTeam), translate(this@TNTLeagueTeam.name).colorByTeam(this@TNTLeagueTeam)).basic())
        }

        if (leader == null) {
            leader = player
        }

        return true
    }

    fun readyItem() = if (isReady) {
        ItemStack.of(Material.LIME_DYE).apply {
            itemMeta = itemMeta.apply {
                displayName(translate("ready").green().translate(leader!!))
            }
        }
    } else {
        ItemStack.of(Material.RED_DYE).apply {
            itemMeta = itemMeta.apply {
                displayName(translate("notReady").red().translate(leader!!))
            }
        }
    }

    fun start() = members.forEach {
        with(it) {
            gameMode = GameMode.SURVIVAL
            inventory.addItem(ItemStack.of(Material.DIAMOND_PICKAXE).apply {
                itemMeta = itemMeta.apply {
                    isUnbreakable = true
                    addEnchant(Enchantment.EFFICIENCY, 1, false)
                }
            })
        }
    }

    fun leave(player: Player) {
        if (TNTLeagueGame.state != TNTLeagueGame.GameState.RUNNING) {
            members.remove(player)

            if (members.isEmpty()) {
                plugin.server.onlinePlayers.firstOrNull { it != player && TNTLeagueGame.getTeam(it) == null }?.run {
                    members.add(this)
                }
            }
            if (leader == player) {
                leader = members.firstOrNull()

                if (leader == null && TNTLeagueGame.state == TNTLeagueGame.GameState.LOBBY) {
                    isReady = false
                }
            }
        }
    }

    fun remove(player: Player) {
        leave(player)
        with(player) {
            teleport(TNTLeagueWorldConfig.lobby)
            gameMode = GameMode.SPECTATOR
            inventory.clear()
            plugin.server.broadcast(translate("quitTeam", name().colorByTeam(this@TNTLeagueTeam), translate(this@TNTLeagueTeam.name).colorByTeam(this@TNTLeagueTeam)).basic())
        }
    }

    enum class Team(val color: TextColor) {
        BLUE(NamedTextColor.BLUE),
        RED(NamedTextColor.RED);
    }
}