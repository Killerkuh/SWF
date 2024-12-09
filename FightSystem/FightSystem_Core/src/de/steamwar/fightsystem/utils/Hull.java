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

package de.steamwar.fightsystem.utils;

import com.comphenix.tinyprotocol.TinyProtocol;
import de.steamwar.entity.REntity;
import de.steamwar.fightsystem.Config;
import de.steamwar.fightsystem.FightSystem;
import de.steamwar.fightsystem.fight.FightTeam;
import de.steamwar.techhider.BlockIds;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.logging.Level;

public class Hull {

    private static final boolean DEBUG = false;
    private static final int AIR = BlockIds.impl.materialToId(Material.AIR);
    private static final int RED_GLASS = BlockIds.impl.materialToId(Material.STONE);
    private static final int GLASS = BlockIds.impl.materialToId(Material.GLASS);

    private static final IntVector[] DIRECTIONS = new IntVector[]{
            new IntVector(-1, -1, -1),
            new IntVector(-1, -1, 0),
            new IntVector(-1, -1, 1),
            new IntVector(-1, 0, -1),
            new IntVector(-1, 0, 0),
            new IntVector(-1, 0, 1),
            new IntVector(-1, 1, -1),
            new IntVector(-1, 1, 0),
            new IntVector(-1, 1, 1),
            new IntVector(0, -1, -1),
            new IntVector(0, -1, 0),
            new IntVector(0, -1, 1),
            new IntVector(0, 0, -1),
            new IntVector(0, 0, 1),
            new IntVector(0, 1, -1),
            new IntVector(0, 1, 0),
            new IntVector(0, 1, 1),
            new IntVector(1, -1, -1),
            new IntVector(1, -1, 0),
            new IntVector(1, -1, 1),
            new IntVector(1, 0, -1),
            new IntVector(1, 0, 0),
            new IntVector(1, 0, 1),
            new IntVector(1, 1, -1),
            new IntVector(1, 1, 0),
            new IntVector(1, 1, 1),
    };

    private static boolean isOccluding(Material material) {
        return material.isOccluding() || Config.HiddenBlocks.contains(material);
    }

    private final Region region;
    private final boolean groundVisible;

    private final BitSet occluding;
    private final BitSet visibility;
    private final Int2IntMap visibilityDirections = new Int2IntOpenHashMap(); // Contains the visible directions of each occluding visible block
    private final Set<IntVector> uncoveredSurface = new HashSet<>();

    private final HashSet<Player> players = new HashSet<>();
    private final Set<Entity> entities = new HashSet<>();
    private final Set<REntity> rentities = new HashSet<>();

    public Hull(FightTeam team) {
        this.region = team.getSchemRegion();
        this.groundVisible = region.getMinY() != Config.PlayerRegion.getMinY();
        this.occluding = new BitSet(region.volume());
        this.visibility = new BitSet(region.volume());
    }

    public boolean blockPrecise(Player player, int chunkX, int chunkY, int chunkZ) {
        return players.contains(player) && !region.chunkSectionOutside(chunkX, chunkY, chunkZ);
    }

    public boolean isBlockHidden(Player player, int x, int y, int z) {
        return region.inRegion(x, y, z) && players.contains(player) && !visibility.get(((y - region.getMinY()) * region.getSizeZ() + (z - region.getMinZ())) * region.getSizeX() + (x - region.getMinX()));
    }

    public boolean isLocationHidden(Player player, Location location) {
        return players.contains(player) && region.inRegion(location) && !visibility.get(new IntVector(location).toId(region));
    }

    public void addPlayer(Player player) {
        if(players.add(player)) {
            for(Entity entity : entities)
                BlockIdWrapper.impl.untrackEntity(player, entity.getEntityId());
        }
    }

    public void removePlayer(Player player, boolean activeRemoval) {
        if(players.remove(player) && activeRemoval) {
            for(Entity entity : entities)
                BlockIdWrapper.impl.trackEntity(player, entity.getEntityId());
            // techhider triggers block change sending
        }
    }

