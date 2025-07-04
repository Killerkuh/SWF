/*
 * This file is a part of the SteamWar software.
 *
 * Copyright (C) 2020  SteamWar.de-Serverteam
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.bausystem.features.simulator.preview;

import de.steamwar.bausystem.features.simulator.data.Simulator;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.util.VoxelShape;

import java.util.*;

@RequiredArgsConstructor
public class SimulatorPreviewData {
    private static final World WORLD = Bukkit.getWorlds().get(0);

    public final Simulator simulator;
    public final List<SimulatorPreviewTNT> tnts = new ArrayList<>();

    private final Set<Pos> AIR = new HashSet<>();
    private final Map<Pos, BlockData> datas = new HashMap<>();
    private final Map<Pos, VoxelShape> shapes = new HashMap<>();

    public BlockData getBlockData(int x, int y, int z) {
        Pos pos = new Pos(x, y, z);
        if (AIR.contains(pos)) return null;
        return datas.computeIfAbsent(pos, __ -> {
            BlockData blockData = WORLD.getBlockData(x, y, z);
            if (blockData.getMaterial().isAir()) {
                AIR.add(pos);
                return null;
            }
            return blockData;
        });
    }

    public VoxelShape getBlockShape(int x, int y, int z) {
        Pos pos = new Pos(x, y, z);
        if (AIR.contains(pos)) return null;
        return shapes.computeIfAbsent(pos, __ -> {
            Block block = WORLD.getBlockAt(x, y, z);
            if (block.getType().isAir()) {
                AIR.add(pos);
                return null;
            }
            return block.getCollisionShape();
        });
    }

    public void setAir(int x, int y, int z) {
        Pos pos = new Pos(x, y, z);
        AIR.add(pos);
        datas.remove(pos);
        shapes.remove(pos);
    }

    public void spawnTNT(double x, double y, double z) {
        tnts.add(new SimulatorPreviewTNT(this, x, y, z));
    }

    public void tick() {
        System.out.println("TICK");
        tnts.forEach(SimulatorPreviewTNT::tick);
    }

    @RequiredArgsConstructor
    @EqualsAndHashCode
    private final class Pos {
        private final int x;
        private final int y;
        private final int z;
    }
}
