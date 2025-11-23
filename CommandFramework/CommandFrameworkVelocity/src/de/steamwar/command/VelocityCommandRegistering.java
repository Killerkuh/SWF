/*
 * This file is a part of the SteamWar software.
 *
 * Copyright (C) 2023  SteamWar.de-Serverteam
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.command;

import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.proxy.Velocity;
import lombok.experimental.UtilityClass;
import net.md_5.bungee.api.plugin.Plugin;

@UtilityClass
class VelocityCommandRegistering {

    private static final Plugin plugin = ProxyServer.getInstance().getPluginManager().getPlugins().iterator().next();

    static void unregister(SimpleCommand command) {
        VelocityCommandFrameworkPlugin.getProxy().
        ProxyServer.getInstance().getPluginManager().unregisterCommand(command);
    }

    static void register(SimpleCommand command) {
        ProxyServer.getInstance().getPluginManager().registerCommand(plugin, command);
    }
}