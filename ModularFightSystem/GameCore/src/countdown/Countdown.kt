/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2026 SteamWar.de-Serverteam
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

package de.steamwar.modularfightsystem.countdown

import de.steamwar.modularfightsystem.Config
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.ComponentLike
import org.bukkit.Bukkit
import org.bukkit.Sound
import org.bukkit.entity.Player
import org.bukkit.scheduler.BukkitTask

abstract class Countdown(val totalTime: Int, val appendix: ComponentLike, val sound: Sound?, val level: Boolean) {
    var time = totalTime
    private var task: BukkitTask? = null

    abstract fun countdownFinished()

    fun enable() {
        time = totalTime
        task = Bukkit.getScheduler().runTaskTimer(Config.plugin, this::count, 0, 20)
        countdowns.add(this)
        show()
    }

    fun disable() {
        if (task != null) {
            task!!.cancel()
            countdowns.remove(this)
            task = null
        }
    }

    private fun show() {
        when(time) {
            900, 600, 300, 180, 120 -> broadcast("COUNTDOWN_MINUTES", 60)
            60, 30, 20, 15, 10, 5, 4, 3, 2 -> broadcast("COUNTDOWN_SECONDS", 1)
            1 -> broadcast("COUNTDOWN_SECOND", 1)
            0 -> {
                playSound()

                disable()
                countdownFinished()
            }
        }

        if (level) {
            Bukkit.getOnlinePlayers().forEach { it.level = time }
        }
    }

    private fun count() {
        time--
        show()
    }

    protected fun broadcast(message: String, divisor: Int) {
        playSound()

        Bukkit.getOnlinePlayers().forEach { sendCountdownMessage(it, message, totalTime / divisor, appendix) }
    }

    fun playSound() = sound?.let { Bukkit.getOnlinePlayers().forEach { it.playSound(it.location, sound, 100f, 1f) } }

    fun sendCountdownMessage(p: Player, message: String, displayTime: Int, appendix: ComponentLike) =
        p.sendMessage(Component.translatable(message, Component.text(displayTime), appendix))

    companion object {
        private val countdowns = mutableListOf<Countdown>()

        fun skip() {
            if (countdowns.isEmpty()) return

            val smallestTime = countdowns.minOf { it.time }

            countdowns.forEach { it.also { it.time -= smallestTime }.show() }
        }
    }
}