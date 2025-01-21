/*
 *     This file is a part of the SteamWar software.
 *
 *     Copyright (C) 2025  SteamWar.de-Serverteam
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU Affero General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *     GNU Affero General Public License for more details.
 *
 *     You should have received a copy of the GNU Affero General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.velocitycore.discord.channels;

import de.steamwar.sql.SteamwarUser;
import de.steamwar.velocitycore.discord.DiscordBot;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CouncilChannel extends StaticMessageChannel {

    private static final Map<Role, CouncilChannel> channels = new HashMap<>();

    public static void update(List<Role> roles) {
        for(Role role : roles) {
            if (channels.containsKey(role)) {
                channels.get(role).update();
            }
        }
    }

    public CouncilChannel(Role role, ThreadChannel threadChannel) {
        super(threadChannel, () -> {
            MessageCreateBuilder messageCreateBuilder = new MessageCreateBuilder();
            messageCreateBuilder.setContent("# Ratsmitglieder");

            for (Member member : DiscordBot.getGuild().findMembersWithRoles(role).get()) {
                SteamwarUser steamwarUser = SteamwarUser.get(member.getIdLong());
                if (steamwarUser == null)
                    continue;

                messageCreateBuilder.addEmbeds(new EmbedBuilder()
                        .setTitle(steamwarUser.getUserName())
                        .setImage("https://api.steamwar.de/data/skin/" + steamwarUser.getUUID().toString())
                        .build());
            }

            return messageCreateBuilder;
        }, event -> {});

        channels.put(role, this);
    }

}
