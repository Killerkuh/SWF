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

package de.steamwar.core.mixin;

import de.steamwar.core.PlayerComponent;
import de.steamwar.mixin.Add;
import de.steamwar.mixin.Mixin;
import org.bukkit.craftbukkit.entity.CraftPlayer;

import java.util.HashMap;
import java.util.Map;

/** Stores the {@link PlayerComponent}s of {@link PlayerMixin}. CraftPlayer stays the same across respawns. */
@Mixin(CraftPlayer.class)
public abstract class CraftPlayerMixin {

    @Add
    private Map<Class<? extends PlayerComponent>, PlayerComponent> steamwar$components;

    @Add
    public Map<Class<? extends PlayerComponent>, PlayerComponent> steamwar$components() {
        Map<Class<? extends PlayerComponent>, PlayerComponent> components = steamwar$components;
        if (components == null) steamwar$components = components = new HashMap<>();
        return components;
    }
}
