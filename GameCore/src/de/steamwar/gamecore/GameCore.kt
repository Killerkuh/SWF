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

package de.steamwar.gamecore

import org.bukkit.plugin.java.JavaPlugin

/**
 * Runtime boundary for code shared by the SteamWar game modes.
 *
 * GameCore intentionally has no game lifecycle of its own. Depending plugins
 * provide the concrete teams, states, messages and win effects.
 */
class GameCore : JavaPlugin()
