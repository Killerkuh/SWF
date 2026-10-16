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
import de.steamwar.sql.UserPerm;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.HoverEvent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;

public abstract class ChatChannel {

    /**
     * @return the id under which this channel is stored as default channel of a player, null if it cannot be stored
     */
    public String persistId() {
        return null;
    }

    public boolean switchable() {
        return true;
    }

    /**
     * @return the channel name shown in channel related system messages
     */
    public abstract Message tag(Chatter receiver);

    /**
     * @return the text shown when hovering the channel icon
     */
    public Message hover(Chatter receiver) {
        return tag(receiver);
    }

    /**
     * @return the icon always shown in front of messages of this channel, null if the message format already shows the channel.
     * The icon is highlighted if this is the default channel of the receiver.
     */
    protected Message icon(Chatter receiver) {
        return null;
    }

    public abstract Stream<Chatter> readers();

    /**
     * Checks if the sender is allowed to write into this channel and informs the sender otherwise.
     */
    public abstract boolean canWrite(Chatter sender);

    protected abstract Component format(Chatter receiver, Chatter sender, String message);

    /**
     * Called after a message was delivered to all readers.
     *
     * @param mirror false if the message originates from the mirror of this channel and should not be sent back
     * @return true if the message was delivered to a receiver outside the game
     */
    protected boolean delivered(Chatter sender, String message, boolean mirror) {
        return false;
    }

    public void audit(SteamwarUser sender, String message) {
        AuditLog.createChat(AuditLog.SERVER_NAME_VELOCITY, null, sender, message);
    }

    public void send(Chatter sender, String message) {
        send(sender, message, true);
    }

    public void send(Chatter sender, String message, boolean mirror) {
        if (!canWrite(sender)) return;

        SteamwarUser user = sender.user();
        String coloredMessage = user.hasPerm(UserPerm.COLOR_CHAT) ? message.replace('&', '§') : message;
        if (ChatFilter.filtered(sender, coloredMessage)) return;

        Map<Integer, Chatter> receivers = new LinkedHashMap<>();
        readers().forEach(reader -> receivers.putIfAbsent(reader.user().getId(), reader));
        receivers.putIfAbsent(user.getId(), sender);

        boolean noReceiver = true;
        for (Chatter receiver : receivers.values()) {
            if (!receiver.chatShown()) continue;

            Component msg = format(receiver, sender, coloredMessage);
            Message icon = icon(receiver);
            if (icon != null) {
                Component iconComponent = receiver.parse(new Message("CHAT_ICON", ChatManager.getDefault(receiver) == this ? "§e" : "§7", icon))
                        .hoverEvent(HoverEvent.showText(receiver.parse(hover(receiver))));
                msg = Component.text().append(iconComponent).append(Component.text(" ")).append(msg).build();
            }
            receiver.sendMessage(msg);

            if (receiver.user().getId() != user.getId()) noReceiver = false;
        }

        if (!delivered(sender, coloredMessage, mirror) && noReceiver) {
            sender.system("CHAT_NO_RECEIVER");
        }
    }
}
