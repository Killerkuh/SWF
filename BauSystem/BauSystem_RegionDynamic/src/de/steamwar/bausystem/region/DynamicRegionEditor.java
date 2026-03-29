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

package de.steamwar.bausystem.region;

import com.comphenix.tinyprotocol.TinyProtocol;
import de.steamwar.Reflection;
import de.steamwar.bausystem.BauSystem;
import de.steamwar.bausystem.Permission;
import de.steamwar.bausystem.region.dynamic.DynamicRegion;
import de.steamwar.bausystem.region.dynamic.DynamicRegionRepository;
import de.steamwar.bausystem.region.dynamic.RegionConstructorData;
import de.steamwar.bausystem.region.dynamic.Tile;
import de.steamwar.bausystem.utils.PasteBuilder;
import de.steamwar.core.SWPlayer;
import de.steamwar.entity.CArea;
import de.steamwar.entity.REntityServer;
import de.steamwar.entity.RInteraction;
import de.steamwar.inventory.SWInventory;
import de.steamwar.inventory.SWItem;
import de.steamwar.inventory.SWListInv;
import lombok.NonNull;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;
import org.joml.RayAabIntersection;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiFunction;

public class DynamicRegionEditor implements SWPlayer.Component, Listener {

    private static final Class<?> position = Reflection.getClass("net.minecraft.network.protocol.game.ServerboundMovePlayerPacket$Pos");
    private static final Class<?> look = Reflection.getClass("net.minecraft.network.protocol.game.ServerboundMovePlayerPacket$Rot");
    private static final Class<?> positionLook = Reflection.getClass("net.minecraft.network.protocol.game.ServerboundMovePlayerPacket$PosRot");

    static {
        BiFunction<Player, Object, Object> function = (player, object) -> {
            SWPlayer.of(player).getComponent(DynamicRegionEditor.class).ifPresent(DynamicRegionEditor::calcCursor);
            return object;
        };
        TinyProtocol.instance.addFilter(position, function);
        TinyProtocol.instance.addFilter(look, function);
        TinyProtocol.instance.addFilter(positionLook, function);
    }

    private final REntityServer entityServer = new REntityServer();
    private final CArea area = new CArea(entityServer);

    private static final BlockData DELETE = Material.RED_CONCRETE.createBlockData();
    private static final BlockData INVALID = Material.YELLOW_CONCRETE.createBlockData();
    private static final BlockData PLACE = Material.LIME_CONCRETE.createBlockData();

    {
        area.hide(true);
    }

    private final Player player;

    private final BukkitTask task;
    private Type type = new Delete();

    public DynamicRegionEditor(Player player) {
        this.player = player;
        entityServer.addPlayer(player);

        Bukkit.getPluginManager().registerEvents(this, BauSystem.getInstance());

        for (int i = 0; i < 121; i++) {
            new RInteraction(entityServer, player.getLocation());
        }
        moveInteractionEntities(Point.fromLocation(player.getLocation()));

        CArea area = new CArea(entityServer);
        area.setPos1And2(new Location(null, -Tile.maxTile, 1, -Tile.maxTile), new Location(null, Tile.maxTile, 1, Tile.maxTile));
        area.setBlock(Material.BEDROCK.createBlockData());

        task = Bukkit.getScheduler().runTaskTimer(BauSystem.getInstance(), this::showHotbar, 0, 20);
    }

