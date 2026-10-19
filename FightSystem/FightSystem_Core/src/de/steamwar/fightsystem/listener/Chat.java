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

package de.steamwar.fightsystem.listener;

import de.steamwar.fightsystem.Config;
import de.steamwar.fightsystem.FightSystem;
import de.steamwar.fightsystem.fight.Fight;
import de.steamwar.fightsystem.fight.FightTeam;
import de.steamwar.fightsystem.record.GlobalRecorder;
import de.steamwar.linkage.Linked;
import de.steamwar.network.packets.PacketHandler;
import de.steamwar.network.packets.server.ChatRecordPacket;
import de.steamwar.sql.SteamwarUser;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.logging.Level;

/**
 * Chat is handled by Velocity. Messages written on this server are only sent here to be recorded for the replay.
 */
@Linked
public class Chat extends PacketHandler {

    @Handler
    public void handleChatRecord(ChatRecordPacket packet) {
        SteamwarUser user = SteamwarUser.byId(packet.getPlayerId());
        String message = packet.getMessage();
        FightSystem.getPlugin().getLogger().log(Level.INFO, user.getUserName() + "» " + message);

        Player player = Bukkit.getPlayer(user.getUUID());
        FightTeam fightTeam = player != null ? Fight.getPlayerTeam(player) : null;
        if (fightTeam != null) {
            GlobalRecorder.getInstance().chat("PARTICIPANT_CHAT", fightTeam.getColoredName(), user.getUserName(), message);
        } else if (player != null && Config.isReferee(player)) {
            GlobalRecorder.getInstance().chat("FIGHTLEADER_CHAT", user.getUserName(), message);
        } else {
            GlobalRecorder.getInstance().chat("SPECTATOR_CHAT", user.getUserName(), message);
        }
    }

    public static void broadcastChat(String message, Object... params) {
        GlobalRecorder.getInstance().chat(message, params);
        FightSystem.getMessage().chat(message, params);
    }
}
