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
import de.steamwar.network.packets.server.PingPacket;
import de.steamwar.sql.SteamwarUser;
import de.steamwar.sql.Team;
import de.steamwar.sql.UserPerm;
import de.steamwar.velocitycore.network.NetworkSender;
import de.steamwar.velocitycore.util.SteamwarPrefix;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.HoverEvent;

import java.util.Arrays;
import java.util.stream.Collectors;

public class ChatFormat {

    private ChatFormat() {}

    /**
     * Formats a message with the rank and team prefixes of the sender. The sender part ({@code <format>_SENDER})
     * shows the team of the sender on hover.
     */
    public static Component player(String format, Chatter receiver, Chatter sender, Chatter msgReceiver, String message) {
        SteamwarUser user = sender.user();
        UserPerm.Prefix prefix = user.prefix();

        String teamPrefix = "";
        if (user.hasPerm(UserPerm.TEAM) && useSwPrefix(user)) {
            teamPrefix = "§eS§8W ";
        } else if (user.getTeam() != 0) {
            Team team = Team.byId(user.getTeam());
            teamPrefix = "§" + team.getTeamColor() + team.getTeamKuerzel() + " ";
        }

        String chatColorCode = user.hasPerm(UserPerm.TEAM) ? "§f" : "§7";
        Object[] params = {
                user,
                msgReceiver == null ? receiver : msgReceiver,
                highlightMentions(message, chatColorCode, receiver),
                teamPrefix,
                "",
                prefix == UserPerm.emptyPrefix ? "§f" : prefix.getColorCode(),
                prefix.getChatPrefix().length() == 0 ? "§f" : prefix.getChatPrefix() + " ",
                chatColorCode};

        Component senderPart = receiver.parse(new Message(format + "_SENDER", params));
        if (user.getTeam() != 0) {
            Team team = Team.byId(user.getTeam());
            senderPart = senderPart.hoverEvent(HoverEvent.showText(receiver.parse(new Message("CHAT_HOVER_TEAM", team.getTeamName(), "§" + team.getTeamColor(), team.getTeamKuerzel()))));
        }
        return Component.text().append(senderPart).append(receiver.parse(new Message(format, params))).build();
    }

    private static boolean useSwPrefix(SteamwarUser user) {
        if (!user.hasPerm(UserPerm.TEAM)) {
            return false;
        }

        UserPerm.Prefix prefix = user.prefix();

        boolean hasTeamPrefix = user.getTeam() != 0;
        boolean hasSwPrefix = prefix != UserPerm.emptyPrefix;

        if (!hasSwPrefix) return false;
        if (!hasTeamPrefix) return true;

        return SteamwarPrefix.usesSWPrefix(user);
    }

    public static String highlightMentions(String message, String returnColor, Chatter player) {
        if (!message.contains("@")) return message;

        String mark = "@" + player.user().getUserName();
        return Arrays.stream(message.split(" ")).map(cur -> {
            if (cur.equalsIgnoreCase(mark) && player.getPlayer() != null) {
                NetworkSender.send(player.getPlayer(), new PingPacket(player.user().getId()));
                return "§e" + cur + returnColor;
            }
            return cur;
        }).collect(Collectors.joining(" "));
    }
}
