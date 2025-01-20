package de.steamwar.velocitycore.discord.channels;

import de.steamwar.sql.SteamwarUser;
import de.steamwar.velocitycore.discord.DiscordBot;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.events.guild.member.GuildMemberRoleAddEvent;
import net.dv8tion.jda.api.events.guild.member.GuildMemberRoleRemoveEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RatsChannel extends StaticMessageChannel {

    private static Map<Role, RatsChannel> listener = new HashMap<>();

    public RatsChannel(Role role, ThreadChannel threadChannel) {
        super(threadChannel, () -> {
            MessageCreateBuilder messageCreateBuilder = new MessageCreateBuilder();
            messageCreateBuilder.setContent("# Ratsmitglieder");

            for (Member member : DiscordBot.getGuild().getMembersWithRoles(role)) {
                SteamwarUser steamwarUser = SteamwarUser.get(member.getIdLong());
                if (steamwarUser == null) continue;

                messageCreateBuilder.addEmbeds(new EmbedBuilder()
                        .setTitle(steamwarUser.getUserName())
                        .setImage("api.steamwar.de/data/skin/" + steamwarUser.getUUID().toString())
                        .build());
            }

            return messageCreateBuilder;
        }, genericComponentInteractionCreateEvent -> {});

        listener.put(role, this);
    }

    public static class RastChannelListener extends ListenerAdapter {
        @Override
        public void onGuildMemberRoleAdd(@NotNull GuildMemberRoleAddEvent event) {
            updateRatsChannel(event.getRoles());
        }

        @Override
        public void onGuildMemberRoleRemove(@NotNull GuildMemberRoleRemoveEvent event) {
            updateRatsChannel(event.getRoles());
        }

        private void updateRatsChannel(List<Role> roles) {
            roles.forEach(role -> {
                if (listener.containsKey(role)) {
                    listener.get(role).update();
                }
            });
        }
    }
}
