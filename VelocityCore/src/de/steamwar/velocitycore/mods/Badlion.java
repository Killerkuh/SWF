/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2024  SteamWar.de-Serverteam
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

package de.steamwar.velocitycore.mods;

import com.google.gson.JsonObject;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import de.steamwar.messages.Chatter;

public class Badlion {
    // https://github.com/BadlionClient/BadlionClientModAPI

    private final byte[] packet;

    public Badlion() {
        JsonObject disabled = new JsonObject();
        disabled.addProperty("disabled", true);

        JsonObject modsDisallowed = new JsonObject();
        modsDisallowed.add("Clear Glass", disabled);
        modsDisallowed.add("ClearWater", disabled);
        modsDisallowed.add("FOV Changer", disabled);
        modsDisallowed.add("Hitboxes", disabled);
        modsDisallowed.add("LevelHead", disabled);
        modsDisallowed.add("MiniMap", disabled);
        modsDisallowed.add("MLG Cobweb", disabled);
        modsDisallowed.add("Replay", disabled);
        modsDisallowed.add("Schematica", disabled);
        modsDisallowed.add("ToggleSneak", disabled);
        modsDisallowed.add("ToggleSprint", disabled);
        modsDisallowed.add("TNT Time", disabled);

        JsonObject json = new JsonObject();
        json.add("modsDisallowed", modsDisallowed);

        packet = json.toString().getBytes();
    }

    public void sendRestrictions(Player player) {
        // TODO: Remove when Badlion is fixed, or we fixed the Badlion packet
        Chatter sender = Chatter.of(player);
        player.disconnect(sender.parse("CLIENT_DISALLOWED", "Badlion"));

        player.sendPluginMessage(MinecraftChannelIdentifier.from("badlion:mods"), packet);
    }
}
