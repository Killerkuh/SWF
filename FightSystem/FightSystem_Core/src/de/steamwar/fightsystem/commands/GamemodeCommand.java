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

package de.steamwar.fightsystem.commands;

import de.steamwar.fightsystem.ArenaMode;
import de.steamwar.fightsystem.Config;
import de.steamwar.fightsystem.states.FightState;
import de.steamwar.linkage.Linked;
import de.steamwar.sql.SteamwarUser;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

@Linked
public class GamemodeCommand extends FightSWCommand {

    public GamemodeCommand() {
        super(ArenaMode.TestOrReferee, FightState.All, "gamemode", "gm");
    }

    @Override
    protected boolean hasPerm(Player player, SteamwarUser user) {
        return Config.test() || Config.isReferee(player);
    }

    @Register(description = "GAMEMODE_HELP")
    public void execute(@Validator Player player, GameMode gameMode) {
        player.setGameMode(gameMode);
    }
}
