/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2025 SteamWar.de-Serverteam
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

package de.steamwar.hullhider;

import com.comphenix.tinyprotocol.TinyProtocol;
import com.mojang.authlib.GameProfile;
import de.steamwar.core.CraftbukkitWrapper;
import de.steamwar.core.ProtocolWrapper;
import de.steamwar.entity.REntity;
import de.steamwar.techhider.ObfuscationConfig;
import it.unimi.dsi.fastutil.shorts.Short2ObjectArrayMap;
import lombok.AllArgsConstructor;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.block.data.CraftBlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.stream.IntStream;

public class Hull {

    private static final IntVector[] NO_BRANCHES = new IntVector[0];
    private static final int ALL_FACES = 0b111111;
    private static final byte UNKNOWN_FACES = -1;

    private final Plugin plugin;
    private final World world;
    @Getter
    private final HullRegion region;
    private final boolean groundVisible;
    private final ObfuscationConfig obfuscation;
    private final IntVector[] directions;

    private final byte[] fullFaces; // The faces of each block that are fully covered, see face()
    private byte[] fullFacesByState; // Cache, per hull as the hidden blocks differ
    private final BitSet visibility;
    private final HashMap<IntVector, BitSet> visibilityDirections = new HashMap<>(); // The blocks the rays of each direction got inside
    private final HashMap<IntVector, IntVector[]> branches = new HashMap<>(); // The diagonal directions a ray along a single axis branches into
    private final StepBeside[] stepsBeside; // The steps that can lead into or past a block, see uncoverBeside()
    private final HashSet<IntVector> uncoveredSurface = new HashSet<>();

    private final Viewers viewers;
    // Concurrent as it is read on netty threads, keyed by entity id
    private final Map<Integer, Entity> entities = new ConcurrentHashMap<>();
    private final Set<REntity> rentities = ConcurrentHashMap.newKeySet();

    /**
     * @param groundVisible whether the bottom layer of the region is uncovered (if the region does not reach the ground)
     * @param obfuscation   the techhider applied to the hull, the blocks it hides occlude as they are replaced by an occluding block
     * @param viewers       which players may see the hull contents, a new instance for every hull
     */
    public Hull(Plugin plugin, World world, HullRegion region, boolean groundVisible, ObfuscationConfig obfuscation, Viewers viewers) {
        this.plugin = plugin;
        this.world = world;
        this.region = region;
        this.groundVisible = groundVisible;
        this.obfuscation = obfuscation;
        this.viewers = viewers;
        this.fullFaces = new byte[region.volume()];
        this.visibility = new BitSet(region.volume());

        directions = IntStream.range(0, 27)
                .mapToObj(v -> new IntVector(v % 3 - 1, (v / 3) % 3 - 1, v / 9 - 1))
                .toArray(IntVector[]::new);

        for (IntVector direction : directions) {
            visibilityDirections.put(direction, new BitSet(region.volume()));
            branches.put(direction, direction.sqLength() == 1
                    ? Arrays.stream(directions).filter(v -> v.sqLength() >= 2 && dot(v, direction) == 1).toArray(IntVector[]::new)
                    : NO_BRANCHES);
        }
        stepsBeside = computeStepsBeside();
    }

    /**
     * @return the bit of the face of a block in the single-axis direction
     */
    private static int face(int dx, int dy, int dz) {
        if (dx != 0) return dx > 0 ? 1 : 1 << 1;
        if (dy != 0) return dy > 0 ? 1 << 2 : 1 << 3;
        return dz > 0 ? 1 << 4 : 1 << 5;
    }

    private int fullFacesOf(BlockState state) {
        if (fullFacesByState == null) {
            fullFacesByState = new byte[net.minecraft.world.level.block.Block.BLOCK_STATE_REGISTRY.size()];
            Arrays.fill(fullFacesByState, UNKNOWN_FACES);
        }

        int id = net.minecraft.world.level.block.Block.getId(state);
        if (fullFacesByState[id] == UNKNOWN_FACES) {
            fullFacesByState[id] = (byte) computeFullFaces(state);
        }
        return fullFacesByState[id];
    }

