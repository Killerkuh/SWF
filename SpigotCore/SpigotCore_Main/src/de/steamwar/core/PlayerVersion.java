/*
 * This file is a part of the SteamWar software.
 *
 * Copyright (C) 2020  SteamWar.de-Serverteam
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.core;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.util.HashMap;
import java.util.Map;

public class PlayerVersion implements PluginMessageListener, Listener {

    private static final String PLAYER_VERSION_CHANNEL = "vv:proxy_details";
    private static final Gson GSON = new Gson();
    private static final Map<Player, Integer> playerVersions = new HashMap<>();

    public static int getVersion(Player player) {
        return playerVersions.getOrDefault(player, -1);
    }

    public PlayerVersion() {
        Core.getInstance().getServer().getMessenger().registerIncomingPluginChannel(Core.getInstance(), PLAYER_VERSION_CHANNEL, this);
        Bukkit.getPluginManager().registerEvents(this, Core.getInstance());
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] bytes) {
        if (!channel.equals(PLAYER_VERSION_CHANNEL)) {
            return;
        }

        final JsonObject payload = GSON.fromJson(new String(bytes), JsonObject.class);
        final String version = payload.get("versionName").getAsString();
        playerVersions.put(player, Integer.parseInt(version.split("-")[0].split("\\.")[1]));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerQuit(PlayerQuitEvent event) {
        playerVersions.remove(event.getPlayer());
    }
}
