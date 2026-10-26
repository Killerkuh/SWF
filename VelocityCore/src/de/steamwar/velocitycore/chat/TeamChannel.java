/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2026 SteamWar.de-Serverteam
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


package de.steamwar.velocitycore.chat;

import de.steamwar.messages.Chatter;
import de.steamwar.messages.Message;
import de.steamwar.sql.AuditLog;
import de.steamwar.sql.SteamwarUser;
import de.steamwar.velocitycore.commands.StreamingCommand;
import lombok.Getter;
import net.kyori.adventure.text.Component;

import java.util.stream.Stream;

public class TeamChannel extends ChatChannel {

    @Getter
    private final int team;

    TeamChannel(int team) {
        this.team = team;
    }

    @Override
    public String persistId() {
        return "team";
    }

    @Override
    public Message tag(Chatter receiver) {
        return new Message("CHAT_CHANNEL_TEAM");
    }

    @Override
    protected String iconColor() {
        return "§e";
    }

    @Override
    protected Message icon(Chatter receiver) {
        return new Message("CHAT_ICON_TEAM");
    }

    @Override
    protected String suggestion(Chatter receiver) {
        return "/tc ";
    }

    @Override
    public Stream<Chatter> readers() {
        return Chatter.allPlayers()
                .map(Chatter::of)
                .filter(chatter -> chatter.user().getTeam() == team)
                .filter(StreamingCommand::isNotStreaming)
                .filter(chatter -> ChatManager.reads(chatter, persistId()))
                .map(Chatter.class::cast);
    }

    @Override
    public boolean canWrite(Chatter sender) {
        if (sender.user().getTeam() != team) {
            sender.system("TC_NO_TEAM");
            return false;
        }
        return true;
    }

    @Override
    protected Component format(Chatter receiver, Chatter sender, String message) {
        return ChatFormat.player("CHAT_TEAM", receiver, sender, null, message);
    }

    @Override
    public void audit(SteamwarUser sender, String message) {
        AuditLog.createSensitiveCommand(AuditLog.SERVER_NAME_VELOCITY, null, sender, "/tc " + message);
    }
}
