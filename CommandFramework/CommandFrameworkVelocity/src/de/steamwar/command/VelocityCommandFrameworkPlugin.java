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

package de.steamwar.command;

import com.google.inject.Inject;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.proxy.ProxyServer;

import java.util.logging.Logger;

@Plugin(
        id = "commandframework",
        name = "CommandFramework"
)
public class VelocityCommandFrameworkPlugin {

    private static VelocityCommandFrameworkPlugin instance;

    public static VelocityCommandFrameworkPlugin getInstance() {
        return instance;
    }

    public static ProxyServer getProxy() {
        return instance.proxyServer;
    }

    public static Logger getLogger() {
        return instance.logger;
    }

    private final ProxyServer proxyServer;
    private final Logger logger;

    @Inject
    public VelocityCommandFrameworkPlugin(ProxyServer proxyServer, Logger logger) {
        instance = this;
        this.proxyServer = proxyServer;
        this.logger  = logger;
    }
}