    // The faces that hide what is behind them, mostly as the client culls them
    private int computeFullFaces(BlockState state) {
        // Hidden blocks are replaced by an occluding block, the same decision as the techhider's
        if (obfuscation.hidesBlock(state.getBlock()) || obfuscation.hidesBlockState(state)) return ALL_FACES;

        VoxelShape shape;
        if (state.canOcclude()) {
            shape = state.getOcclusionShape();
        } else if (state.getBlock() instanceof DoorBlock || state.getBlock() instanceof TrapDoorBlock) {
            // Their panel covers a face, although the client does not cull the faces behind them
            shape = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        } else {
            return 0;
        }

        int faces = 0;
        for (Direction direction : Direction.values()) {
            if (net.minecraft.world.level.block.Block.isFaceFull(shape, direction)) {
                faces |= face(direction.getStepX(), direction.getStepY(), direction.getStepZ());
            }
        }
        return faces;
    }

    public boolean isBlockHidden(Player player, int x, int y, int z) {
        return region.contains(x, y, z) && !isViewer(player) && !visibility.get(region.toIndex(x, y, z));
    }

    public boolean isEntityHidden(Player player, int entityId) {
        return player.getEntityId() != entityId && entities.containsKey(entityId) && !isViewer(player);
    }

    public boolean isViewer(Player player) {
        return player != null && viewers.isViewer(player);
    }

    /**
     * Adds the player to the {@link Viewers}, which decide whether the player may see the hull contents afterwards.
     */
    public void addViewer(Player player) {
        boolean wasViewer = isViewer(player);
        viewers.addViewer(player);
        updateEntities(player, wasViewer);
    }

    /**
     * Removes the player from the {@link Viewers}, which decide whether the player may see the hull contents afterwards.
     */
    public void removeViewer(Player player) {
        boolean wasViewer = isViewer(player);
        viewers.removeViewer(player);
        updateEntities(player, wasViewer);
    }

    private void updateEntities(Player player, boolean wasViewer) {
        if (isViewer(player)) {
            if (!wasViewer) {
                for (Entity entity : entities.values()) {
                    trackEntity(player, entity);
                }
            }
        } else {
            // Also hides the entities from players that joined after they were hidden
            for (Entity entity : entities.values()) {
                if (!player.equals(entity)) untrackEntity(player, entity);
            }
        }
        // techhider triggers block change sending
    }

    /**
     * Resets the player to the default viewer state, e.g. when leaving.
     */
    public void forgetViewer(Player player) {
        viewers.removeViewer(player);
    }

