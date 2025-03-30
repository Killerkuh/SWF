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

package de.steamwar.core;

import com.sk89q.worldedit.EmptyClipboardException;
import com.sk89q.worldedit.IncompleteRegionException;
import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.WorldEditPlugin;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.regions.Region;
import com.sk89q.worldedit.regions.RegionSelector;
import com.sk89q.worldedit.world.World;
import de.steamwar.core.renderers.CuboidRegionRenderer;
import de.steamwar.core.renderers.RegionRenderer;
import de.steamwar.entity.REntityServer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.*;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public class WorldEditRenderer20 implements WorldEditRenderer, Listener {

    private static final Map<Player, REntityServer> servers = new HashMap<>();
    private static final Map<Player, RegionRenderer> clipboards = new HashMap<>();
    private static final Map<Player, RegionRenderer> regionSelections = new HashMap<>();

    private static final Material WAND = FlatteningWrapper.impl.getMaterial("WOOD_AXE");

    private final WorldEditPlugin we;

    private static final Map<Class<? extends Region>, Supplier<RegionRenderer<?>>> rendererMap = new HashMap<>();

    static {
        rendererMap.put(CuboidRegion.class, CuboidRegionRenderer::new);
    }

    public WorldEditRenderer20() {
        we = WorldEditWrapper.getWorldEditPlugin();
        Bukkit.getPluginManager().registerEvents(this, Core.getInstance());
        Bukkit.getScheduler().runTaskTimer(Core.getInstance(), () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                render(player);
            }
        }, 10, 10);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTaskLater(Core.getInstance(), () -> {
            render(event.getPlayer());
        }, 0);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlayerSwapHandItems(PlayerSwapHandItemsEvent event) {
        Bukkit.getScheduler().runTaskLater(Core.getInstance(), () -> {
            render(event.getPlayer());
        }, 0);
    }

    @EventHandler
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        Bukkit.getScheduler().runTaskLater(Core.getInstance(), () -> {
            render(event.getPlayer());
        }, 0);
    }

    @EventHandler
    public void onPlayerItemHeld(PlayerItemHeldEvent event) {
        Bukkit.getScheduler().runTaskLater(Core.getInstance(), () -> {
            render(event.getPlayer());
        }, 0);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Bukkit.getScheduler().runTaskLater(Core.getInstance(), () -> {
            render(event.getPlayer());
        }, 0);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlayerInteract(PlayerInteractEvent event) {
        Bukkit.getScheduler().runTaskLater(Core.getInstance(), () -> {
            render(event.getPlayer());
        }, 0);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        Bukkit.getScheduler().runTaskLater(Core.getInstance(), () -> {
            render(event.getPlayer(), true, false);
        }, 0);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlayerQuit(PlayerQuitEvent event) {
        REntityServer server = servers.remove(event.getPlayer());
        clipboards.remove(event.getPlayer());
        regionSelections.remove(event.getPlayer());
        if (server == null) return;
        server.close();
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlayerCommandPreprocess(PlayerCommandPreprocessEvent event) {
        String command = event.getMessage().split(" ")[0];
        command = command.replaceFirst("/", "");
        command = command.toLowerCase();
        if (WorldEdit.getInstance().getPlatformManager().getPlatformCommandManager().getCommandManager().containsCommand(command)) {
            Bukkit.getScheduler().runTaskLater(Core.getInstance(), () -> {
                render(event.getPlayer());
            }, 10);
        }
    }

    private void render(Player player) {
        render(player, true, true);
    }

    private void render(Player player, boolean renderClipboard, boolean renderRegionSelection) {
        if (player.getInventory().getItemInMainHand().getType() != WAND) {
            REntityServer entityServer = servers.remove(player);
            clipboards.remove(player);
            regionSelections.remove(player);
            if (entityServer != null) entityServer.close();
            return;
        }

        REntityServer server = servers.computeIfAbsent(player, __ -> {
            REntityServer _server = new REntityServer();
            _server.addPlayer(player);
            return _server;
        });

        LocalSession session = we.getSession(player);
        if (renderClipboard) {
            renderClipboard(server, session, player);
        }
        if (renderRegionSelection) {
            renderSelection(server, session, player);
        }
    }

    @SuppressWarnings("unchecked")
    private void renderClipboard(REntityServer server, LocalSession session, Player player) {
        try {
            Region region = session.getClipboard().getClipboard().getRegion();
            clipboards.compute(player, (__, regionRenderer) -> {
                if (regionRenderer != null && !regionRenderer.canDisplay(region)) {
                    regionRenderer.clear();
                    regionRenderer = null;
                }
                if (regionRenderer == null) {
                    return rendererMap.getOrDefault(region.getClass(), RegionRenderer.NOOPImpl::new).get();
                } else {
                    return regionRenderer;
                }
            }).update(server, region, session.getClipboard(), Material.LIME_CONCRETE.createBlockData());
        } catch (EmptyClipboardException e) {
            RegionRenderer regionRenderer = clipboards.remove(player);
            if (regionRenderer != null) regionRenderer.clear();
        }
    }

    @SuppressWarnings("unchecked")
    private void renderSelection(REntityServer server, LocalSession session, Player player) {
        World world = session.getSelectionWorld();
        if (world == null) {
            return;
        }
        RegionSelector regionSelector = session.getRegionSelector(world);
        try {
            Region region = regionSelector.getRegion();
            regionSelections.compute(player, (__, regionRenderer) -> {
                if (regionRenderer != null && !regionRenderer.canDisplay(region)) {
                    regionRenderer.clear();
                    regionRenderer = null;
                }
                if (regionRenderer == null) {
                    return rendererMap.getOrDefault(region.getClass(), RegionRenderer.NOOPImpl::new).get();
                } else {
                    return regionRenderer;
                }
            }).update(server, region, null, Material.PURPLE_CONCRETE.createBlockData());
        } catch (IncompleteRegionException e) {
            RegionRenderer regionRenderer = regionSelections.remove(player);
            if (regionRenderer != null) regionRenderer.clear();
        }
    }
}
