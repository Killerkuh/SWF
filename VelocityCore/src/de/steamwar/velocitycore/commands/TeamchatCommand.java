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
import de.steamwar.messages.PlayerChatter;
import de.steamwar.velocitycore.chat.ChatChannel;
import de.steamwar.velocitycore.chat.ChatManager;

@Linked
public class TeamchatCommand extends SWCommand {

    public TeamchatCommand() {
        super("tc", "teamchat");
    }

    @Register(description = "TC_USAGE")
    public void genericCommand(Chatter sender, String... args) {
        int team = sender.user().getTeam();
        if (team == 0) {
            sender.system("TC_NO_TEAM");
            return;
        }

        ChatChannel channel = ChatManager.team(team);
        if (args.length > 0) {
            channel.send(sender, String.join(" ", args));
        } else if (sender instanceof PlayerChatter player) {
            ChatManager.switchTo(player, channel);
        } else {
            sender.system("TC_USAGE");
        }
    }
}
