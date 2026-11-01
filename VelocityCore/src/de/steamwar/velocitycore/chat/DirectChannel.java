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

import com.velocitypowered.api.proxy.Player;
import de.steamwar.messages.Chatter;
import de.steamwar.messages.Message;
import de.steamwar.sql.AuditLog;
import de.steamwar.sql.IgnoreSystem;
import de.steamwar.sql.SteamwarUser;
import de.steamwar.velocitycore.VelocityCore;
import net.kyori.adventure.text.Component;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static de.steamwar.persistent.Storage.lastChats;

/**
 * A temporary channel between two players, closed as soon as one of them goes offline.
 */
public class DirectChannel extends ChatChannel {

    private static final int SELF_ANSWERS = 5;

    private final UUID first;
    private final UUID second;

    DirectChannel(UUID first, UUID second) {
        this.first = first;
        this.second = second;
    }

    public boolean contains(UUID uuid) {
        return first.equals(uuid) || second.equals(uuid);
    }

    public UUID partner(UUID uuid) {
        return first.equals(uuid) ? second : first;
    }

    @Override
    public Message tag(Chatter receiver) {
        return new Message("CHAT_CHANNEL_MSG", SteamwarUser.get(partner(receiver.user().getUUID())));
    }

    @Override
    public boolean switchable() {
        return false;
    }

    @Override
    protected Message icon(Chatter receiver) {
        return new Message("CHAT_ICON_MSG");
    }

    @Override
    protected String suggestion(Chatter receiver) {
        return "/msg " + SteamwarUser.get(partner(receiver.user().getUUID())).getUserName() + " ";
    }

    @Override
    public Stream<Chatter> readers() {
        return Stream.of(first, second)
                .map(uuid -> VelocityCore.getProxy().getPlayer(uuid).orElse(null))
                .filter(player -> player != null)
                .map(Chatter::of);
    }

    @Override
    public boolean canWrite(Chatter sender) {
        UUID partner = partner(sender.user().getUUID());
        if (VelocityCore.getProxy().getPlayer(partner).isEmpty()) {
            sender.system("MSG_OFFLINE");
            return false;
        }

        if (IgnoreSystem.isIgnored(partner, sender.user().getUUID())) {
            sender.system("MSG_IGNORED");
            return false;
        }
        return true;
    }

    @Override
    protected Component format(Chatter receiver, Chatter sender, String message) {
        SteamwarUser partner = SteamwarUser.get(partner(sender.user().getUUID()));
        return Component.text()
                .append(ChatFormat.withPlayerInfo(receiver, sender.user(), receiver.parse(new Message("CHAT_MSG_SENDER", sender.user()))))
                .append(receiver.parse(new Message("CHAT_MSG_SEPARATOR")))
                .append(ChatFormat.withPlayerInfo(receiver, partner, receiver.parse(new Message("CHAT_MSG_RECEIVER", partner))))
                .append(Component.text(" "))
                .append(receiver.parse(new Message("CHAT_MSG", ChatFormat.highlightMentions(message, "§7", receiver))))
                .build();
    }

    @Override
    protected boolean delivered(Chatter sender, String message, boolean mirror) {
        Player senderPlayer = VelocityCore.getProxy().getPlayer(sender.user().getUUID()).orElse(null);
        Player partnerPlayer = VelocityCore.getProxy().getPlayer(partner(sender.user().getUUID())).orElse(null);
        if (senderPlayer != null && partnerPlayer != null) {
            lastChats.put(senderPlayer, partnerPlayer);
            lastChats.put(partnerPlayer, senderPlayer);
        }

        if (first.equals(second)) {
            // Easter egg: messaging yourself gets an answer from your other self instead of "nobody receives your message"
            Message answer = new Message("CHAT_MSG_SELF_" + (ThreadLocalRandom.current().nextInt(SELF_ANSWERS) + 1));
            VelocityCore.schedule(() -> sender.sendMessage(Component.text()
                    .append(iconComponent(sender, iconColor()))
                    .append(Component.text(" "))
                    .append(format(sender, sender, sender.parseToLegacy(answer)))
                    .build())).delay(10, TimeUnit.SECONDS).schedule();
            return true;
        }
        return false;
    }

    @Override
    public void audit(SteamwarUser sender, String message) {
        AuditLog.createSensitiveCommand(AuditLog.SERVER_NAME_VELOCITY, null, sender, "/msg " + SteamwarUser.get(partner(sender.getUUID())).getUserName() + " " + message);
    }
}
