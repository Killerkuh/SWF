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

package de.steamwar.velocitycore.mods;

import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import com.velocitypowered.proxy.protocol.ProtocolUtils;
import de.steamwar.velocitycore.listeners.PluginMessage;

public class Controlify {
    //https://modrinth.com/mod/controlify
    //https://github.com/isXander/Controlify/blob/1.20.x/dev/src/main/java/dev/isxander/controlify/server/ServerPolicyPacket.java
    //https://github.com/isXander/Controlify/blob/1.20.x/dev/src/main/java/dev/isxander/controlify/server/ServerPolicies.java

    public static final String CHANNEL = "controlify:server_policy";

    private final byte[][] packets;

    public Controlify() {
        packets = new byte[][]{
                restrict("reachAround"),
                restrict("disableFlyDrifting")
        };
    }

    private byte[] restrict(String name) {
        return PluginMessage.genBufPacket(buf -> {
            ProtocolUtils.writeString(buf, name);
            buf.writeBoolean(false);
        });
    }

    public void onRegister(Player player) {
        for (byte[] packet : packets) {
            player.sendPluginMessage(MinecraftChannelIdentifier.from(CHANNEL), packet);
        }
    }
}
