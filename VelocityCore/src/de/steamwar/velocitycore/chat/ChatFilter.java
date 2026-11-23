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

import de.steamwar.messages.Chatter;
import de.steamwar.messages.Message;
import de.steamwar.sql.Punishment;
import de.steamwar.sql.SteamwarUser;
import de.steamwar.sql.UserPerm;
import de.steamwar.velocitycore.VelocityCore;
import de.steamwar.velocitycore.commands.PunishmentCommand;

import java.util.concurrent.TimeUnit;

public class ChatFilter {

    private ChatFilter() {}

    public static boolean filtered(Chatter sender, String message) {
        if (!sender.chatShown()) {
            sender.system("CHAT_RECEIVE");
            return true;
        }

        if (message.replaceAll("§[a-f0-9klmno]", "").trim().isEmpty()) {
            sender.system("CHAT_EMPTY");
            return true;
        }

        SteamwarUser user = sender.user();
        if (!user.hasPerm(UserPerm.TEAM) && (message.contains("http:") || message.contains("https:") || message.contains("www."))) {
            sender.system("CHAT_NO_LINKS");
            return true;
        }

        if (PunishmentCommand.isPunishedWithMessage(sender, Punishment.PunishmentType.Mute)) return true;

        if (message.contains("LIXFEL")) {
            specialAlert(sender, "Lixfel", "CHAT_LIXFEL_", 3, 6, 11, 12, 15);
        }
        if (message.contains("YOYONOW")) {
            specialAlert(sender, "YoyoNow", "CHAT_YOYONOW_", 3, 6, 11, 12);
        }
        if (message.contains("CHAOSCAOT")) {
            specialAlert(sender, "Chaoscaot", "CHAT_CHAOSCAOT_", 3, 6, 11, 12, 15, 17);
        }

        return false;
    }

    private static void specialAlert(Chatter sender, String name, String baseMessage, int... delay) {
        sender.system("CHAT_LIXFEL_ACTION_BAR");
        for (int i = 0; i < delay.length; i++) {
            int finalI = i;
            VelocityCore.schedule(() -> sender.prefixless("CHAT_SPECIAL_ALERT", name, sender.user(), new Message(baseMessage + (finalI + 1)))).delay(delay[i], TimeUnit.SECONDS).schedule();
        }
    }
}
