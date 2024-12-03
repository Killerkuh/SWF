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

package de.steamwar.command.mapper;

import de.steamwar.command.VelocityTypeMapper;
import de.steamwar.command.PreviousArguments;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.connection.ProxiedPlayer;

import java.util.Collection;
import java.util.stream.Collectors;

public class ProxiedPlayerMapper implements VelocityTypeMapper<ProxiedPlayer> {

    @Override
    public ProxiedPlayer map(CommandSender sender, PreviousArguments previousArguments, String s) {
        return ProxyServer.getInstance().getPlayer(s);
    }

    @Override
    public Collection<String> tabComplete(CommandSender sender, PreviousArguments previousArguments, String s) {
        return ProxyServer.getInstance().getPlayers().stream()
                .map(ProxiedPlayer::getName)
                .collect(Collectors.toList());
    }
}
