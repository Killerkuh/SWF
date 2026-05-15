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

package de.steamwar.core;

import com.mojang.authlib.properties.Property;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;

public class TrickyTrialsWrapper {
    public static final TrickyTrialsWrapper impl = new TrickyTrialsWrapper();

    public EntityType getTntEntityType() {
        return EntityType.TNT;
    }

    public Enchantment getUnbreakingEnchantment() {
        return Enchantment.UNBREAKING;
    }

    public Material getTurtleScute() {
        return Material.TURTLE_SCUTE;
    }

    public String getValue(Property property) {
        return property.value();
    }
}
