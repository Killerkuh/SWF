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

package de.steamwar.command;

import lombok.experimental.UtilityClass;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.SimpleCommandMap;
import org.bukkit.craftbukkit.CraftServer;

import java.util.Map;

@UtilityClass
class CommandRegistering {

    private static final SimpleCommandMap commandMap;
    private static final Map<String, Command> knownCommandMap;

    static {
        commandMap = ((CraftServer) Bukkit.getServer()).getCommandMap();
        knownCommandMap = commandMap.getKnownCommands();
    }

    static void unregister(Command command) {
        knownCommandMap.remove(command.getName());
        command.getAliases().forEach(knownCommandMap::remove);
        command.unregister(commandMap);
    }

    static void register(Command command) {
        commandMap.register("steamwar", command);
    }
}
