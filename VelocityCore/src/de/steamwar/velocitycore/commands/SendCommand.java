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

package de.steamwar.velocitycore.commands;

import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.velocitypowered.api.proxy.server.ServerInfo;
import de.steamwar.command.PreviousArguments;
import de.steamwar.command.SWCommand;
import de.steamwar.command.TypeMapper;
import de.steamwar.messages.Chatter;
import de.steamwar.persistent.Subserver;
import de.steamwar.sql.SteamwarUser;
import de.steamwar.sql.UserPerm;
import de.steamwar.velocitycore.VelocityCore;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class SendCommand extends SWCommand {

    public SendCommand() {
        super("send", UserPerm.TEAM);
    }

    @Register
    public void sendToServer(Chatter sender, Player send, RegisteredServer server) {
        send.createConnectionRequest(server).fireAndForget();
    }

    @ClassMapper(value = RegisteredServer.class, local = true)
    public TypeMapper<RegisteredServer> subserverTypeMapper() {
        return new TypeMapper<>() {
            @Override
            public RegisteredServer map(Chatter sender, PreviousArguments previousArguments, String s) {
                for (RegisteredServer registeredServer : VelocityCore.getProxy().getAllServers()) {
                    if (registeredServer.getServerInfo().getName().equals(s)) {
                        return registeredServer;
                    }
                }
                return null;
            }

            @Override
            public Collection<String> tabCompletes(Chatter sender, PreviousArguments previousArguments, String s) {
                SteamwarUser user = sender.user();
                List<String> tabCompletes = new ArrayList<>();
                for (RegisteredServer registeredServer : VelocityCore.getProxy().getAllServers()) {
                    ServerInfo serverInfo = registeredServer.getServerInfo();
                    String name = serverInfo.getName();
                    if (name.contains(" ")) continue;

                    Subserver subserver = Subserver.getSubserver(serverInfo);
                    if (subserver == null) {
                        tabCompletes.add(name);
                        continue;
                    }

                    switch (subserver.getType()) {
                        case ARENA:
                            if (user.hasPerm(UserPerm.MODERATION) || user.hasPerm(UserPerm.ADMINISTRATION)) {
                                tabCompletes.add(name);
                            }
                            break;
                        case BUILDER:
                            if (user.hasPerm(UserPerm.BUILD)) {
                                tabCompletes.add(name);
                            }
                            break;
                        default:
                            break;
                    }
                }
                return tabCompletes;
            }
        };
    }
}
