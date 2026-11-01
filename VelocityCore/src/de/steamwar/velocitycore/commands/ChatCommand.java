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


package de.steamwar.velocitycore.commands;

import de.steamwar.command.PreviousArguments;
import de.steamwar.command.SWCommand;
import de.steamwar.command.TypeMapper;
import de.steamwar.command.TypeValidator;
import de.steamwar.linkage.Linked;
import de.steamwar.messages.Chatter;
import de.steamwar.messages.PlayerChatter;
import de.steamwar.sql.UserPerm;
import de.steamwar.velocitycore.chat.ChatChannel;
import de.steamwar.velocitycore.chat.ChatManager;
import de.steamwar.velocitycore.chat.LocalChannel;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Linked
public class ChatCommand extends SWCommand {

    public ChatCommand() {
        super("chat");
    }

    @Register(description = "CHAT_USAGE")
    public void current(PlayerChatter sender) {
        ChatManager.notifyDefault(sender, ChatManager.getDefault(sender));
    }

    @Register
    public void switchTo(PlayerChatter sender, ChatChannel channel) {
        ChatManager.switchTo(sender, channel);
    }

    @Register
    public void joinOrLeave(PlayerChatter sender, ChatChannel channel, @StaticValue(value = {"leave", "join"}, allowISE = true) boolean join) {
        if (join) {
            ChatManager.join(sender, channel);
        } else {
            ChatManager.leave(sender, channel);
        }
    }

    @Register
    public void write(PlayerChatter sender, ChatChannel channel, @ErrorMessage(value = "CHAT_USAGE", allowEAs = false) String... message) {
        channel.send(sender, String.join(" ", message));
    }

    @Register(value = "arenas", description = "CHAT_ARENAS_USAGE")
    public void arenas(@Validator("moderator") PlayerChatter sender, @StaticValue(value = {"leave", "join"}, allowISE = true) boolean join) {
        ChatManager.setReadAllArenas(sender, join);
    }

    @Validator(value = "moderator", local = true)
    public TypeValidator<PlayerChatter> moderatorValidator() {
        return (sender, value, messageSender) -> !messageSender.send(!value.user().hasPerm(UserPerm.MODERATION), "CHAT_NO_WRITE");
    }

    @ClassMapper(value = ChatChannel.class, local = true)
    public TypeMapper<ChatChannel> channelTypeMapper() {
        return new TypeMapper<>() {
            @Override
            public ChatChannel map(Chatter sender, PreviousArguments previousArguments, String s) {
                return switch (s.toLowerCase()) {
                    case "global" -> ChatManager.getGlobal();
                    case "local" -> sender.getPlayer() == null ? null : ChatManager.currentLocal(sender.getPlayer());
                    case "fight" -> onArena(sender) ? ChatManager.currentLocal(sender.getPlayer()) : null;
                    case "team", "tc" -> sender.user().getTeam() != 0 ? ChatManager.team(sender.user().getTeam()) : null;
                    case "serverteam", "stc" -> sender.user().hasPerm(UserPerm.TEAM) ? ChatManager.getServerTeam() : null;
                    default -> arena(sender, s);
                };
            }

            @Override
            public boolean validate(Chatter sender, ChatChannel value, MessageSender messageSender) {
                return !messageSender.send(value == null, "CHAT_CHANNEL_UNKNOWN");
            }

            @Override
            public Collection<String> tabCompletes(Chatter sender, PreviousArguments previousArguments, String s) {
                // On arenas the local chat is the fight chat
                List<String> channels = new ArrayList<>(List.of("global", onArena(sender) ? "fight" : "local"));
                if (sender.user().getTeam() != 0) channels.add("team");
                if (sender.user().hasPerm(UserPerm.TEAM)) channels.add("serverteam");
                if (sender.user().hasPerm(UserPerm.MODERATION)) {
                    ChatManager.fightServers().map(server -> server.getServerInfo().getName()).forEach(channels::add);
                }
                return channels;
            }
        };
    }

    private static boolean onArena(Chatter sender) {
        if (sender.getPlayer() == null) return false;

        LocalChannel local = ChatManager.currentLocal(sender.getPlayer());
        return local != null && local.isArena();
    }

    /**
     * Moderators can address the fight chat of every fight server by its server name.
     */
    private static ChatChannel arena(Chatter sender, String name) {
        if (!sender.user().hasPerm(UserPerm.MODERATION)) return null;

        return ChatManager.fightServers()
                .filter(server -> server.getServerInfo().getName().equalsIgnoreCase(name))
                .findFirst()
                .map(ChatManager::local)
                .orElse(null);
    }
}
