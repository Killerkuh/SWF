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
import de.steamwar.sql.UserPerm;
import net.kyori.adventure.text.Component;

import java.util.Arrays;
import java.util.stream.Stream;

public class AlertChannel extends ChatChannel {

    @Override
    public boolean switchable() {
        return false;
    }

    @Override
    public Message tag(Chatter receiver) {
        return new Message("CHAT_CHANNEL_ALERT");
    }

    @Override
    public Stream<Chatter> readers() {
        return Arrays.stream(Chatter.broadcast().getChatters());
    }

    @Override
    public boolean canWrite(Chatter sender) {
        if (!sender.user().hasPerm(UserPerm.MODERATION)) {
            sender.system("CHAT_NO_WRITE");
            return false;
        }
        return true;
    }

    @Override
    protected Component format(Chatter receiver, Chatter sender, String message) {
        return receiver.parse(true, new Message("ALERT", message.replace('&', '§')));
    }

    /**
     * Alerts are system messages: they are shown even with hidden chat and bypass the chat filter.
     */
    @Override
    public void send(Chatter sender, String message, boolean mirror) {
        if (!canWrite(sender)) return;

        readers().forEach(reader -> reader.sendMessage(format(reader, sender, message)));
    }
}
