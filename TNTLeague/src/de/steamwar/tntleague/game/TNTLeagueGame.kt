/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2025 SteamWar.de-Serverteam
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

import de.steamwar.gamecore.countdown.Countdown
import de.steamwar.gamecore.state.GameStateMachine
import de.steamwar.gamecore.state.StateDependentListener
import de.steamwar.gamecore.team.TeamRegistry
import de.steamwar.gamecore.wincondition.GameResult
import de.steamwar.gamecore.wincondition.WinConditions
import de.steamwar.kotlin.util.Area
import de.steamwar.network.NetworkSender
import de.steamwar.network.packets.common.FightInfoPacket
import de.steamwar.scoreboard.SWScoreboard
import de.steamwar.sql.SteamwarUser
import de.steamwar.tntleague.colorByTeam
import de.steamwar.tntleague.config.TNTLeagueConfig
import de.steamwar.tntleague.config.TNTLeagueWorldConfig
import de.steamwar.tntleague.config.world
import de.steamwar.tntleague.events.DummyListener
import de.steamwar.tntleague.events.IngameListener
import de.steamwar.tntleague.events.LobbyListener
import de.steamwar.tntleague.inventory.DealerInventory
import de.steamwar.tntleague.message
import de.steamwar.tntleague.plugin
import de.steamwar.tntleague.util.TNTLeagueScoreboard
import org.bukkit.GameMode
import org.bukkit.Location
import org.bukkit.Sound
import org.bukkit.entity.Item
import org.bukkit.entity.Player
import org.bukkit.entity.TNTPrimed
import org.bukkit.inventory.ItemStack
import org.bukkit.scheduler.BukkitTask
import java.sql.Timestamp
import java.time.Instant

object TNTLeagueGame {
    private val stateMachine = GameStateMachine(GameState.LOBBY)
    private val stateDependencies by lazy {
        listOf(
            StateDependentListener(stateMachine, true, setOf(GameState.LOBBY, GameState.STARTING), plugin, LobbyListener),
            StateDependentListener(stateMachine, true, setOf(GameState.RUNNING), plugin, IngameListener),
            StateDependentListener(stateMachine, true, setOf(GameState.END), plugin, DummyListener),
        )
    }

    var state: GameState
        get() = stateMachine.currentState
        set(value) {
            stateMachine.transitionTo(value)
        }

    fun initialize() {
        stateDependencies
    }

    var gameTimeRemaining: Int = TNTLeagueConfig.config.gameTime

    val blueTeam = TNTLeagueTeam(TNTLeagueConfig.config.blueTeam)
    val redTeam = TNTLeagueTeam(TNTLeagueConfig.config.redTeam)
    private val teams = TeamRegistry<TNTLeagueTeam, Player>(listOf(blueTeam, redTeam))

    private lateinit var start: Timestamp

    private var startCountdown: Countdown? = null
    private var gameCountdown: Countdown? = null
    private var endCountdown: Countdown? = null
    private lateinit var spawnerTask: BukkitTask

