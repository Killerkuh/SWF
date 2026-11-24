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

package de.steamwar.bausystem.features.redstone_counter;

import de.steamwar.bausystem.BauSystem;
import de.steamwar.core.SWPlayer;
import de.steamwar.entity.REntityServer;
import de.steamwar.entity.RTextDisplay;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Queue;

public class Display implements SWPlayer.Component {
    @Getter
    private final Block rootBlock;
    private final REntityServer entityServer = new REntityServer();
    private final Map<BlockPos, RTextDisplay> displays = new HashMap<>();
    private final Map<BlockPos, Integer> shownDistances = new HashMap<>();
    private SWPlayer player;
    private BukkitTask task;

    public Display(Block rootBlock) {
        this.rootBlock = rootBlock;
    }

    @Override
    public void onMount(SWPlayer player) {
        this.player = player;
        entityServer.addPlayer(player.getPlayer());
        update();
        task = Bukkit.getScheduler().runTaskTimer(BauSystem.getInstance(), this::update, 1, 1);
    }

    @Override
    public void onUnmount(SWPlayer player) {
        if (task != null) task.cancel();
        entityServer.close();
    }

    private void update() {
        if (rootBlock.getType() != Material.REDSTONE_WIRE) {
            if (player.getComponent(Display.class).orElse(null) == this) player.removeComponent(Display.class);
            return;
        }

        Map<BlockPos, Integer> distances = distances(((CraftWorld) rootBlock.getWorld()).getHandle(), new BlockPos(rootBlock.getX(), rootBlock.getY(), rootBlock.getZ()));

        Iterator<Map.Entry<BlockPos, RTextDisplay>> iterator = displays.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<BlockPos, RTextDisplay> entry = iterator.next();
            if (distances.containsKey(entry.getKey())) continue;
            entry.getValue().die();
            shownDistances.remove(entry.getKey());
            iterator.remove();
        }

        World world = rootBlock.getWorld();
        distances.forEach((pos, distance) -> {
            if (distance.equals(shownDistances.put(pos, distance))) return;
            RTextDisplay display = displays.computeIfAbsent(pos, p -> createDisplay(new Location(world, p.getX() + 0.5, p.getY() + 0.4, p.getZ() + 0.5)));
            display.setText("§c" + distance);
        });
    }

    private RTextDisplay createDisplay(Location location) {
        RTextDisplay textDisplay = new RTextDisplay(entityServer, location);
        textDisplay.setBillboard(org.bukkit.entity.Display.Billboard.CENTER);
        textDisplay.setAlignment(org.bukkit.entity.TextDisplay.TextAlignment.CENTER);
        textDisplay.setShadowed(false);
        textDisplay.setSeeThrough(true);
        textDisplay.setBackgroundColor(0);
        textDisplay.setBrightness(new org.bukkit.entity.Display.Brightness(15, 15));
        return textDisplay;
    }

    static Map<BlockPos, Integer> distances(ServerLevel level, BlockPos root) {
        Map<BlockPos, Integer> distances = new HashMap<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        distances.put(root, 1);
        queue.add(root);

        while (!queue.isEmpty()) {
            BlockPos source = queue.remove();
            int next = distances.get(source) + 1;
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos side = source.relative(direction);
                visit(level, side, next, distances, queue);
                if (!isConductor(level, source.above())) visit(level, side.above(), next, distances, queue);
                if (isConductor(level, source.below()) && !isConductor(level, side)) visit(level, side.below(), next, distances, queue);
            }
        }
        return distances;
    }

    private static void visit(ServerLevel level, BlockPos pos, int distance, Map<BlockPos, Integer> distances, Queue<BlockPos> queue) {
        if (!distances.containsKey(pos) && level.getBlockState(pos).is(Blocks.REDSTONE_WIRE)) {
            distances.put(pos, distance);
            queue.add(pos);
        }
    }

    private static boolean isConductor(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).isRedstoneConductor(level, pos);
    }
}
