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

package de.steamwar.gamecore.countdown

import org.bukkit.plugin.Plugin
import org.bukkit.scheduler.BukkitTask
import java.util.concurrent.CopyOnWriteArraySet
import java.util.function.IntConsumer

/**
 * Common, restartable countdown implementation.
 *
 * The engine owns scheduling and cancellation. Game modes only implement
 * presentation in [onTick] and their transition in [onFinished].
 */
abstract class Countdown @JvmOverloads constructor(
    private val plugin: Plugin,
    val totalTime: Int,
    private val initialDelayTicks: Long = 20,
    private val periodTicks: Long = 20,
    private val showInitialValue: Boolean = true,
) {
    init {
        require(totalTime >= 0) { "totalTime must not be negative" }
        require(initialDelayTicks >= 0) { "initialDelayTicks must not be negative" }
        require(periodTicks > 0) { "periodTicks must be positive" }
    }

    @Volatile
    var timeLeft: Int = totalTime
        private set

    @Volatile
    private var enabled = false

    private var task: BukkitTask? = null

    val isRunning: Boolean
        get() = enabled

    fun enable() {
        disable()
        timeLeft = totalTime
        enabled = true
        activeCountdowns.add(this)
        onStarted()

        if (!enabled) return

        if (showInitialValue) {
            onTick(timeLeft)
        }

        if (!enabled) return

        if (totalTime == 0) {
            finish()
            return
        }

        task = plugin.server.scheduler.runTaskTimer(
            plugin,
            Runnable { advance() },
            initialDelayTicks,
            periodTicks,
        )
    }

    fun disable() {
        val wasEnabled = enabled
        enabled = false
        val currentTask = task
        task = null
        currentTask?.cancel()
        activeCountdowns.remove(this)
        if (wasEnabled) {
            onStopped()
        }
    }

    fun reset() {
        timeLeft = totalTime
    }

    fun setRemainingTime(time: Int) {
        timeLeft = time.coerceIn(0, totalTime)
    }

    fun decreaseBy(time: Int) {
        require(time >= 0) { "time must not be negative" }
        if (!enabled) return
        timeLeft = (timeLeft - time).coerceAtLeast(0)
        onTick(timeLeft)
        if (timeLeft == 0 && isRunning) {
            finish()
        }
    }

    private fun advance() {
        if (!enabled) return
        timeLeft = (timeLeft - 1).coerceAtLeast(0)
        onTick(timeLeft)
        if (timeLeft == 0) {
            finish()
        }
    }

    private fun finish() {
        if (!enabled) return
        disable()
        onFinished()
    }

    protected open fun onStarted() = Unit

    protected open fun onStopped() = Unit

    protected open fun onTick(timeLeft: Int) = Unit

    protected abstract fun onFinished()

    companion object {
        private val activeCountdowns = CopyOnWriteArraySet<Countdown>()

        /**
         * Advances every running countdown to the next countdown that finishes.
         */
        @JvmStatic
        fun skipActive(): Boolean {
            val advanceBy = activeCountdowns.minOfOrNull { it.timeLeft } ?: return false
            activeCountdowns.toList().forEach { it.decreaseBy(advanceBy) }
            return true
        }
    }
}

enum class CountdownMessage(val key: String) {
    MINUTES("COUNTDOWN_MINUTES"),
    SECONDS("COUNTDOWN_SECONDS"),
    SECOND("COUNTDOWN_SECOND"),
}

data class CountdownMilestone(
    val message: CountdownMessage,
    val displayTime: Int,
)

object CountdownMilestones {
    @JvmStatic
    fun at(timeLeft: Int): CountdownMilestone? = when (timeLeft) {
        900, 600, 300, 180, 120 ->
            CountdownMilestone(CountdownMessage.MINUTES, timeLeft / 60)

        60, 30, 20, 15, 10, 5, 4, 3, 2 ->
            CountdownMilestone(CountdownMessage.SECONDS, timeLeft)

        1 ->
            CountdownMilestone(CountdownMessage.SECOND, timeLeft)

        else -> null
    }
}

/**
 * FightSystem's complete countdown behavior. Consumers bind their game-specific
 * transports while GameCore owns lifecycle, milestones, and presentation.
 */
abstract class StandardCountdown @JvmOverloads constructor(
    plugin: Plugin,
    totalTime: Int,
    private val presentation: CountdownPresentation,
    initialDelayTicks: Long = 20,
    periodTicks: Long = 20,
    showInitialValue: Boolean = true,
) : Countdown(
    plugin,
    totalTime,
    initialDelayTicks,
    periodTicks,
    showInitialValue,
) {
    final override fun onTick(timeLeft: Int) {
        presentation.update(timeLeft)
    }

    final override fun onFinished() {
        presentation.finished()
        countdownFinished()
    }

    protected abstract fun countdownFinished()
}

fun interface CountdownMessageSink {
    fun display(message: CountdownMessage, displayTime: Int)
}

fun interface CountdownSoundSink {
    fun play(pitch: Float)
}

/**
 * Complete standard presentation policy. Game modes only bind their actual
 * message, sound, and level transports.
 */
class CountdownPresentation constructor(
    private val messageSink: CountdownMessageSink,
    private val tickSoundSink: CountdownSoundSink?,
    private val finishedSoundSink: CountdownSoundSink?,
    private val levelSink: IntConsumer?,
    private val tickSoundOnMinutes: Boolean,
) {
    @JvmOverloads
    constructor(
        messageSink: CountdownMessageSink,
        soundSink: CountdownSoundSink? = null,
        levelSink: IntConsumer? = null,
    ) : this(messageSink, soundSink, soundSink, levelSink, false)

    fun update(timeLeft: Int) {
        CountdownMilestones.at(timeLeft)?.let {
            if (tickSoundOnMinutes || it.message != CountdownMessage.MINUTES) {
                tickSoundSink?.play(1.0f)
            }
            messageSink.display(it.message, it.displayTime)
        }
        levelSink?.accept(timeLeft)
    }

    fun finished() {
        finishedSoundSink?.play(2.0f)
    }
}