    public void checkEntity(Entity entity) {
        Location location = entity.getLocation();
        if(region.inRegion(location) && !visibility.get(new IntVector(location).toId(region))) {
            if(entities.add(entity)) {
                for(Player player : players)
                    BlockIdWrapper.impl.untrackEntity(player, entity.getEntityId());
            }
        } else {
            if(entities.remove(entity)) {
                for(Player player : players)
                    BlockIdWrapper.impl.trackEntity(player, entity.getEntityId());
            }
        }
    }

    public void removeEntity(Entity entity) {
        entities.remove(entity);
    }

    public void checkREntity(REntity entity) {
        Location location = new Location(Config.world, entity.getX(), entity.getY(), entity.getZ());
        if(region.inRegion(location) && !visibility.get(new IntVector(location).toId(region))) {
            if(rentities.add(entity))
                entity.hide(true);
        } else {
            if(rentities.remove(entity))
                entity.hide(false);
        }
    }

    public void removeREntity(REntity entity) {
        rentities.remove(entity);
    }

    public void initialize() {
        visibility.clear();
        occluding.clear();
        visibilityDirections.clear();

        long start = System.currentTimeMillis();
        region.forEach((x, y, z) -> {
            IntVector block = new IntVector(x, y, z);
            if (isOccluding(Config.world.getBlockAt(x, y, z).getType()))
                occluding.set(block.toId(region));
        });
        forEachBorder((root, direction) -> updateBlocks(new NullList<>(), root, direction));
        FightSystem.getPlugin().getLogger().log(Level.INFO, () -> "[HullHider] initialisation finished: " + (System.currentTimeMillis() - start) + " ms, visible blocks: " + visibility.cardinality());

        if(DEBUG) {
            region.forEach((x, y, z) -> {
                int id = new IntVector(x, y, z).toId(region);
                BlockIdWrapper.impl.setBlock(Config.world, x, y + Config.BlueExtendRegion.getSizeY(), z, visibility.get(id) ? (occluding.get(id) ? RED_GLASS : AIR) : GLASS);
            });
        }
    }

    public void updateBlockVisibility(Block b, Material changedType) {
        IntVector root = new IntVector(b.getX(), b.getY(), b.getZ());
        if (root.notInRegion(region))
            return;

        int id = root.toId(region);
        if (!occluding.get(id) || isOccluding(changedType))
            return;

        occluding.clear(id);
        if(!visibility.get(id))
            return;

        List<IntVector> uncovered = new ArrayList<>();
        int directions = visibilityDirections.remove(id);
        for(IntVector direction : DIRECTIONS) {
            if((directionId(direction) & directions) != 0)
                updateBlocks(uncovered, root, direction);
        }

        if(uncovered.isEmpty())
            return;

        Set<IntVector> uncoveredSet = new HashSet<>(uncovered);
        Iterator<Entity> it = entities.iterator();
        while(it.hasNext()) {
            Entity entity = it.next();
            if(uncoveredSet.contains(new IntVector(entity.getLocation()))) {
                it.remove();
                for(Player player : players)
                    BlockIdWrapper.impl.trackEntity(player, entity.getEntityId());
            }
        }

        Iterator<REntity> rit = rentities.iterator();
        while(rit.hasNext()) {
            REntity entity = rit.next();
            if(uncoveredSet.contains(new IntVector(new Location(Config.world, entity.getX(), entity.getY(), entity.getZ())))) {
                rit.remove();
                entity.hide(false);
            }
        }

        uncoveredSurface.addAll(uncoveredSet);
        uncoveredSurface.remove(root);
    }

    public void sendUncoveredBlocks() {
        Map<IntVector, List<IntVector>> sectionWise = new HashMap<>();

        for(IntVector uncovered : uncoveredSurface) {
            sectionWise.computeIfAbsent(new IntVector(uncovered.x >> 4, uncovered.y >> 4, uncovered.z >> 4), section -> new ArrayList<>()).add(uncovered);
        }
        uncoveredSurface.clear();

        for (Map.Entry<IntVector, List<IntVector>> entry : sectionWise.entrySet()) {
            Object packet = HullHiderWrapper.impl.generateBlockChangePacket(entry.getValue());
            if(packet == null)
                continue;

            players.forEach(player -> TinyProtocol.instance.sendPacket(player, packet));
        }
    }