    public void checkEntity(Entity entity) {
        Location location = entity.getLocation();
        if (region.contains(location) && !visibility.get(new IntVector(location).toId(region))) {
            if (entities.put(entity.getEntityId(), entity) == null) {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (!isViewer(player) && !player.equals(entity)) untrackEntity(player, entity);
                }
            }
        } else {
            if (entities.remove(entity.getEntityId()) != null) {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (!isViewer(player) && !player.equals(entity)) trackEntity(player, entity);
                }
            }
        }
    }

    public void trackEntity(Player player, Entity entity) {
        if (entity instanceof Player) {
            TinyProtocol.instance.sendPacket(player, ProtocolWrapper.playerInfoPacketConstructor(ProtocolWrapper.PlayerInfoAction.REMOVE, new GameProfile(entity.getUniqueId(), entity.getName()), GameMode.CREATIVE));
        }

        player.showEntity(plugin, entity);
    }

    public void untrackEntity(Player player, Entity entity) {
        player.hideEntity(plugin, entity);

        if (entity instanceof Player) {
            TinyProtocol.instance.sendPacket(player, ProtocolWrapper.playerInfoPacketConstructor(ProtocolWrapper.PlayerInfoAction.ADD, new GameProfile(entity.getUniqueId(), entity.getName()), GameMode.CREATIVE));
        }
    }

    public void removeEntity(Entity entity) {
        entities.remove(entity.getEntityId());
    }

    public void checkREntity(REntity entity) {
        Location location = new Location(world, entity.getX(), entity.getY(), entity.getZ());
        if (region.contains(location) && !visibility.get(new IntVector(location).toId(region))) {
            if (rentities.add(entity)) entity.hide(true);
        } else {
            if (rentities.remove(entity)) entity.hide(false);
        }
    }

    public void removeREntity(REntity entity) {
        rentities.remove(entity);
    }

    /**
     * Shows all entities hidden by this hull again, used when the hull is removed.
     */
    public void reveal() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (isViewer(player)) continue;

            for (Entity entity : entities.values()) {
                if (!player.equals(entity)) trackEntity(player, entity);
            }
        }
        entities.clear();

        for (REntity entity : rentities) {
            entity.hide(false);
        }
        rentities.clear();
    }

    /**
     * Resends the chunks of this hull the player has loaded, so they are encoded with the current visibility.
     */
    public void resendChunks(Player player) {
        if (player.getWorld() != world) return;

        region.forEachChunk((chunkX, chunkZ) -> {
            if (player.isChunkSent(Chunk.getChunkKey(chunkX, chunkZ))) {
                CraftbukkitWrapper.sendChunk(player, chunkX, chunkZ);
            }
        });
    }

    public void fill(boolean visible) {
        visibility.set(0, visibility.size(), visible);
        Arrays.fill(fullFaces, (byte) (visible ? 0 : ALL_FACES));
        uncoveredSurface.clear();
        for (BitSet directionalVisibility : visibilityDirections.values()) {
            directionalVisibility.set(0, directionalVisibility.size(), visible);
        }
    }

    public void initialize() {
        visibility.clear();
        uncoveredSurface.clear();
        for (BitSet directionalVisibility : visibilityDirections.values()) {
            directionalVisibility.clear();
        }

        long start = System.currentTimeMillis();
        ServerLevel level = ((CraftWorld) world).getHandle();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        region.forEach((x, y, z) -> fullFaces[region.toIndex(x, y, z)] = (byte) fullFacesOf(level.getBlockState(pos.set(x, y, z))));
        forEachBorder((root, direction) -> startRay(new NullList<>(), root, direction));
        plugin.getLogger().log(Level.INFO, () -> "[HullHider] initialisation finished: " + (System.currentTimeMillis() - start) + " ms, visible blocks: " + visibility.cardinality());
    }

    public void updateBlockVisibility(Block b, BlockData changedData) {
        IntVector root = new IntVector(b.getX(), b.getY(), b.getZ());
        if (root.notInRegion(region)) return;   

        int id = root.toId(region);
        // Faces only open up, the hull never hides anything again
        int faces = fullFaces[id] & fullFacesOf(((CraftBlockData) changedData).getState());
        if (faces == fullFaces[id]) return;
        fullFaces[id] = (byte) faces;

        List<IntVector> uncovered = new ArrayList<>();
        // Rays inside the block that could not leave it
        for (Map.Entry<IntVector, BitSet> directionalVisibility : visibilityDirections.entrySet()) {
            if (directionalVisibility.getValue().get(id)) {
                directionalVisibility.getValue().clear(id);
                uncoverBlocks(uncovered, root, directionalVisibility.getKey());
            }
        }
        // Rays that could not get into the block or past it
        uncoverBeside(uncovered, root);
        forEachBorderStart(root, direction -> startRay(uncovered, root, direction));

        uncoveredSurface.addAll(uncovered);
        uncoveredSurface.remove(root);
    }

    /**
     * Continues the rays inside the blocks in front of the block, or of which a diagonal ray moves past the block.
     */
    private void uncoverBeside(List<IntVector> uncovered, IntVector root) {
        for (StepBeside step : stepsBeside) {
            int x = root.x - step.part.x;
            int y = root.y - step.part.y;
            int z = root.z - step.part.z;
            if (!region.contains(x, y, z)) continue;

            int id = region.toIndex(x, y, z);
            for (BitSet ray : step.rays) {
                if (ray.get(id)) {
                    uncoverNext(uncovered, new IntVector(x, y, z), step.direction, step.directionalVisibility, step.branchDirections);
                    break;
                }
            }
        }
    }

    /**
     * The block lies in front of or beside the start of a step if it is the start moved along some or all axes of the direction.
     * The rays of the direction and the rays along a single axis branching into it take the step.
     */
    private StepBeside[] computeStepsBeside() {
        List<StepBeside> steps = new ArrayList<>();
        for (IntVector direction : directions) {
            if (direction.sqLength() == 0) continue;

            BitSet[] rays = Arrays.stream(directions)
                    .filter(ray -> ray.equals(direction) || ray.sqLength() == 1 && direction.sqLength() > 1 && dot(ray, direction) == 1)
                    .map(visibilityDirections::get)
                    .toArray(BitSet[]::new);
            for (IntVector part : directions) {
                if (part.sqLength() > 0 && isPartOf(part, direction)) {
                    steps.add(new StepBeside(direction, part, visibilityDirections.get(direction), branches.get(direction), rays));
                }
            }
        }
        return steps.toArray(new StepBeside[0]);
    }

    private record StepBeside(IntVector direction, IntVector part, BitSet directionalVisibility, IntVector[] branchDirections, BitSet[] rays) {
    }

    private static boolean isPartOf(IntVector part, IntVector direction) {
        return (part.x == 0 || part.x == direction.x)
                && (part.y == 0 || part.y == direction.y)
                && (part.z == 0 || part.z == direction.z);
    }

    private static int dot(IntVector a, IntVector b) {
        return a.x * b.x + a.y * b.y + a.z * b.z;
    }

    public void sendUncoveredBlocks() {
        Map<IntVector, List<IntVector>> sectionWise = new HashMap<>();

        for (IntVector uncovered : uncoveredSurface) {
            sectionWise.computeIfAbsent(new IntVector(uncovered.x >> 4, uncovered.y >> 4, uncovered.z >> 4), section -> new ArrayList<>()).add(uncovered);
        }
        uncoveredSurface.clear();

        for (Map.Entry<IntVector, List<IntVector>> entry : sectionWise.entrySet()) {
            Object result;
            List<IntVector> changes = entry.getValue();
            Object[] blockdata = new Object[changes.size()];
            for (int i = 0; i < blockdata.length; i++) {
                IntVector change = changes.get(i);
                blockdata[i] = ((CraftBlockData) world.getBlockData(change.getX(), change.getY(), change.getZ())).getState();
            }

            if (changes.size() > 1) {
                IntVector section = changes.get(0);
                section = new IntVector(section.getX() >> 4, section.getY() >> 4, section.getZ() >> 4);
                int xOffset = 16 * section.getX();
                int yOffset = 16 * section.getY();
                int zOffset = 16 * section.getZ();

                short[] pos = new short[changes.size()];
                for (int i = 0; i < changes.size(); i++) {
                    IntVector change = changes.get(i);

                    pos[i] = (short) (((change.getX() - xOffset) << 8) + ((change.getZ() - zOffset) << 4) + (change.getY() - yOffset));
                }

                result = new ClientboundSectionBlocksUpdatePacket(SectionPos.of(section.getX(), section.getY(), section.getZ()), new Short2ObjectArrayMap<>(pos, blockdata, blockdata.length));
            } else {
                IntVector pos = changes.get(0);
                result = new ClientboundBlockUpdatePacket(new BlockPos(pos.getX(), pos.getY(), pos.getZ()), (BlockState) blockdata[0]);
            }
            Object packet = result;
            Bukkit.getOnlinePlayers().stream().filter(player -> !isViewer(player)).forEach(player -> TinyProtocol.instance.sendPacket(player, packet));
        }
    }

    // The rays forEachBorder starts at the block
    private void forEachBorderStart(IntVector block, Consumer<IntVector> f) {
        if (groundVisible && block.y == region.getMinY()) f.accept(new IntVector(0, 1, 0));
        if (block.y == region.getMaxY() - 1) f.accept(new IntVector(0, -1, 0));
        if (block.z == region.getMinZ()) f.accept(new IntVector(0, 0, 1));
        if (block.z == region.getMaxZ() - 1) f.accept(new IntVector(0, 0, -1));
        if (block.x == region.getMinX()) f.accept(new IntVector(1, 0, 0));
        if (block.x == region.getMaxX() - 1) f.accept(new IntVector(-1, 0, 0));
    }

    private void forEachBorder(BiConsumer<IntVector, IntVector> f) {
        for (int x = region.getMinX(); x < region.getMaxX(); x++) {
            for (int z = region.getMinZ(); z < region.getMaxZ(); z++) {
                if (groundVisible) {
                    f.accept(new IntVector(x, region.getMinY(), z), new IntVector(0, 1, 0));
                }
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

    /**
     * Starts a ray at the border of the region, coming from outside.
     */
    private void startRay(List<IntVector> uncovered, IntVector block, IntVector direction) {
        if (faceFull(block.x, block.y, block.z, -direction.x, -direction.y, -direction.z)) {
            reveal(uncovered, block, block.toId(region));
        } else {
            uncoverBlocks(uncovered, block, direction);
        }
    }

    private void uncoverBlocks(List<IntVector> uncovered, IntVector block, IntVector direction) {
        uncoverBlocks(uncovered, block, direction, visibilityDirections.get(direction), branches.get(direction));
    }

    /**
     * Continues a ray that got inside the block.
     */
    private void uncoverBlocks(List<IntVector> uncovered, IntVector block, IntVector direction, BitSet directionalVisibility, IntVector[] branchDirections) {
        if (block.notInRegion(region)) return;

        int id = block.toId(region);
        if (directionalVisibility.get(id)) return;
        directionalVisibility.set(id);
        reveal(uncovered, block, id);

        uncoverNext(uncovered, block, direction, directionalVisibility, branchDirections);
        for (IntVector branchDirection : branchDirections) {
            uncoverNext(uncovered, block, branchDirection, visibilityDirections.get(branchDirection), NO_BRANCHES);
        }
    }

    private void uncoverNext(List<IntVector> uncovered, IntVector block, IntVector direction, BitSet directionalVisibility, IntVector[] branchDirections) {
        int x = block.x + direction.x;
        int y = block.y + direction.y;
        int z = block.z + direction.z;
        // The cheap checks first: most blocks were already reached from this direction
        if (!region.contains(x, y, z) || directionalVisibility.get(region.toIndex(x, y, z))) return;

        if (canMove(block.x, block.y, block.z, direction.x, direction.y, direction.z, true)) {
            uncoverBlocks(uncovered, new IntVector(x, y, z), direction, directionalVisibility, branchDirections);
            return;
        }

        // The ray might still reach the face of the next block, mostly it is visible already
        int id = region.toIndex(x, y, z);
        if (!visibility.get(id) && canMove(block.x, block.y, block.z, direction.x, direction.y, direction.z, false)) {
            reveal(uncovered, new IntVector(x, y, z), id);
        }
    }

    private void reveal(List<IntVector> uncovered, IntVector block, int id) {
        if (!visibility.get(id)) {
            visibility.set(id);
            uncovered.add(block);
        }
    }

    /**
     * A ray moves along the single axes of its direction one after another, in any order that does not pass a full face.
     * So a diagonal ray does not pass between blocks that only touch at an edge or corner.
     *
     * @param enter whether the ray has to get inside the target block, otherwise reaching its face suffices
     */
    private boolean canMove(int x, int y, int z, int dx, int dy, int dz, boolean enter) {
        if (dx == 0 && dy == 0 && dz == 0) return true;

        // The blocks in between have to be entered
        return (dx != 0 && canCross(x, y, z, dx, 0, 0, enter || dy != 0 || dz != 0) && canMove(x + dx, y, z, 0, dy, dz, enter))
                || (dy != 0 && canCross(x, y, z, 0, dy, 0, enter || dx != 0 || dz != 0) && canMove(x, y + dy, z, dx, 0, dz, enter))
                || (dz != 0 && canCross(x, y, z, 0, 0, dz, enter || dx != 0 || dy != 0) && canMove(x, y, z + dz, dx, dy, 0, enter));
    }

    /**
     * @return whether a ray inside the block can leave it to the neighbouring block in the single-axis direction (and enter it)
     */
    private boolean canCross(int x, int y, int z, int dx, int dy, int dz, boolean enter) {
        return !faceFull(x, y, z, dx, dy, dz) && (!enter || !faceFull(x + dx, y + dy, z + dz, -dx, -dy, -dz));
    }

    private boolean faceFull(int x, int y, int z, int dx, int dy, int dz) {
        return (fullFaces[region.toIndex(x, y, z)] & face(dx, dy, dz)) != 0;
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

        public boolean notInRegion(HullRegion region) {
            return !region.contains(x, y, z);
        }

        public int toId(HullRegion region) {
            return region.toIndex(x, y, z);
        }

        public IntVector add(int x, int y, int z) {
            return new IntVector(this.x + x, this.y + y, this.z + z);
        }

        public IntVector add(IntVector v) {
            return add(v.x, v.y, v.z);
        }

        public int sqLength() {
            return x * x + y * y + z * z;
        }

        @Override
        public int hashCode() {
            return y << 24 ^ x << 12 ^ z;
        }

        @Override
        public boolean equals(Object o) {
            if (o == null || this.getClass() != o.getClass()) {
                return false;
            }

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