    private fun setup() {
        assert(state == GameState.STARTING) { "Game is already running" }

        state = GameState.RUNNING
        gameTimeRemaining = TNTLeagueConfig.config.gameTime

        plugin.server.onlinePlayers.forEach { SWScoreboard.impl.createScoreboard(it, TNTLeagueScoreboard(it)) }

        blueTeam.start()
        redTeam.start()

        updateFightinfo()

        message.broadcast("GAME_STARTED")

        start = Timestamp.from(Instant.now())

        var spawnCount = 0
        spawnerTask = plugin.server.scheduler.runTaskTimer(plugin, bukkit {
            val coinsToSpawn = if (spawnCount % 28 == 0) {
                DealerInventory.huge_coins
            } else if (spawnCount % 7 == 0) {
                DealerInventory.big_coins
            } else {
                DealerInventory.coins
            }
            spawnCount++

            if (world.getNearbyEntitiesByType(Item::class.java, TNTLeagueWorldConfig.blueTeam.itemSpawn, 3.0).sumOf { it.itemStack.amount } <= 256) {
                spawnItems(TNTLeagueWorldConfig.blueTeam.itemSpawn, coinsToSpawn)
            }
            if (world.getNearbyEntitiesByType(Item::class.java, TNTLeagueWorldConfig.redTeam.itemSpawn, 3.0).sumOf { it.itemStack.amount } <= 256) {
                spawnItems(TNTLeagueWorldConfig.redTeam.itemSpawn, coinsToSpawn)
            }
        }, 5, 10)

        gameCountdown = object : Countdown(
            plugin,
            TNTLeagueConfig.config.gameTime,
            20,
            20,
            false,
        ) {
            override fun onTick(timeLeft: Int) {
                gameTimeRemaining = timeLeft
                if (timeLeft > 0 && timeLeft % 300 == 0) {
                    message.broadcast("TIME_REMAINING", (timeLeft / 60))
                    plugin.server.onlinePlayers.forEach {
                        it.playSound(it.location, Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1f)
                    }
                }
            }

            override fun onFinished() {
                when (val result = WinConditions.winnerByScore(
                    teams.teams,
                    { team -> team.damagedBlocks.toDouble() },
                )) {
                    is GameResult.Winner -> win(result.winner, WinReason.TIMEOUT)
                    GameResult.Draw -> draw(WinReason.TIMEOUT)
                }
            }
        }.also { it.enable() }
    }

    private fun bukkit(f: () -> Unit): () -> Unit =
        f

    private fun end() {
        if (state != GameState.RUNNING) return
        state = GameState.END

        plugin.server.onlinePlayers.forEach {
            it.gameMode = GameMode.SPECTATOR
            SWScoreboard.impl.removeScoreboard(it)
            it.playSound(it.location, Sound.ENTITY_ENDER_DRAGON_DEATH, 1f, 1f)
        }

        message.broadcast("GAME_ENDED")

        spawnerTask.cancel()
        gameCountdown?.disable()

        endCountdown = object : Countdown(plugin, 11, 20, 20, false) {
            override fun onTick(timeLeft: Int) {
                if (timeLeft > 0) {
                    message.broadcast("SHUTDOWN", timeLeft)
                }
            }

            override fun onFinished() {
                plugin.server.shutdown()
            }
        }.also { it.enable() }

        updateFightinfo()
    }

    private fun spawnItems(loc: Location, item: ItemStack) =
        plugin.server.worlds.first().dropItem(loc, item)

    fun getTeam(player: Player) =
        teams.findTeam(player)

    fun opposite(team: TNTLeagueTeam) =
        teams.opposite(team)

    fun getFreeTeam(player: Player) =
        if (TNTLeagueConfig.isEvent()) getEventFreeTeam(player) else getNormalFreeTeam(player)

    private fun getNormalFreeTeam(player: Player) =
        if (blueTeam.leader == null && (TNTLeagueConfig.config.blueLeader == null || player.uniqueId == TNTLeagueConfig.config.blueLeader)) blueTeam
        else if (redTeam.leader == null && TNTLeagueConfig.config.redLeader == null || player.uniqueId == TNTLeagueConfig.config.redLeader) redTeam
        else null

    private fun getEventFreeTeam(player: Player) =
        SteamwarUser.get(player.uniqueId)!!.let { user ->
            if (user.team == TNTLeagueConfig.config.eventTeamBlue.teamId && blueTeam.members.size < TNTLeagueConfig.config.event.maximumTeamMembers) blueTeam
            else if (user.team == TNTLeagueConfig.config.eventTeamRed.teamId && redTeam.members.size < TNTLeagueConfig.config.event.maximumTeamMembers) redTeam
            else null
        }

