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

import java.util.Collections
import java.util.LinkedHashMap
import java.util.concurrent.CopyOnWriteArrayList

fun interface GameStateListener<S : Enum<S>> {
    fun onStateChange(oldState: S, newState: S)
}

/**
 * Small state holder used by game modes instead of duplicating listener lists
 * and transition notification code.
 */
class GameStateMachine<S : Enum<S>>(initialState: S) {
    private val listeners = CopyOnWriteArrayList<GameStateListener<S>>()
    private val stateDependents = LinkedHashMap<IStateDependent<S>, Boolean>()

    @Volatile
    var currentState: S = initialState
        private set

    val stateDependentFeatures: Map<IStateDependent<S>, Boolean>
        get() = Collections.unmodifiableMap(LinkedHashMap(stateDependents))

    fun registerStateDependent(stateDependent: IStateDependent<S>) {
        if (stateDependent.enabled().isEmpty()) return
        val enabled = currentState in stateDependent.enabled()
        stateDependents[stateDependent] = enabled
        if (enabled) stateDependent.enable()
    }

    fun transitionTo(newState: S) {
        val oldState = currentState
        if (oldState == newState) return
        currentState = newState

        stateDependents.entries.toList().forEach { (feature, wasEnabled) ->
            val shouldBeEnabled = newState in feature.enabled()
            if (shouldBeEnabled && !wasEnabled) {
                feature.enable()
                stateDependents[feature] = true
            } else if (!shouldBeEnabled && wasEnabled) {
                feature.disable()
                stateDependents[feature] = false
            }
        }

        listeners.forEach { it.onStateChange(oldState, newState) }
    }

    fun reset(initialState: S) {
        transitionTo(initialState)
    }

    fun addListener(listener: GameStateListener<S>) {
        listeners.add(listener)
    }

    fun removeListener(listener: GameStateListener<S>) {
        listeners.remove(listener)
    }
}
