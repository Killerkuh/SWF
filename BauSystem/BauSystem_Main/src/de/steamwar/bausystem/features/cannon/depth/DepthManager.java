/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2023  SteamWar.de-Serverteam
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

package de.steamwar.bausystem.features.cannon.depth;

import lombok.experimental.UtilityClass;
import org.bukkit.block.Block;
import org.bukkit.entity.TNTPrimed;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@UtilityClass
public class DepthManager {

    private Map<TNTPrimed, Depth> depths = new HashMap<>();

    public void init(List<TNTPrimed> list, Depth depth) {
        for (TNTPrimed tnt : list) {
            depths.putIfAbsent(tnt, depth);
        }
    }

    public void update(TNTPrimed tnt, List<Block> blocks) {
        Depth depth = depths.remove(tnt);
        if (depth == null) return;
        depth.update(blocks);
        if (depths.containsValue(depth)) return;
        depth.finish();
    }
}
