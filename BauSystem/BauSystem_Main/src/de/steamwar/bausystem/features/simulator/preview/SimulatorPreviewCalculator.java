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

import de.steamwar.bausystem.BauSystem;
import de.steamwar.bausystem.features.simulator.data.Simulator;
import de.steamwar.bausystem.features.tracer.TNTPoint;
import de.steamwar.bausystem.features.tracer.Trace;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.util.Consumer;
import org.bukkit.util.Vector;
import org.bukkit.util.VoxelShape;

import java.util.*;

@RequiredArgsConstructor
public class SimulatorPreviewCalculator {
    private static final World WORLD = Bukkit.getWorlds().get(0);

    public final Simulator simulator;
    public final List<SimulatorPreviewTNT> tnts = new ArrayList<>();

    private int ticks = 0;
    private final Set<SimulatorPreviewPos> air = new HashSet<>();
    private final Map<SimulatorPreviewPos, BlockData> datas = new HashMap<>();
    private final Map<SimulatorPreviewPos, VoxelShape> shapes = new HashMap<>();

    public BlockData getBlockData(int x, int y, int z) {
        SimulatorPreviewPos pos = new SimulatorPreviewPos(x, y, z);
        if (air.contains(pos)) return null;
        return datas.computeIfAbsent(pos, __ -> {
            BlockData blockData = WORLD.getBlockData(x, y, z);
            if (blockData.getMaterial().isAir()) {
                air.add(pos);
                return null;
            }
            return blockData;
        });
    }

    public VoxelShape getBlockShape(int x, int y, int z) {
        SimulatorPreviewPos pos = new SimulatorPreviewPos(x, y, z);
        if (air.contains(pos)) return null;
        return shapes.computeIfAbsent(pos, __ -> {
            Block block = WORLD.getBlockAt(x, y, z);
            if (block.getType().isAir()) {
                air.add(pos);
                return null;
            }
            return block.getCollisionShape();
        });
    }

    public void setAir(int x, int y, int z) {
        SimulatorPreviewPos pos = new SimulatorPreviewPos(x, y, z);
        air.add(pos);
        datas.remove(pos);
        shapes.remove(pos);
    }

    public void spawnTNT(double x, double y, double z) {
        tnts.add(new SimulatorPreviewTNT(this, x, y, z));
    }

    public void calculate(Consumer<SimulatorPreviewResult> result) {
        List<TNTPoint> tntPoints = new ArrayList<>();
        Bukkit.getScheduler().runTaskTimer(BauSystem.getInstance(), bukkitTask -> {
            long time = System.currentTimeMillis();
            while (!tnts.isEmpty()) {
                if (System.currentTimeMillis() - time > 40) {
                    return;
                }
                tick(tntPoints);
            }
            bukkitTask.cancel();
            System.out.println(tntPoints);
            result.accept(new SimulatorPreviewResult(new Trace(null, tntPoints), air));
        }, 1, 1);
    }

    private void tick(List<TNTPoint> tntPoints) {
        System.out.println("TICK");
        tnts.removeIf(simulatorPreviewTNT -> {
            tntPoints.add(new TNTPoint(0, false, false, true, false, false, ticks, simulatorPreviewTNT.fuse, new Location(WORLD, simulatorPreviewTNT.x + 0.49, simulatorPreviewTNT.y, simulatorPreviewTNT.z + 0.49), new Vector(simulatorPreviewTNT.vx, simulatorPreviewTNT.vy, simulatorPreviewTNT.vz), tntPoints));
            simulatorPreviewTNT.tick();
            if (!simulatorPreviewTNT.removed) return false;
            tntPoints.add(new TNTPoint(0, true, false, true, false, false, ticks, simulatorPreviewTNT.fuse, new Location(WORLD, simulatorPreviewTNT.x + 0.49, simulatorPreviewTNT.y, simulatorPreviewTNT.z + 0.49), new Vector(simulatorPreviewTNT.vx, simulatorPreviewTNT.vy, simulatorPreviewTNT.vz), tntPoints));
            return true;
        });
        ticks++;
    }
}
