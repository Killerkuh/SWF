/*
 * This file is a part of the SteamWar software.
 *
 * Copyright (C) 2023 SteamWar.de-Serverteam
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Affero General Public License as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
 * even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License along with this program.
 * If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.bausystem.features.simulator;

import de.steamwar.Reflection;
import com.comphenix.tinyprotocol.TinyProtocol;
import de.steamwar.bausystem.BauSystem;
import de.steamwar.bausystem.Permission;
import de.steamwar.bausystem.SWUtils;
import de.steamwar.bausystem.features.simulator.data.Simulator;
import de.steamwar.bausystem.features.simulator.data.SimulatorElement;
import de.steamwar.bausystem.features.simulator.data.SimulatorGroup;
import de.steamwar.bausystem.features.simulator.data.observer.ObserverElement;
import de.steamwar.bausystem.features.simulator.data.observer.ObserverPhase;
import de.steamwar.bausystem.features.simulator.data.redstone.RedstoneElement;
import de.steamwar.bausystem.features.simulator.data.redstone.RedstonePhase;
import de.steamwar.bausystem.features.simulator.data.tnt.TNTElement;
import de.steamwar.bausystem.features.simulator.data.tnt.TNTPhase;
import de.steamwar.bausystem.features.simulator.display.SimulatorCursor;
import de.steamwar.bausystem.features.simulator.display.SimulatorRenderer;
import de.steamwar.bausystem.features.simulator.execute.SimulatorExecutor;
import de.steamwar.bausystem.features.simulator.gui.SimulatorGroupGui;
import de.steamwar.bausystem.features.simulator.gui.SimulatorGui;
import de.steamwar.bausystem.features.simulator.gui.base.SimulatorBaseGui;
import de.steamwar.bausystem.utils.BauMemberUpdateEvent;
import de.steamwar.bausystem.utils.ItemUtils;
import de.steamwar.bausystem.utils.RayTraceUtils;
import de.steamwar.bausystem.utils.cursor.Cursor;
import de.steamwar.entity.REntity;
import de.steamwar.entity.REntityServer;
import de.steamwar.entity.RFallingBlockEntity;
import de.steamwar.inventory.SWAnvilInv;
import de.steamwar.linkage.Linked;
import de.steamwar.linkage.MinVersion;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.var;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collectors;

@Linked
@MinVersion(19)
public class SimulatorCursorManager implements Listener {
    enum SimulatorCursorMode {
        TNT, REDSTONE_BLOCK, OBSERVER
    }

    private final Map<Player, Map<Simulator, Cursor>> activeCursorsByPlayerBySimulator = new HashMap<>();

    public void onPlayerItemEquip(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();

        // Show simulator cursor for newly held simulator item and trigger simulator display
        Simulator heldSimulator = SimulatorStorage.getSimulator(player.getInventory().getItem(event.getNewSlot()));

        if (heldSimulator != null) {
            Map<Simulator, Cursor> cursorsBySimulator = activeCursorsByPlayerBySimulator.getOrDefault(player, new HashMap<>());
            Cursor cursor = cursorsBySimulator.get(heldSimulator);

            if (cursor == null) {
                REntityServer simulatorServer = SimulatorRenderer.show(heldSimulator, player);
                cursor = new Cursor(simulatorServer, player, Material.GLASS, Material.TNT,
                        Arrays.asList(Cursor.CursorMode.BLOCK_ALIGNED, Cursor.CursorMode.FREE), (clickedLocation, clickedOnEntity, clickAction) -> {
                        });

                cursorsBySimulator.put(heldSimulator, cursor);
                activeCursorsByPlayerBySimulator.put(player, cursorsBySimulator);
                cursor.show();
            }
            cursor.show();

        }

        // Hide simulator cursor for previously held simulator item
        Simulator previousSimulator = SimulatorStorage.getSimulator(player.getInventory().getItem(event.getPreviousSlot()));
        if (previousSimulator != null) {
            Map<Simulator, Cursor> cursorsBySimulator = activeCursorsByPlayerBySimulator.getOrDefault(player, new HashMap<>());
            Cursor cursor = cursorsBySimulator.get(previousSimulator);

            if (cursor != null) {
                cursor.hide();
            }
        }
    }


    private synchronized void showCursor(Player player, RayTraceUtils.RRayTraceResult rayTraceResult, boolean hasSimulatorSelected) {
        REntityServer entityServer = cursors.computeIfAbsent(player, __ -> {
            REntityServer rEntityServer = new REntityServer();
            rEntityServer.addPlayer(player);
            return rEntityServer;
        });

        CursorType type = cursorType.getOrDefault(player, CursorType.TNT);
        REntity hitEntity = rayTraceResult.getHitEntity();
        Location location = hitEntity != null ? new Vector(hitEntity.getX(), hitEntity.getY(), hitEntity.getZ()).toLocation(WORLD)
                : type.position.apply(player, rayTraceResult).toLocation(WORLD);

        Material material = hitEntity != null ? Material.GLASS : type.getMaterial();
        List<RFallingBlockEntity> entities = entityServer.getEntitiesByType(RFallingBlockEntity.class);
        entities.removeIf(rFallingBlockEntity -> {
            if (rFallingBlockEntity.getMaterial() != material) {
                rFallingBlockEntity.die();
                return true;
            }
            rFallingBlockEntity.move(location);
            return false;
        });
        if (entities.isEmpty()) {
            RFallingBlockEntity rFallingBlockEntity = new RFallingBlockEntity(entityServer, location, material);
            rFallingBlockEntity.setNoGravity(true);
            if (material == Material.GLASS) {
                rFallingBlockEntity.setGlowing(true);
            }
        }

        if (hasSimulatorSelected) {
            if (hitEntity != null) {
                SWUtils.sendToActionbar(player, "§eEdit Position");
            } else {
                SWUtils.sendToActionbar(player, "§eAdd new " + type.name);
            }
        } else {
            SWUtils.sendToActionbar(player, "§eCreate new Simulator");
        }
    }

    @Getter
    @AllArgsConstructor
    public enum CursorType {

    }

    private void createElement(Player player, RayTraceUtils.RRayTraceResult rayTraceResult, Simulator simulator) {

    }
}
