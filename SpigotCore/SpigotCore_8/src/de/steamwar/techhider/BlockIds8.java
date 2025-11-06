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

package de.steamwar.techhider;

import org.bukkit.Material;

import java.util.Collections;
import java.util.Set;

public class BlockIds8 implements BlockIds {
    @Override
    public int getCombinedId(Object iBlockData) {
        int id = (int) getCombinedId.invoke(null, iBlockData); // blockState << 12 | blockId
        return (id & 4095) | (id >> 12);
    }

    @Override
    @SuppressWarnings("deprecation")
    public int materialToId(Material material) {
        return material.getId() << 4;
    }

    @Override
    public Set<Integer> materialToAllIds(Material material) {
        return Collections.singleton(materialToId(material));
    }
}
