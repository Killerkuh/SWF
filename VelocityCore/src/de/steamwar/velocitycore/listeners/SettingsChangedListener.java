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

package de.steamwar.velocitycore.listeners;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.player.PlayerSettingsChangedEvent;
import com.velocitypowered.api.proxy.Player;
import de.steamwar.linkage.Linked;
import de.steamwar.network.packets.server.LocaleInvalidationPacket;
import de.steamwar.sql.SteamwarUser;
import de.steamwar.velocitycore.VelocityCore;
import de.steamwar.velocitycore.network.NetworkSender;

@Linked
public class SettingsChangedListener extends BasicListener {

    @Subscribe
    public void onSettingsChanged(PlayerSettingsChangedEvent event) {
        VelocityCore.schedule(() -> {
            Player player = event.getPlayer();
            SteamwarUser user = SteamwarUser.get(player.getUniqueId());
            user.setLocale(event.getPlayerSettings().getLocale(), false);
            NetworkSender.send(player, new LocaleInvalidationPacket(user.getId()));
        }).schedule();
    }
}