    private void forEachBorder(BiConsumer<IntVector, IntVector> f) {
        for (int x = region.getMinX(); x < region.getMaxX(); x++) {
            for (int z = region.getMinZ(); z < region.getMaxZ(); z++) {
                if (groundVisible)
                    f.accept(new IntVector(x, region.getMinY(), z), new IntVector(0, 1, 0));
                f.accept(new IntVector(x, region.getMaxY() - 1, z), new IntVector(0, -1, 0));
            }
        }

        for (int x = region.getMinX(); x < region.getMaxX(); x++) {
            for (int y = region.getMinY(); y < region.getMaxY(); y++) {
                f.accept(new IntVector(x, y, region.getMinZ()), new IntVector(0, 0, 1));
                f.accept(new IntVector(x, y, region.getMaxZ() - 1), new IntVector(0, 0, -1));
            }
        }

        for (int z = region.getMinZ(); z < region.getMaxZ(); z++) {
            for (int y = region.getMinY(); y < region.getMaxY(); y++) {
                f.accept(new IntVector(region.getMinX(), y, z), new IntVector(1, 0, 0));
                f.accept(new IntVector(region.getMaxX() - 1, y, z), new IntVector(-1, 0, 0));
            }
        }
    }

    private void updateBlocks(List<IntVector> uncovered, IntVector block, IntVector direction) {
        if (block.notInRegion(region))
            return;

        int id = block.toId(region);
        if (!visibility.get(id)) {
            visibility.set(id);
            uncovered.add(block);
        }

        if (occluding.get(id)) {
            visibilityDirections.compute(id, (pos, v) -> (v == null ? 0 : v) + directionId(direction));
            return;
        }

        updateBlocks(uncovered, block.add(direction), direction);
        if(direction.x*direction.x + direction.y*direction.y + direction.z*direction.z > 1) // If direction diagonal
            return;

        for(IntVector branchDirection : DIRECTIONS) {
            if(!branchDirection.equals(direction) && direction.x*branchDirection.x + direction.y*branchDirection.y + direction.z*branchDirection.z == 1) // If branch direction diagonal pointing towards direction
                updateBlocks(uncovered, block.add(branchDirection), branchDirection);
        }
    }

    private int directionId(IntVector v) {
        return 9*(v.z+1) + 3*(v.y+1) + (v.x+1);
    }


    @Getter
    @AllArgsConstructor
    public static class IntVector {
        private final int x;
        private final int y;
        private final int z;

        public IntVector(Location location) {
            this.x = location.getBlockX();
            this.y = location.getBlockY();
            this.z = location.getBlockZ();
        }

        public boolean notInRegion(Region region) {
            return !region.inRegion(x, y, z);
        }

        public int toId(Region region) {
            return ((y - region.getMinY()) * region.getSizeZ() + (z - region.getMinZ())) * region.getSizeX() + (x - region.getMinX());
        }

        public IntVector add(int x, int y, int z) {
            return new IntVector(this.x + x, this.y + y, this.z + z);
        }

        public IntVector add(IntVector v) {
            return add(v.x, v.y, v.z);
        }

        @Override
        public int hashCode() {
            return y << 24 ^ x << 12 ^ z;
        }

        @Override
        public boolean equals(Object o) {
            if(o == null || this.getClass() != o.getClass())
                return false;

            IntVector v = (IntVector) o;
            return x == v.x && y == v.y && z == v.z;
        }

        @Override
        public String toString() {
            return x + "," + y + "," + z;
        }
    }

    private static class NullList<E> extends AbstractList<E> {
        @Override
        public void add(int index, E element) {
            // Straight to /dev/null!
        }

        @Override
        public E get(int index) {
            return null;
        }

        @Override
        public int size() {
            return 0;
        }
    }
}