    fun checkStart() {
        if (teams.allReady()) {
            blueTeam.leader?.inventory?.clear()
            redTeam.leader?.inventory?.clear()
            state = GameState.STARTING

            message.broadcast("GAME_STARTING", TNTLeagueConfig.config.startDelay.toString())
            startCountdown = object : Countdown(
                plugin,
                TNTLeagueConfig.config.startDelay,
                20,
                20,
                false,
            ) {
                override fun onTick(timeLeft: Int) {
                    plugin.server.onlinePlayers.forEach {
                        it.playSound(it.location, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1f)
                        it.level = timeLeft
                    }
                }

                override fun onFinished() {
                    plugin.server.onlinePlayers.forEach { it.level = 0 }
                    setup()
                }
            }.also { it.enable() }

            updateFightinfo()
        }
    }

    fun playerLeave(player: Player) {
        blueTeam.invites.remove(player)
        redTeam.invites.remove(player)
        getTeam(player)?.apply {
            remove(player)
        }
    }

    fun reset() {
        assert(state == GameState.LOBBY || state == GameState.STARTING) { "Game is not in lobby or starting state" }

        if (state == GameState.STARTING) {
            startCountdown?.disable()
            startCountdown = null
            state = GameState.LOBBY
        }

        updateFightinfo()
    }

    fun win(tntLeagueTeam: TNTLeagueTeam, reason: WinReason) {
        if (state != GameState.RUNNING) return
        end()
        plugin.server.onlinePlayers.forEach { message.send("TEAM_WIN", it, tntLeagueTeam.name) }
        explode(tntLeagueTeam.opposite)

        if (TNTLeagueConfig.isEvent()) {
            TNTLeagueConfig.config.eventFight.ergebnis = tntLeagueTeam.ergebnisInt
        }
    }

    fun draw(reason: WinReason) {
        if (state != GameState.RUNNING) return
        end()
        message.broadcast("DRAW")

        if (TNTLeagueConfig.isEvent()) {
            TNTLeagueConfig.config.eventFight.ergebnis = 3
        }
    }

    fun explode(team: TNTLeagueTeam) {
        Area(team.config.worldConfig.spawnLocation.clone().add(20.0, 30.0, 20.0), team.config.worldConfig.spawnLocation.clone().subtract(20.0, 0.0, 20.0).add(0.0, 30.0, 0.0))
            .locations
            .filterIndexed { index, _ -> index % 7 == 0 }
            .forEachIndexed { index, location ->
                world.spawn(location, TNTPrimed::class.java).apply {
                    fuseTicks = index + 40
                }
            }
    }

    fun updateFightinfo() {
        NetworkSender.send(
            FightInfoPacket(
                plugin.server.worlds.first().name,
                "TNTLeague",
                "",
                blueTeam.name.message.colorByTeam(blueTeam),
                redTeam.name.message.colorByTeam(redTeam),
                state.lobbyName,
                TNTLeagueConfig.config.gameTime - gameTimeRemaining,
                blueTeam.leader?.let { SteamwarUser.get(it.uniqueId)!!.getId() }
                    ?: 0,
                redTeam.leader?.let { SteamwarUser.get(it.uniqueId)!!.getId() }
                    ?: 0,
                0,
                0,
                blueTeam.members.map { SteamwarUser.get(it.uniqueId)!!.getId() },
                redTeam.members.map { SteamwarUser.get(it.uniqueId)!!.getId() },
                plugin.server.onlinePlayers.filter { !blueTeam.members.contains(it) && !redTeam.members.contains(it) }.map { SteamwarUser.get(it.uniqueId)!!.getId() }
            ))
    }

    enum class GameState(val lobbyName: String) {
        LOBBY("PRE_LEADER_SETUP"),
        STARTING("POST_SCHEM_SETUP"),
        RUNNING("RUNNING"),
        END("SPECTATE");
    }

    enum class WinReason {
        TIMEOUT,
        DESTROYED,
        LEAVE
    }
}
