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

package de.steamwar.bausystem.features.simulator.display;

import de.steamwar.bausystem.features.simulator.SimulatorStorage;
import de.steamwar.bausystem.features.simulator.data.Simulator;
import de.steamwar.bausystem.features.simulator.data.SimulatorElement;
import de.steamwar.bausystem.features.simulator.data.SimulatorGroup;
import de.steamwar.bausystem.features.simulator.storage.SimulatorSaver;
import de.steamwar.bausystem.shared.Pair;
import de.steamwar.entity.REntity;
import de.steamwar.entity.REntityServer;
import de.steamwar.entity.RFallingBlockEntity;

import lombok.experimental.UtilityClass;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.event.Listener;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.stream.Collectors;

@UtilityClass
public class SimulatorRenderer implements Listener {
    private final World WORLD = Bukkit.getWorlds().get(0);
    private Map<Simulator, REntityServer> entityServers = new HashMap<>();

    public synchronized void update(Simulator simulator) {
        renderSimulator(simulator);

        SimulatorSaver.saveSimulator(SimulatorStorage.simulatorsDir, simulator);
    }

    public REntityServer renderSimulator(Simulator simulator) {
        if (simulator == null) {
            return null;
        }

        REntityServer server = entityServers.computeIfAbsent(simulator, __ -> new REntityServer());

        server.getEntities().forEach(REntity::die);

        Map<Vector, Set<Class<?>>> positionCache = new HashMap<>();
        simulator.getGroups().stream().map(group -> group.getElements().stream().map(element -> new Pair<>(group, element)).collect(Collectors.toList()))
                .flatMap(List::stream).forEach(pair -> {
                    SimulatorGroup group = pair.getKey();
                    SimulatorElement<?> element = pair.getValue();

                    boolean wasNotPresent = positionCache.computeIfAbsent(element.getPosition(), __ -> new HashSet<>()).add(element.getClass());
                    if (!wasNotPresent)
                        return;
                    Material material = group.isDisabled() || element.isDisabled() ? element.getWorldDisabledMaterial() : element.getWorldMaterial();
                    Location location = element.getWorldPos().toLocation(WORLD);
                    RFallingBlockEntity rFallingBlockEntity = new RFallingBlockEntity(server, location, material);
                    rFallingBlockEntity.setNoGravity(true);
                });
        return server;
    }
}
