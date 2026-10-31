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

package de.steamwar.bausystem.features.hullhider;

import de.steamwar.bausystem.BauSystem;
import de.steamwar.bausystem.features.techhider.HiddenHull;
import de.steamwar.bausystem.features.techhider.TechHiderCommand;
import de.steamwar.bausystem.features.xray.XrayCommand;
import de.steamwar.bausystem.region.Point;
import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.utils.ScoreboardElement;
import de.steamwar.command.SWCommand;
import de.steamwar.hullhider.Hull;
import de.steamwar.hullhider.HullHider;
import de.steamwar.hullhider.HullRegion;
import de.steamwar.hullhider.Viewers;
import de.steamwar.linkage.Linked;
import de.steamwar.linkage.LinkedInstance;
import de.steamwar.techhider.ObfuscationConfig;
import net.md_5.bungee.api.ChatMessageType;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hides the inside of the build area hull of a region from the players who toggle it, as the hull hider of a fight would.
 */
@Linked
public class HullHiderCommand extends SWCommand implements Listener, ScoreboardElement {

    public HullHiderCommand() {
        super("hullhider");

        Bukkit.getPluginManager().registerEvents(hullHider, BauSystem.getInstance());
        Bukkit.getScheduler().runTaskTimer(BauSystem.getInstance(), this::onTick, 1, 1);
    }

    private final HullHider<Region> hullHider = new HullHider<>();
    // Read on netty threads by the BauTechHider
    private final Map<Region, HiddenHull> hulls = new ConcurrentHashMap<>();
    private final Map<Region, Set<Player>> hidden = new ConcurrentHashMap<>();

    @LinkedInstance
    public TechHiderCommand techHiderCommand;

    @LinkedInstance
    public XrayCommand xrayCommand;

    @Register(description = "HULLHIDER_HELP")
    public void toggleHider(@Validator Player player) {
        Region region = Region.getRegion(player.getLocation());
        if (region.getType().isGlobal()) {
            BauSystem.MESSAGE.send("HULLHIDER_GLOBAL", player);
            return;
        }
        if (!region.getGameModeConfig().Techhider.Active) {
            return;
        }

        techHiderCommand.disable(region, player);
        xrayCommand.disable(region, player);
        if (hidden.getOrDefault(region, Collections.emptySet()).contains(player)) {
            disable(region, player);
            BauSystem.MESSAGE.sendPrefixless("HULLHIDER_OFF", player, ChatMessageType.ACTION_BAR);
        } else {
            enable(region, player);
            BauSystem.MESSAGE.sendPrefixless("HULLHIDER_ON", player, ChatMessageType.ACTION_BAR);
        }
    }

    private void enable(Region region, Player player) {
        if (!hulls.containsKey(region)) {
            Point min = region.getBuildArea().getMinPoint(true);
            Point max = region.getBuildArea().getMaxPoint(true);
            HullRegion hullRegion = HullRegion.fromInclusive(min.getX(), min.getY(), min.getZ(), max.getX(), max.getY(), max.getZ());

            // Only the hidden blocks of an active techhider occlude, the hull hider is used without one
            Hull hull = new Hull(BauSystem.getInstance(), world(), hullRegion, false, Collections.emptySet(), new Viewers.VisibleByDefault());
            hullHider.addHull(region, hull);
            hulls.put(region, new HiddenHull(hull, ObfuscationConfig.of(region.getGameModeConfig().Techhider).getObfuscationState()));
        }

        hidden.computeIfAbsent(region, rg -> ConcurrentHashMap.newKeySet()).add(player);
        // Added players see the hull blocks of a hull visible by default
        hullHider.addViewer(player, region);
        // Block changes by WorldEdit or Axiom do not update the hull, so it is rebuilt every time somebody enables it.
        // This also resends the chunks to the player.
        hullHider.initialize(region);
    }

    /**
     * Stops hiding the hull of the region from the player, removing the hull if nobody uses it anymore.
     */
    public void disable(Region region, Player player) {
        Set<Player> players = hidden.get(region);
        if (players == null || !players.remove(player)) return;

        if (players.isEmpty()) {
            hidden.remove(region);
            hulls.remove(region);
            hullHider.removeHull(region);
        } else {
            hullHider.removeViewer(player, region);
            hullHider.resendChunks(player, region);
        }
    }

    public void addHiddenHulls(Player player, List<HiddenHull> hiddenHulls) {
        hidden.forEach((region, players) -> {
            HiddenHull hiddenHull = hulls.get(region);
            if (hiddenHull != null && players.contains(player)) {
                hiddenHulls.add(hiddenHull);
            }
        });
    }

    private void onTick() {
        if (hidden.isEmpty()) return;

        for (Entity entity : world().getEntities()) {
            hullHider.checkEntity(entity);
        }
        hullHider.sendUncoveredBlocks();
    }

    private World world() {
        return Bukkit.getWorlds().get(0);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        for (Region region : hidden.keySet()) {
            disable(region, event.getPlayer());
        }
    }

    @Override
    public ScoreboardGroup getGroup() {
        return ScoreboardGroup.OTHER;
    }

    @Override
    public int order() {
        return 0;
    }

    @Override
    public String get(Region region, Player p) {
        if (!hidden.getOrDefault(region, Collections.emptySet()).contains(p)) return null;
        return "§e" + BauSystem.MESSAGE.parse("SCOREBOARD_HULLHIDER", p);
    }
}
