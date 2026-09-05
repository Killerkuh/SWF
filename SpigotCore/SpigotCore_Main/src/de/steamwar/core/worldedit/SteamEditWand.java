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

package de.steamwar.core.worldedit;

import com.comphenix.tinyprotocol.TinyProtocol;
import com.sk89q.worldedit.IncompleteRegionException;
import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.bukkit.WorldEditPlugin;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.RegionSelector;
import com.sk89q.worldedit.regions.selector.limit.PermissiveSelectorLimits;
import com.sk89q.worldedit.world.World;
import de.steamwar.core.Core;
import de.steamwar.core.SWPlayer;
import de.steamwar.entity.CWireframe;
import de.steamwar.entity.REntityServer;
import de.steamwar.inventory.SWItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.*;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.RayTraceResult;

import java.util.List;

public class SteamEditWand implements Listener {

    public static final Material MATERIAL = Material.GOLDEN_AXE;
    public static final String NAME = "§eSteam§8Edit §7Wand";
    public static final String[] LORE = {
            "§eL-Click§8: §7Set Pos1",
            "§eR-Click§8: §7Set Pos2",
            "§eShift §8+ §eR-Click§8: §7Set Pos2 or Expand Selection",
            "§eM-Click§8: §7Select connected",
            "§eSwap-Hands§8: §7Open CUI"
    };
    public static final ItemStack ITEM = new SWItem(MATERIAL, NAME).setLore(LORE).getItemStack();

    private boolean noWand(Player player) {
        return player.getInventory().getItemInMainHand().getType() != SteamEditWand.MATERIAL;
    }

    private final WorldEditPlugin we;

