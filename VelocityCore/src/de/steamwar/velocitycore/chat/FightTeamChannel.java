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

import com.velocitypowered.api.proxy.server.RegisteredServer;
import de.steamwar.messages.Chatter;
import de.steamwar.messages.Message;
import de.steamwar.network.packets.common.FightInfoPacket;
import de.steamwar.sql.AuditLog;
import de.steamwar.sql.SteamwarUser;
import lombok.Getter;
import net.kyori.adventure.text.Component;

import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

/**
 * The team chat of the blue or red team of a fight.
 */
public class FightTeamChannel extends ChatChannel {

    @Getter
    private final RegisteredServer server;
    private final boolean blue;

    FightTeamChannel(RegisteredServer server, boolean blue) {
        this.server = server;
        this.blue = blue;
    }

    @Override
    public boolean switchable() {
        return false;
    }

    private List<Integer> members() {
        FightInfoPacket info = ChatManager.getFightInfo(server);
        if (info == null) return Collections.emptyList();
        return blue ? info.getBluePlayers() : info.getRedPlayers();
    }

    private String teamName() {
        FightInfoPacket info = ChatManager.getFightInfo(server);
        if (info == null) return "";
        return blue ? info.getBlueName() : info.getRedName();
    }

    public boolean isMember(Chatter chatter) {
        return members().contains(chatter.user().getId());
    }

    @Override
    public Message tag(Chatter receiver) {
        return new Message("CHAT_CHANNEL_FIGHT_TEAM", server.getServerInfo().getName(), teamName());
    }

    @Override
    protected Message icon(Chatter receiver) {
        String teamName = teamName();
        String color = teamName.length() >= 2 && teamName.charAt(0) == '§' ? teamName.substring(0, 2) : "§7";
        if (ChatManager.onServer(receiver, server)) {
            return new Message("CHAT_ICON_FIGHT_TEAM", color);
        }
        return new Message("CHAT_ICON_FIGHT_TEAM_FOREIGN", color, server.getServerInfo().getName());
    }

    @Override
    protected String suggestion(Chatter receiver) {
        // Messages starting with '+' go into the fight team chat while writing into the fight chat
        return ChatManager.onServer(receiver, server) ? "+" : null;
    }

    @Override
    public Stream<Chatter> readers() {
        List<Integer> members = members();
        return Stream.concat(
                server.getPlayersConnected().stream().map(Chatter::of).filter(chatter -> members.contains(chatter.user().getId())),
                ChatManager.spies(server));
    }

    @Override
    public boolean canWrite(Chatter sender) {
        if (!isMember(sender) || !ChatManager.onServer(sender, server)) {
            sender.system("CHAT_FIGHT_NO_TEAM");
            return false;
        }
        return true;
    }

    @Override
    protected Component format(Chatter receiver, Chatter sender, String message) {
        return ChatFormat.fight(receiver, server, sender, teamName(), "CHAT_FIGHT_PARTICIPANT_SENDER", "CHAT_FIGHT_TEAM", ChatFormat.highlightMentions(message, "§f", receiver));
    }

    @Override
    public void audit(SteamwarUser sender, String message) {
        AuditLog.createChat(server.getServerInfo().getName(), null, sender, "+" + message);
    }
}
