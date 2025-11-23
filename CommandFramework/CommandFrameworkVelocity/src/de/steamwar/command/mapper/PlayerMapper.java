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

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;
import de.steamwar.command.PreviousArguments;
import de.steamwar.command.VelocityCommandFrameworkPlugin;
import de.steamwar.command.VelocityTypeMapper;

import java.util.Collection;
import java.util.stream.Collectors;

public class PlayerMapper implements VelocityTypeMapper<Player> {

    @Override
    public Player map(CommandSource sender, PreviousArguments previousArguments, String s) {
        return VelocityCommandFrameworkPlugin.getProxy().getPlayer(s).orElse(null);
    }

    @Override
    public Collection<String> tabComplete(CommandSource sender, PreviousArguments previousArguments, String s) {
        return VelocityCommandFrameworkPlugin.getProxy().getAllPlayers()
                .stream()
                .map(Player::getUsername)
                .collect(Collectors.toList());
    }
}
