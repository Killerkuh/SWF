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

package de.steamwar.bausystem.region;

import de.steamwar.bausystem.BauSystem;
import de.steamwar.bausystem.region.dynamic.DynamicRegion;
import de.steamwar.bausystem.region.dynamic.DynamicRegionRepository;
import de.steamwar.bausystem.region.dynamic.RegionConstructorData;
import de.steamwar.bausystem.region.dynamic.Tile;
import de.steamwar.bausystem.region.dynamic.global.GlobalRegion;
import lombok.NonNull;
import org.bukkit.Location;

import javax.annotation.Nullable;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class DynamicRegionSystem implements RegionSystem {

    public static DynamicRegionSystem INSTANCE;

    private static final Map<Long, Region> regionCache = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, Region> eldest) {
            return size() > 8192; // Tweak this number if needed!
        }
    }; // Will be cleared on region add/delete/remove!
    private static final Map<UUID, Region> regionMap = new HashMap<>();
    private static final Map<RegionType, Set<Region>> regionTypeMap = new EnumMap<>(RegionType.class);

    public void add(DynamicRegion region) {
        regionCache.clear();
        regionMap.put(region.getID(), region);
        regionTypeMap.computeIfAbsent(region.getType(), __ -> new HashSet<>()).add(region);
    }

    public void remove(DynamicRegion region) {
        regionCache.clear();
        regionMap.remove(region.getID());
        regionTypeMap.getOrDefault(region.getType(), Collections.emptySet()).remove(region);
    }

    public static Map<Class<? extends DynamicRegion>, RegionConstructorData> constructorDataMap = new HashMap<>();
    public static Map<String, Class<? extends DynamicRegion>> identifierDataMap = new HashMap<>();

    @Override
    public void load() {
        INSTANCE = this;

        // Loading all Region Constructor Data that are defined inside the Code
        constructorDataMap = new BufferedReader(new InputStreamReader(BauSystem.getInstance().getClass().getResourceAsStream("/META-INF/annotations/de.steamwar.bausystem.region.dynamic.RegionConstructorData")))
                .lines()
                .map(s -> {
                    try {
                        return Class.forName(s, false, BauSystem.getInstance().getClass().getClassLoader());
                    } catch (ClassNotFoundException | NoClassDefFoundError e) {
                        throw new SecurityException(e.getMessage(), e);
                    }
                })
                .filter(DynamicRegion.class::isAssignableFrom)
                .map(clazz -> (Class<? extends DynamicRegion>) clazz)
                .collect(Collectors.toUnmodifiableMap(Function.identity(), clazz -> clazz.getAnnotation(RegionConstructorData.class)));
        identifierDataMap = constructorDataMap.entrySet()
                .stream()
                .collect(Collectors.toUnmodifiableMap(entry -> entry.getValue().identifier(), Map.Entry::getKey));

        DynamicRegionRepository.loadRegions();
        new DynamicRegionCommand();
    }

    @Override
    public @NonNull Location getWorldSpawn() {
        return null;
    }

    @Override
    public @NonNull Region getGlobalRegion() {
        return GlobalRegion.INSTANCE;
    }

    public @NonNull Region get(@Nullable Tile tile) {
        return get(tile, true, Collections.emptySet());
    }

    private Region get(Tile tile, boolean fastCache, Collection<Region> regions) {
        if (tile == null) {
            return getGlobalRegion();
        }
        if (regionCache.containsKey(tile.getId())) {
            Region region = regionCache.get(tile.getId());
            if (fastCache || regions.contains(region)) return region;
        }
        int x = tile.getMinX();
        int z = tile.getMinZ();
        Region region = regions.stream()
                .filter(rg -> rg.getArea().inRegion(x, z, false))
                .findFirst()
                .orElseGet(this::getGlobalRegion);
        regionCache.put(tile.getId(), region);
        return region;
    }

    private Region get(int x, int z, boolean fastCache, Collection<Region> regions) {
        Tile tile = Tile.fromXZ(x, z).validOrNull();
        return get(tile, fastCache, regions);
    }

    @Override
    public @NonNull Region get(@NonNull Location location) {
        return get(location.getBlockX(), location.getBlockZ(), true, regionMap.values());
    }

    @Override
    public Optional<Region> getRegion(@NonNull UUID id) {
        return Optional.ofNullable(regionMap.get(id));
    }

    @Override
    public @NonNull Stream<Region> getRegions() {
        return regionMap.values().stream();
    }

    private Stream<Region> getNeighbours(Region region, boolean noCorners, boolean fastCache, Collection<Region> regions) {
        Tile min = Tile.fromPoint(region.getArea().getMinPoint(false)).add(-1, -1);
        Tile max = Tile.fromPoint(region.getArea().getMaxPoint(false)).add(1, 1);
        if (min == null || max == null) return Stream.empty(); // TODO: Maybe fix this?
        Set<Region> neighbours = new HashSet<>();

        for (int x = min.getTileX() + (noCorners ? 1 : 0); x <= max.getTileX() - (noCorners ? 1 : 0); x++) {

        }

            for (int x = minPoint.getX() + (noCorners ? 18 : 0); x <= maxPoint.getX() - (noCorners ? 19 : 0); x += 19) {
                int minZ = minPoint.getZ();
                int maxZ = maxPoint.getZ();
                neighbours.add(get(x, minZ, fastCache, regions));
                neighbours.add(get(x, maxZ, fastCache, regions));
            }

        for (int z = minPoint.getZ() + 18; z <= maxPoint.getZ() - 19; z += 19) {
            int minX = minPoint.getX();
            int maxX = maxPoint.getX();
            neighbours.add(get(minX, z, fastCache, regions));
            neighbours.add(get(maxX, z, fastCache, regions));
        }

        neighbours.remove(getGlobalRegion());
        return neighbours.stream();
    }

    public Stream<DynamicRegion> getNeighbours(Region region) {
        return getNeighbours(region, false, true, regionMap.values())
                .filter(DynamicRegion.class::isInstance)
                .map(DynamicRegion.class::cast);
    }

    public Stream<Region> getConnectedRegions(Region region) {
        Set<Region> regions = regionTypeMap.get(region.getType());

        Set<Region> connected = new HashSet<>();
        LinkedHashSet<Region> current = new LinkedHashSet<>();
        current.add(region);

        while (!current.isEmpty()) {
            Region r = current.removeFirst();
            if (!connected.add(r)) continue;
            getNeighbours(r, true, false, regions).forEach(current::add);
        }

        return connected.stream();
    }
}
