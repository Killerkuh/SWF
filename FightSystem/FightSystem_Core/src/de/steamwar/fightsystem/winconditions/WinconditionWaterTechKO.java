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

package de.steamwar.fightsystem.winconditions;

import de.steamwar.linkage.Linked;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Waterlogged;

@Linked
public class WinconditionWaterTechKO extends WinconditionBlocks {

    public WinconditionWaterTechKO() {
        super(Winconditions.WATER_TECH_KO, "WaterTechKO", "BAR_WATER", block -> {
            if (block.getType() == Material.WATER) return true;

            BlockData data = block.getBlockData();
            if (!(data instanceof Waterlogged)) return false;

            return ((Waterlogged) data).isWaterlogged();
        });
    }
}
