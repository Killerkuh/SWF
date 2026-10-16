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
import de.steamwar.velocitycore.discord.DiscordBot;
import net.kyori.adventure.text.Component;

import java.util.stream.Stream;

public class GlobalChannel extends ChatChannel {

    @Override
    public String persistId() {
        return "global";
    }

    @Override
    public Message tag(Chatter receiver) {
        return new Message("CHAT_CHANNEL_GLOBAL");
    }

    @Override
    protected Message icon(Chatter receiver) {
        return new Message("CHAT_ICON_GLOBAL");
    }

    @Override
    protected String suggestion(Chatter receiver) {
        return "/global ";
    }

    @Override
    public Stream<Chatter> readers() {
        return Stream.concat(Stream.of(Chatter.console()), Chatter.allPlayers().filter(ChatManager::readsGlobal).map(Chatter::of).filter(chatter -> ChatManager.reads(chatter, persistId())));
    }

    @Override
    public boolean canWrite(Chatter sender) {
        return true;
    }

    @Override
    protected Component format(Chatter receiver, Chatter sender, String message) {
        return ChatFormat.player("CHAT_GLOBAL", receiver, sender, null, message);
    }

    @Override
    protected boolean delivered(Chatter sender, String message, boolean mirror) {
        if (mirror) {
            DiscordBot.withBot(bot -> bot.getIngameChat().sendMessage(format(bot.getIngameChat(), sender, message)));
        }
        return true;
    }
}
