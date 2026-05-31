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

package de.steamwar.providers;

import de.steamwar.sql.SteamwarUser;
import de.steamwar.sql.WorldType;
import org.bukkit.Bukkit;

import java.util.UUID;

public class BauServerInfo {
    private static Integer bauOwner = null;
    private static Integer bauTeam = null;
    private static UUID bauWorld = null;
    private static WorldType bauType = null;

    static {
        String ownerProperty = System.getProperty("bauOwner");
        if (ownerProperty != null && !ownerProperty.isBlank()) {
            try {
                bauOwner = Integer.parseInt(ownerProperty);
            } catch (NumberFormatException ignored) {
            }
        }

        String teamProperty = System.getProperty("bauTeam");
        if (teamProperty != null && !teamProperty.isBlank()) {
            try {
                bauTeam = Integer.parseInt(teamProperty);
            } catch (NumberFormatException ignored) {
            }
        }

        String worldProperty = System.getProperty("bauWorld");
        if (worldProperty != null && !worldProperty.isBlank()) {
            try {
                bauWorld = UUID.fromString(worldProperty);
            } catch (IllegalArgumentException ignored) {
            }
        }

        String typeProperty = System.getProperty("bauType");
        if (typeProperty != null && !typeProperty.isBlank()) {
            try {
                bauType = WorldType.valueOf(typeProperty);
            } catch (IllegalArgumentException ignored) {
            }
        }

        try {
            if (bauOwner == null) {
                bauOwner = Integer.parseInt(Bukkit.getWorlds().get(0).getName());
            }
        } catch (NumberFormatException ignored) {
        }
    }

    public static Integer getOwnerId() {
        return bauOwner;
    }

    public static boolean isBauServer() {
        return bauOwner != null || bauWorld != null || bauTeam != null;
    }

    public static SteamwarUser getOwnerUser() {
        if (bauOwner == null) return null;
        return SteamwarUser.byId(bauOwner);
    }

    public static UUID getWorldId() {
        return bauWorld;
    }

    public static Integer getTeamId() {
        return bauTeam;
    }

    public static WorldType getWorldType() {
        return bauType;
    }
}