    SteamEditWand() {
        we = WorldEditWrapper.getWorldEditPlugin();
        Bukkit.getPluginManager().registerEvents(this, Core.getInstance());

        TinyProtocol.instance.addFilter(ServerboundSwingPacket.class, this::leftClick);
        TinyProtocol.instance.addFilter(ServerboundInteractPacket.class, (player, packet) -> {
            if (packet.isAttack()) {
                return leftClick(player, packet);
            } else {
                return rightClick(player, packet);
            }
        });
        TinyProtocol.instance.addFilter(ServerboundUseItemPacket.class, this::rightClick);
        TinyProtocol.instance.addFilter(ServerboundUseItemOnPacket.class, this::rightClick);
        TinyProtocol.instance.addFilter(ServerboundPickItemFromBlockPacket.class, this::middleClick);
        TinyProtocol.instance.addFilter(ServerboundPlayerActionPacket.class, this::swapHands);
        TinyProtocol.instance.addFilter(ServerboundMovePlayerPacket.Pos.class, this::movePlayerPacket);
        TinyProtocol.instance.addFilter(ServerboundMovePlayerPacket.Rot.class, this::movePlayerPacket);
        TinyProtocol.instance.addFilter(ServerboundMovePlayerPacket.PosRot.class, this::movePlayerPacket);

        Bukkit.getScheduler().runTaskTimer(Core.getInstance(), () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (noWand(player)) SWPlayer.of(player).removeComponent(SWEditCursor.class);
            }
        }, 1, 1);
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (noWand(event.getPlayer())) return;
        event.setCancelled(true);
    }

    public static class SWEditCursor implements SWPlayer.Component {
        private Player player;
        private REntityServer entityServer = new REntityServer();
        private CWireframe wireframe;

        @Override
        public void onMount(SWPlayer player) {
            this.player = player.getPlayer();
            entityServer.addPlayer(player.getPlayer());
            wireframe = new CWireframe(entityServer);
        }

        @Override
        public void onUnmount(SWPlayer player) {
            entityServer.close();
        }

        public void setLocation(Location location) {
            wireframe.setPos1And2(location, location);
            wireframe.setBlock(WorldEditRendererCUIEditor.Type.CURSOR.getMaterial(player).createBlockData());
        }
    }

    private Packet<?> leftClick(Player player, Packet<?> packet) {
        if (noWand(player)) return packet;
        if (player.getOpenInventory().getType() != InventoryType.CREATIVE) return packet;
        double distance = WorldEditRendererCUIEditor.Type.CURSOR.getWidth(player).blocks;
        RayTraceResult result = player.rayTraceBlocks(distance, FluidCollisionMode.NEVER);
        if (result == null) return packet;
        Block block = result.getHitBlock();
        if (block == null) return packet;
        BlockVector3 pos1 = BlockVector3.at(block.getX(), block.getY(), block.getZ());
        setPos1(player, pos1);
        return null;
    }

    private void setPos1(Player player, BlockVector3 pos1) {
        LocalSession session = we.getSession(player);
        World world = session.getSelectionWorld();
        if (world == null) return;
        selectPos1(session.getRegionSelector(world), player, session, pos1);
    }

    private Packet<?> rightClick(Player player, Packet<?> packet) {
        if (noWand(player)) return packet;
        double distance = WorldEditRendererCUIEditor.Type.CURSOR.getWidth(player).blocks;
        RayTraceResult result = player.rayTraceBlocks(distance, FluidCollisionMode.NEVER);
        if (result == null) return packet;
        Block block = result.getHitBlock();
        if (block == null) return packet;
        BlockVector3 pos2 = BlockVector3.at(block.getX(), block.getY(), block.getZ());
        if (!player.isSneaking()) {
            setPos2(player, pos2);
        } else {
            setPos2OrExpand(player, pos2);
        }
        return null;
    }

    private void setPos2(Player player, BlockVector3 pos2) {
        LocalSession session = we.getSession(player);
        World world = session.getSelectionWorld();
        if (world == null) return;
        selectPos2(session.getRegionSelector(world), player, session, pos2);
    }

    private void setPos2OrExpand(Player player, BlockVector3 expand) {
        LocalSession session = we.getSession(player);
        World world = session.getSelectionWorld();
        if (world == null) return;
        RegionSelector regionSelector = session.getRegionSelector(world);

        // Only primary set for now
        if (!regionSelector.isDefined()) {
            selectPos2(session.getRegionSelector(world), player, session, expand);
            return;
        }

        List<BlockVector3> vertices = regionSelector.getVertices();
        // Probably not a cuboid selection!
        if (vertices.size() > 2) {
            selectPos2(session.getRegionSelector(world), player, session, expand);
            return;
        }

        BlockVector3 pos1 = vertices.get(0);
        BlockVector3 pos2 = vertices.get(1);

        BlockVector3 min = pos1.getMinimum(pos2);
        BlockVector3 max = pos1.getMaximum(pos2);
        if (expand.containedWithin(pos1, pos2)) {
            return;
        }

        Closer x = Closer.UNKNOWN;
        Closer y = Closer.UNKNOWN;
        Closer z = Closer.UNKNOWN;

        boolean insideX = min.x() < expand.x() && max.x() > expand.x();
        boolean insideY = min.y() < expand.y() && max.y() > expand.y();
        boolean insideZ = min.z() < expand.z() && max.z() > expand.z();

        if (insideX) {
            // No Change needed
        } else if (Math.abs(pos1.x() - expand.x()) > Math.abs(pos2.x() - expand.x())) {
            x = Closer.POS2;
        } else if (Math.abs(pos1.x() - expand.x()) < Math.abs(pos2.x() - expand.x())) {
            x = Closer.POS1;
        }

        if (insideY) {
            // No Change needed
        } else if (Math.abs(pos1.y() - expand.y()) > Math.abs(pos2.y() - expand.y())) {
            y = Closer.POS2;
        } else if (Math.abs(pos1.y() - expand.y()) < Math.abs(pos2.y() - expand.y())) {
            y = Closer.POS1;
        }

        if (insideZ) {
            // No Change needed
        } else if (Math.abs(pos1.z() - expand.z()) > Math.abs(pos2.z() - expand.z())) {
            z = Closer.POS2;
        } else if (Math.abs(pos1.z() - expand.z()) < Math.abs(pos2.z() - expand.z())) {
            z = Closer.POS1;
        }

        Closer x1 = Closer.UNKNOWN;
        Closer y1 = Closer.UNKNOWN;
        Closer z1 = Closer.UNKNOWN;

        if (!insideX && pos1.x() != expand.x() && pos2.x() != expand.x() && x == Closer.UNKNOWN) {
            x1 = y.and(z).or(Closer.POS1);
        }
        if (!insideY && pos1.y() != expand.y() && pos2.y() != expand.y() && y == Closer.UNKNOWN) {
            y1 = x.and(z).or(Closer.POS1);
        }
        if (!insideZ && pos1.z() != expand.z() && pos2.z() != expand.z() && z == Closer.UNKNOWN) {
            z1 = x.and(y).or(Closer.POS1);
        }

        if (x1 != Closer.UNKNOWN) x = x1;
        if (y1 != Closer.UNKNOWN) y = y1;
        if (z1 != Closer.UNKNOWN) z = z1;

        boolean p1updated = false;
        boolean p2updated = false;

        if (x == Closer.POS1) {
            pos1 = pos1.withX(expand.x());
            p1updated = true;
        } else if (x == Closer.POS2) {
            pos2 = pos2.withX(expand.x());
            p2updated = true;
        }

        if (y == Closer.POS1) {
            pos1 = pos1.withY(expand.y());
            p1updated = true;
        } else if (y == Closer.POS2) {
            pos2 = pos2.withY(expand.y());
            p2updated = true;
        }

        if (z == Closer.POS1) {
            pos1 = pos1.withZ(expand.z());
            p1updated = true;
        } else if (z == Closer.POS2) {
            pos2 = pos2.withZ(expand.z());
            p2updated = true;
        }

        if (p1updated) selectPos1(session.getRegionSelector(world), player, session, pos1);
        if (p2updated) selectPos2(session.getRegionSelector(world), player, session, pos2);
    }

    private enum Closer {
        POS1,
        POS2,
        UNKNOWN,
        ;

        public Closer and(Closer closer) {
            if (this == closer) {
                return this;
            } else if (this == UNKNOWN) {
                return closer;
            } else if (closer == UNKNOWN) {
                return this;
            } else {
                return UNKNOWN;
            }
        }

        public Closer or(Closer closer) {
            if (this == UNKNOWN) return closer;
            return this;
        }
    }

    private ServerboundPickItemFromBlockPacket middleClick(Player player, ServerboundPickItemFromBlockPacket packet) {
        if (noWand(player)) return packet;
        LocalSession session = we.getSession(player);
        World world = session.getSelectionWorld();
        if (world == null) return packet;
        RegionSelector regionSelector = session.getRegionSelector(world);
        BlockPos pos = packet.pos();
        SteamEditSelectAdjacent selector = new SteamEditSelectAdjacent(new Location(player.getWorld(), pos.getX(), pos.getY(), pos.getZ()));
        selectPos1(regionSelector, player, session, selector.pos1());
        selectPos2(regionSelector, player, session, selector.pos2());
        return null;
    }

    private static class Pos1Message implements SWPlayer.Component {
        private BukkitTask task;

        public Pos1Message(RegionSelector regionSelector, Player player, LocalSession session, BlockVector3 pos1) {
            task = Bukkit.getScheduler().runTaskLater(Core.getInstance(), () -> {
                regionSelector.explainPrimarySelection(BukkitAdapter.adapt(player), session, pos1);
                SWPlayer.of(player).removeComponent(Pos1Message.class);
            }, 1);
        }

        @Override
        public void onUnmount(SWPlayer player) {
            task.cancel();
        }
    }

    private void selectPos1(RegionSelector regionSelector, Player player, LocalSession session, BlockVector3 pos1) {
        try {
            if (!pos1.equals(regionSelector.getPrimaryPosition())) {
                SWPlayer.of(player).setComponent(new Pos1Message(regionSelector, player, session, pos1));
            }
        } catch (IncompleteRegionException e) {
            SWPlayer.of(player).setComponent(new Pos1Message(regionSelector, player, session, pos1));
        }
        regionSelector.selectPrimary(pos1, PermissiveSelectorLimits.getInstance());
        WorldEditRenderer.renderPlayer(player);
    }

    private static class Pos2Message implements SWPlayer.Component {
        private BukkitTask task;

        public Pos2Message(RegionSelector regionSelector, Player player, LocalSession session, BlockVector3 pos2) {
            task = Bukkit.getScheduler().runTaskLater(Core.getInstance(), () -> {
                regionSelector.explainSecondarySelection(BukkitAdapter.adapt(player), session, pos2);
                SWPlayer.of(player).removeComponent(Pos1Message.class);
            }, 1);
        }

        @Override
        public void onUnmount(SWPlayer player) {
            task.cancel();
        }
    }

    private void selectPos2(RegionSelector regionSelector, Player player, LocalSession session, BlockVector3 pos2) {
        try {
            if (regionSelector.getVertices().size() == 2 && !pos2.equals(regionSelector.getVertices().get(1))) {
                SWPlayer.of(player).setComponent(new Pos2Message(regionSelector, player, session, pos2));
            }
        } catch (IncompleteRegionException e) {
            SWPlayer.of(player).setComponent(new Pos2Message(regionSelector, player, session, pos2));
        }
        regionSelector.selectSecondary(pos2, PermissiveSelectorLimits.getInstance());
        WorldEditRenderer.renderPlayer(player);
    }

    private ServerboundPlayerActionPacket swapHands(Player player, ServerboundPlayerActionPacket packet) {
        if (noWand(player)) return packet;
        if (packet.getAction() != ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND) return packet;
        Bukkit.getScheduler().runTask(Core.getInstance(), () -> {
            WorldEditRendererCUIEditor.open(player, true);
        });
        return null;
    }

    public ServerboundMovePlayerPacket movePlayerPacket(Player player, ServerboundMovePlayerPacket packet) {
        SWPlayer swPlayer = SWPlayer.of(player);

        if (noWand(player)) {
            swPlayer.removeComponent(SWEditCursor.class);
            return packet;
        }

        double distance = WorldEditRendererCUIEditor.Type.CURSOR.getWidth(player).blocks;
        RayTraceResult result = player.rayTraceBlocks(distance, FluidCollisionMode.NEVER);
        Block block = result == null ? null : result.getHitBlock();
        if (result == null || block == null) {
            swPlayer.removeComponent(SWEditCursor.class);
            return packet;
        }

        if (!swPlayer.hasComponent(SWEditCursor.class)) {
            swPlayer.setComponent(new SWEditCursor());
        }

        swPlayer.getComponent(SWEditCursor.class).ifPresent(cursor -> {
            cursor.setLocation(block.getLocation());
        });
        return packet;
    }
}
