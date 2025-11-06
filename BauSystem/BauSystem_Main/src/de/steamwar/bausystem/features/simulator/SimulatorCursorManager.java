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
import de.steamwar.bausystem.features.simulator.display.ASimulatorCursor;
import de.steamwar.bausystem.features.simulator.display.EmptySimulatorCursor;
import de.steamwar.bausystem.features.simulator.display.SimulatorCursor;
import de.steamwar.bausystem.features.simulator.display.SimulatorCursorMode;

import de.steamwar.linkage.Linked;
import de.steamwar.linkage.MinVersion;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;

import org.bukkit.event.Listener;

import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import java.util.*;

// TODO fix memory leak when players leave the server
// TODO fix cursor not being hidden when player deequips simulator item
// TODO fix simulator onclick

@Linked
@MinVersion(19)
public class SimulatorCursorManager implements Listener {
    public static final SimulatorCursorManager INSTANCE = new SimulatorCursorManager();

    private final Map<Player, Map<Simulator, ASimulatorCursor>> openCursorsByPlayerBySimulator = new HashMap<>();
    private final Map<Player, ASimulatorCursor> activeCursorByPlayer = new HashMap<>();

    @EventHandler
    public void onPlayerItemEquip(PlayerItemHeldEvent event) {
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
        var currentActiveCursor = activeCursorByPlayer.get(player);
        if (currentActiveCursor != null) {
            currentActiveCursor.hide();
        }

        var cursorMode = currentActiveCursor != null ? currentActiveCursor.getCursorMode() : SimulatorCursorMode.TNT;

        var cursorsBySimulator = openCursorsByPlayerBySimulator.computeIfAbsent(player, __ -> new HashMap<>());
        var cursor = cursorsBySimulator.get(simulator);
        if (cursor == null) {
            if (simulator == null) {
                ASimulatorCursor emptyCursor = new EmptySimulatorCursor(player, cursorMode);
                cursorsBySimulator.put(simulator, emptyCursor);
                cursor = emptyCursor;
            } else {
                ASimulatorCursor newCursor = new SimulatorCursor(simulator, player, cursorMode);
                cursorsBySimulator.put(simulator, newCursor);
                cursor = newCursor;
            }
        }

        cursor.show();
    }

    public Optional<SimulatorCursorMode> getActiveCursorMode(Player player) {
        var currentActiveCursor = activeCursorByPlayer.get(player);
        if (currentActiveCursor != null) {
            return Optional.of(currentActiveCursor.getCursorMode());
        } else {
            return Optional.empty();
        }
    }

    public void setActiveCursorMode(Player player, SimulatorCursorMode mode) {
        var currentActiveCursor = activeCursorByPlayer.get(player);
        if (currentActiveCursor != null) {
            currentActiveCursor.setCursorMode(mode);
        }
    }
}
