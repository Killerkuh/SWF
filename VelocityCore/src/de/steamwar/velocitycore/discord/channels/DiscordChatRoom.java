/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2025 SteamWar.de-Serverteam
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

package de.steamwar.velocitycore.discord.channels;

import de.steamwar.messages.Chatter;
import de.steamwar.sql.Punishment;
import de.steamwar.sql.SteamwarUser;
import de.steamwar.velocitycore.chat.ChatChannel;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;

public class DiscordChatRoom extends DiscordChannel {

    private final ChatChannel target;

    public DiscordChatRoom(String channel, ChatChannel target, int maxNumberOfWebhooks) {
        super(channel, maxNumberOfWebhooks);
        this.target = target;
    }

    @Override
    public void received(MessageReceivedEvent event) {
        SteamwarUser user = SteamwarUser.get(event.getAuthor().getIdLong());
        if (user == null || event.getMessage().getContentRaw().length() > 250 || user.isPunished(Punishment.PunishmentType.Ban) || user.isPunished(Punishment.PunishmentType.Mute)) {
            event.getMessage().delete().queue();
            return;
        }

        target.send(Chatter.of(user.getUUID(), true), event.getMessage().getContentDisplay().replace('§', '&').replace('\n', ' '), false);
    }
}
