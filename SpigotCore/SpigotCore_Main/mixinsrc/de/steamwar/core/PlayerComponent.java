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

package de.steamwar.core;

import de.steamwar.mixin.ServerType;
import org.bukkit.entity.Player;

/**
 * State or behaviour a plugin attaches to an online player, at most one per class. Set with
 * {@code player.steamwar$setComponent(component)}, removed again on quit.
 */
@ServerType
public interface PlayerComponent {

    /** After the component was set on the player */
    default void onMount(Player player) {
    }

    /** After the component was removed from the player, replaced by another one or the player quit */
    default void onUnmount(Player player) {
    }
}
