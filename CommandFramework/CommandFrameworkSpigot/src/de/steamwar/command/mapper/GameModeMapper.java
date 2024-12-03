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

import de.steamwar.command.PreviousArguments;
import de.steamwar.command.SpigotTypeMapper;
import org.bukkit.GameMode;
import org.bukkit.command.CommandSender;

import java.util.Arrays;
import java.util.Collection;

public class GameModeMapper implements SpigotTypeMapper<GameMode> {

    @Override
    public GameMode map(CommandSender sender, PreviousArguments previousArguments, String s) {
        s = s.toLowerCase();
        if (s.equals("s") || s.equals("survival") || s.equals("0")) return GameMode.SURVIVAL;
        if (s.equals("c") || s.equals("creative") || s.equals("1")) return GameMode.CREATIVE;
        if (s.equals("sp") || s.equals("spectator") || s.equals("3")) return GameMode.SPECTATOR;
        if (s.equals("a") || s.equals("adventure") || s.equals("2")) return GameMode.ADVENTURE;
        return null;
    }

    @Override
    public Collection<String> tabComplete(CommandSender sender, PreviousArguments previousArguments, String s) {
        return Arrays.asList("s", "survival", "0", "c", "creative", "1", "sp", "spectator", "3", "a", "adventure", "2");
    }
}
