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

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.PostLoginEvent;
import com.velocitypowered.api.proxy.messages.LegacyChannelIdentifier;
import de.steamwar.linkage.Linked;
import de.steamwar.velocitycore.listeners.BasicListener;

@Linked
public class Schematica extends BasicListener {
    // https://github.com/Lunatrius/SchematicaPlugin/blob/master/src/main/java/com/github/lunatrius/schematica/plugin/SchematicaPlugin.java

    private final byte[] packet = new byte[] {
            /* ProtocolVersion? */ 0,
            /* PERM_PRINTER */ 1,
            /* PERM_SAVE */ 0,
            /* PERM_LOAD */ 1
    };

    @Subscribe
    public void onPostLogin(PostLoginEvent event) {
        event.getPlayer().sendPluginMessage(new LegacyChannelIdentifier("schematica"), packet);
    }
}