    private void showHotbar() {
        entityServer.tick();

        StringBuilder st = new StringBuilder();
        st.append(type.title());
        st.append(" §8(§7Change with §eSwap Hands§8)");
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(st.toString()));
    }

    @Override
    public void onUnmount(SWPlayer player) {
        entityServer.close();
        task.cancel();
        PlayerMoveEvent.getHandlerList().unregister(this);
        PlayerSwapHandItemsEvent.getHandlerList().unregister(this);
        PlayerInteractEvent.getHandlerList().unregister(this);
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        if (event.getPlayer() != player) return;
        if (!Permission.SUPERVISOR.hasPermission(player)) {
            SWPlayer.of(player).removeComponent(DynamicRegionEditor.class);
            return;
        }
        if (event.getTo() == null) return;
        if (event.getFrom().getBlockX() == event.getTo().getBlockX() && event.getFrom().getBlockZ() == event.getTo().getBlockZ()) {
            return;
        }
        moveInteractionEntities(Point.fromLocation(event.getTo()));
    }

    private void moveInteractionEntities(Point position) {
        List<RInteraction> interactionList = entityServer.getEntitiesByType(RInteraction.class);
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                interactionList.removeFirst().move(position.getX() + x + 0.5, 0, position.getZ() + z + 0.5, 0, 0, (byte) 0);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerSwapHandItems(PlayerSwapHandItemsEvent event) {
        if (event.getPlayer() != player) return;
        event.setCancelled(true);

        List<SWListInv.SWListEntry<Type>> list = new ArrayList<>();
        list.add(new SWListInv.SWListEntry<>(new SWItem(Material.BARRIER, "§cDelete"), new Delete()));

        DynamicRegionSystem.constructorDataMap.values()
                .stream()
                .filter(RegionConstructorData::placeable)
                .sorted(Comparator.comparing(RegionConstructorData::name))
                .forEach(data -> {
                    list.add(new SWListInv.SWListEntry<>(new SWItem(data.material(), "§f" + data.name()), new Place(data)));
                });

        SWListInv<Type> inventory = new SWListInv<>(player, "Select Region to place", list, (click, type) -> {
            this.type = type;
            player.closeInventory();
            showHotbar();
        });
        inventory.open();
    }

    private void calcCursor() {
        Location startPos = player.getLocation().clone().add(0.0, player.getEyeHeight(), 0.0);
        Vector direction = player.getLocation().getDirection();

        RayAabIntersection intersection = new RayAabIntersection((float) startPos.getX(), (float) startPos.getY(), (float) startPos.getZ(), (float) direction.getX(), (float) direction.getY(), (float) direction.getZ());
        for (RInteraction interaction : entityServer.getEntitiesByType(RInteraction.class)) {
            float x = (float) (interaction.getX() - 0.5);
            float z = (float) (interaction.getZ() - 0.5);
            if (intersection.test(x, (float) 0.95, z, x + 1, (float) 1.05, z + 1)) {
                int tileX = (int) x;
                int tileZ = (int) z;
                if (type.visualize(area, tileX, tileZ)) {
                    area.hide(false);
                    return;
                } else {
                    break;
                }
            }
        }
        area.hide(true);
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getPlayer() != player) return;
        Location startPos = player.getLocation().clone().add(0.0, player.getEyeHeight(), 0.0);
        Vector direction = player.getLocation().getDirection();
        if (direction.getY() > 0) return;

        RayAabIntersection intersection = new RayAabIntersection((float) startPos.getX(), (float) startPos.getY(), (float) startPos.getZ(), (float) direction.getX(), (float) direction.getY(), (float) direction.getZ());
        for (RInteraction interaction : entityServer.getEntitiesByType(RInteraction.class)) {
            float x = (float) (interaction.getX() - 0.5);
            float z = (float) (interaction.getZ() - 0.5);
            if (intersection.test(x, (float) 0.95, z, x + 1, (float) 1.05, z + 1)) {
                int tileX = (int) x;
                int tileZ = (int) z;
                type.run(event.getPlayer(), tileX, tileZ);
                break;
            }
        }
    }

    private interface Type {

        String title();

        boolean visualize(CArea area, int tileX, int tileZ);

        void run(Player player, int tileX, int tileZ);
    }

    private static class Delete implements Type {

        private boolean valid = false;

        private Delete() {
        }

        @Override
        public String title() {
            return "§cDelete";
        }

        @Override
        public boolean visualize(CArea area, int tileX, int tileZ) {
            Tile tile = Tile.fromTile(tileX, tileZ).orElse(null);
            if (tile == null) {
                valid = false;
                return false;
            }
            Region region = DynamicRegionSystem.INSTANCE.get(tile);
            if (region.getType().isGlobal() || region.getType().isSpawn()) {
                valid = false;
                return false;
            }
            Tile minTile = Tile.fromPoint(region.getArea().getMinPoint(false)).orElse(null);
            Tile maxTile = Tile.fromPoint(region.getArea().getMaxPoint(false)).orElse(null);
            if (minTile == null || maxTile == null) {
                valid = false;
                return false;
            }
            Location minLoc = new Location(null, minTile.getTileX(), 1, minTile.getTileZ());
            Location maxLoc = new Location(null, maxTile.getTileX(), 1, maxTile.getTileZ());
            area.setBlock(DELETE);
            area.setPos1And2(minLoc, maxLoc);
            valid = true;
            return true;
        }

        @Override
        public void run(Player player, int tileX, int tileZ) {
            if (!valid) return;
            Tile tile = Tile.fromTile(tileX, tileZ).orElse(null);
            if (tile == null) return;
            Region region = DynamicRegionSystem.INSTANCE.get(tile);
            if (region.getType().isGlobal() || region.getType().isSpawn()) return;

            if (region.getType().isPath()) {
                region.delete();
                return;
            }

            RegionConstructorData data = DynamicRegionSystem.constructorDataMap.get(region.getClass());
            SWInventory inventory = new SWInventory(player, 9, "Confirm delete: " + data.name());
            inventory.setItem(0, new SWItem(Material.GRAY_CONCRETE, "§7Cancel", click -> {
                player.closeInventory();
            }));
            inventory.setItem(8, new SWItem(Material.RED_CONCRETE, "§cDelete: " + data.name(), click -> {
                Region checkRegion = DynamicRegionSystem.INSTANCE.get(tile);
                if (region == checkRegion) region.delete();
                player.closeInventory();
            }));
            inventory.open();
        }
    }

    private static class Place implements Type {

        private final RegionConstructorData data;
        private final int widthX;
        private final int widthZ;

        private boolean valid = false;

        private Place(@NonNull RegionConstructorData data) {
            this.data = data;
            this.widthX = data.widthX() - 1;
            this.widthZ = data.widthZ() - 1;
        }

        @Override
        public String title() {
            return "§ePlace§8: §a" + data.name();
        }

        private boolean validPlacement(int tileX, int tileZ) {
            for (int x = 0; x <= widthX; x++) {
                for (int z = 0; z <= widthZ; z++) {
                    Tile tile = Tile.fromTile(tileX + x, tileZ + z).orElse(null);
                    if (tile == null) return false;
                    Region region = DynamicRegionSystem.INSTANCE.get(tile);
                    if (!region.getType().isGlobal()) return false;
                }
            }
            return true;
        }

        @Override
        public boolean visualize(CArea area, int tileX, int tileZ) {
            Tile tile = Tile.fromTile(tileX, tileZ).orElse(null);
            if (tile == null) {
                valid = false;
                return false;
            }
            // Center Tile placement!
            tileX -= widthX / 2;
            tileZ -= widthZ / 2;
            // Validate placements!
            if (validPlacement(tileX, tileZ)) {
                area.setBlock(PLACE);
                valid = true;
            } else {
                area.setBlock(INVALID);
                valid = false;
            }
            area.setPos1And2(new Location(null, tileX, 1, tileZ), new Location(null, tileX + widthX, 1, tileZ + widthZ));
            return true;
        }

        @Override
        public void run(Player player, int tileX, int tileZ) {
            if (!valid) return;
            // Center Tile placement!
            tileX -= widthX / 2;
            tileZ -= widthZ / 2;
            if (!validPlacement(tileX, tileZ)) return;
            Tile tile = Tile.fromTile(tileX, tileZ).orElse(null);
            if (tile == null) return;
            DynamicRegion region = DynamicRegionRepository.constructRegion(DynamicRegionSystem.identifierDataMap.get(data.identifier()), tile);
            if (region == null) return;
            region.getArea().place(new PasteBuilder(), false);
            region.updateNeighbours();
        }
    }
}
