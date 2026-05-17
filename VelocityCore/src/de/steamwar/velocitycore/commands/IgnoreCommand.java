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

package de.steamwar.velocitycore.commands;

import de.steamwar.command.SWCommand;
import de.steamwar.linkage.Linked;
import de.steamwar.messages.Chatter;
import de.steamwar.sql.IgnoreSystem;
import de.steamwar.sql.SteamwarUser;

@Linked
public class IgnoreCommand extends SWCommand {

    public IgnoreCommand() {
        super("ignore");
    }

    @Register(description = "USAGE_IGNORE")
    public void genericCommand(Chatter player, @ErrorMessage("UNKNOWN_PLAYER") SteamwarUser target) {
        SteamwarUser user = player.user();

        if (target.equals(user)) {
            player.system("IGNORE_YOURSELF");
            return;
        }
        if (IgnoreSystem.isIgnored(user, target)) {
            player.system("IGNORE_ALREADY");
            return;
        }

        IgnoreSystem.ignore(user, target);
        player.system("IGNORE_MESSAGE", target);
    }
}
