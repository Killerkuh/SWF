/* 
    This file is a part of the SteamWar software.
    
    Copyright (C) 2020  SteamWar.de-Serverteam

    This program is free software: you can redistribute it and/or modify
    it under the terms of the GNU Affero General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    (at your option) any later version.

    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
    GNU Affero General Public License for more details.

    You should have received a copy of the GNU Affero General Public License
    along with this program.  If not, see <https://www.gnu.org/licenses/>.
*/

package de.steamwar.velocitycore.commands;

import com.velocitypowered.api.proxy.server.RegisteredServer;
import de.steamwar.velocitycore.VelocityCore;
import de.steamwar.command.SWCommand;
import de.steamwar.messages.PlayerChatter;

public class ServerSwitchCommand extends SWCommand {

    private final RegisteredServer server;

    public ServerSwitchCommand(String cmd, String name, String... aliases) {
        super(cmd, null, aliases);
        server = VelocityCore.getProxy().getServer(name).orElseThrow();
    }

    @Register
    public void genericCommand(PlayerChatter sender) {
        sender.getPlayer().createConnectionRequest(server).fireAndForget();
    }
}
