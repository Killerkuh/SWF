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


import de.steamwar.bausystem.features.simulator.data.Simulator;

import de.steamwar.bausystem.features.simulator.display.EmptySimulatorCursor;
import de.steamwar.bausystem.features.simulator.display.SimulatorCursor;
import de.steamwar.bausystem.features.simulator.display.SimulatorCursorMode;

import de.steamwar.bausystem.utils.cursor.Cursor;

import de.steamwar.linkage.Linked;
import de.steamwar.linkage.MinVersion;

import lombok.var;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;

import org.bukkit.event.Listener;

import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import java.util.*;


@Linked
@MinVersion(19)
public class SimulatorCursorManager implements Listener {

    private final Map<Player, Map<Simulator, Cursor>> activeCursorsByPlayerBySimulator = new HashMap<>();

    @EventHandler
    public void onPlayerItemEquip(PlayerItemHeldEvent event) {
        ItemStack oldItem = event.getPlayer().getInventory().getItem(event.getPreviousSlot());

        if (SimulatorUtils.isSimulatorItem(oldItem)) {
            Simulator simulator = SimulatorStorage.getSimulator(oldItem);
            hideCursor(event.getPlayer(), simulator);
        }

        ItemStack newItem = event.getPlayer().getInventory().getItem(event.getNewSlot());
        if (SimulatorUtils.isSimulatorItem(newItem)) {
            Simulator simulator = SimulatorStorage.getSimulator(newItem);
            showCursor(event.getPlayer(), simulator);
        }
    }

    /**
     * Shows the cursor for the given simulator to the given player. Shows an empty cursor if the
     * simulator is null.
     */
    public void showCursor(Player player, Simulator simulator) {
        var cursorsBySimulator = activeCursorsByPlayerBySimulator.computeIfAbsent(player, __ -> new HashMap<>());
        var cursor = cursorsBySimulator.get(simulator);
        if (cursor == null) {
            if (simulator == null) {
                Cursor emptyCursor = new EmptySimulatorCursor(player);
                cursorsBySimulator.put(simulator, emptyCursor);
                cursor = emptyCursor;
            } else {
                Cursor newCursor = new SimulatorCursor(simulator, player, SimulatorCursorMode.TNT);
                cursorsBySimulator.put(simulator, newCursor);
                cursor = newCursor;
            }
        }

        cursor.show();
    }

    public void hideCursor(Player player, Simulator simulator) {
        var cursorsBySimulator = activeCursorsByPlayerBySimulator.get(player);
        if (cursorsBySimulator == null) {
            return;
        }

        var cursor = cursorsBySimulator.remove(simulator);
        if (cursor != null) {
            cursor.hide();
        }
    }

}
