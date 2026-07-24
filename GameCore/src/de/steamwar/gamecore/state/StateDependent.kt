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

package de.steamwar.gamecore.state

import de.steamwar.gamecore.ArenaMode
import de.steamwar.gamecore.countdown.Countdown
import org.bukkit.command.CommandExecutor
import org.bukkit.event.HandlerList
import org.bukkit.event.Listener
import org.bukkit.plugin.Plugin
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.scheduler.BukkitTask
import java.util.concurrent.ConcurrentHashMap

interface IStateDependent<S : Enum<S>> {
    fun enabled(): Set<S>

    fun enable()

    fun disable()
}

abstract class StateDependent<S : Enum<S>> protected constructor(
    protected val lifecycle: GameStateMachine<S>,
    private val active: Boolean,
    private val enabledStates: Set<S>,
) : IStateDependent<S> {
    protected constructor(
        lifecycle: GameStateMachine<S>,
        modes: Set<ArenaMode>,
        arenaMode: ArenaMode,
        enabledStates: Set<S>,
    ) : this(lifecycle, arenaMode in modes, enabledStates)

    final override fun enabled(): Set<S> = enabledStates

    fun register() {
        if (active) lifecycle.registerStateDependent(this)
    }
}

open class OneShotStateDependent<S : Enum<S>>(
    lifecycle: GameStateMachine<S>,
    active: Boolean,
    enabledStates: Set<S>,
    private val runnable: Runnable,
) : StateDependent<S>(lifecycle, active, enabledStates) {
    constructor(
        lifecycle: GameStateMachine<S>,
        modes: Set<ArenaMode>,
        arenaMode: ArenaMode,
        enabledStates: Set<S>,
        runnable: Runnable,
    ) : this(lifecycle, arenaMode in modes, enabledStates, runnable)

    init {
        register()
    }

    override fun enable() = runnable.run()

    override fun disable() = Unit
}

open class StateDependentTask<S : Enum<S>>(
    lifecycle: GameStateMachine<S>,
    active: Boolean,
    enabledStates: Set<S>,
    private val plugin: Plugin,
    private val runnable: Runnable,
    private val delay: Long,
    private val period: Long,
) : StateDependent<S>(lifecycle, active, enabledStates) {
    constructor(
        lifecycle: GameStateMachine<S>,
        modes: Set<ArenaMode>,
        arenaMode: ArenaMode,
        enabledStates: Set<S>,
        plugin: Plugin,
        runnable: Runnable,
        delay: Long,
        period: Long,
    ) : this(lifecycle, arenaMode in modes, enabledStates, plugin, runnable, delay, period)

    private var task: BukkitTask? = null

    init {
        register()
    }

    override fun enable() {
        task?.cancel()
        task = plugin.server.scheduler.runTaskTimer(plugin, runnable, delay, period)
    }

    override fun disable() {
        task?.cancel()
        task = null
    }
}

open class StateDependentListener<S : Enum<S>>(
    lifecycle: GameStateMachine<S>,
    active: Boolean,
    enabledStates: Set<S>,
    private val plugin: Plugin,
    private val listener: Listener,
) : StateDependent<S>(lifecycle, active, enabledStates) {
    constructor(
        lifecycle: GameStateMachine<S>,
        modes: Set<ArenaMode>,
        arenaMode: ArenaMode,
        enabledStates: Set<S>,
        plugin: Plugin,
        listener: Listener,
    ) : this(lifecycle, arenaMode in modes, enabledStates, plugin, listener)

    init {
        register()
    }

    override fun enable() {
        plugin.server.pluginManager.registerEvents(listener, plugin)
    }

    override fun disable() {
        HandlerList.unregisterAll(listener)
    }
}

open class StateDependentCommand<S : Enum<S>>(
    lifecycle: GameStateMachine<S>,
    active: Boolean,
    enabledStates: Set<S>,
    plugin: JavaPlugin,
    name: String,
    private val executor: CommandExecutor,
    private val unavailable: CommandExecutor,
) : StateDependent<S>(lifecycle, active, enabledStates) {
    private val command = requireNotNull(plugin.getCommand(name)) {
        "Command '$name' is not declared by ${plugin.name}"
    }

    init {
        disable()
        register()
    }

    override fun enable() {
        command.setExecutor(executor)
    }

    override fun disable() {
        command.setExecutor(unavailable)
    }
}

open class StateDependentCountdown<S : Enum<S>>(
    lifecycle: GameStateMachine<S>,
    active: Boolean,
    enabledStates: Set<S>,
    open val countdown: Countdown,
) : StateDependent<S>(lifecycle, active, enabledStates) {
    init {
        register()
    }

    override fun enable() {
        mainCountdowns[lifecycle] = countdown
        countdown.enable()
    }

    override fun disable() {
        countdown.disable()
        mainCountdowns.remove(lifecycle, countdown)
    }

    companion object {
        private val mainCountdowns = ConcurrentHashMap<GameStateMachine<*>, Countdown>()

        @JvmStatic
        fun getMainCountdown(lifecycle: GameStateMachine<*>): Countdown? =
            mainCountdowns[lifecycle]
    }
}
