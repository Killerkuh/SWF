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

package de.steamwar.bausystem.features.region;

import de.steamwar.bausystem.BauSystem;
import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.region.RegionSystem;
import de.steamwar.bausystem.region.RegionUtils;
import de.steamwar.bausystem.region.flags.Flag;
import de.steamwar.bausystem.region.flags.TNTMode;
import de.steamwar.bausystem.utils.ScoreboardElement;
import de.steamwar.linkage.Linked;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntitySpawnEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Linked
public class TNTListener implements Listener, ScoreboardElement {

    private static final NamespacedKey SPAWN_REGION_ID = Objects.requireNonNull(NamespacedKey.fromString("spawn_region_id", BauSystem.getInstance()));

    @EventHandler
    public void onEntitySpawn(EntitySpawnEvent event) {
        Entity entity = event.getEntity();
        if (!(entity instanceof TNTPrimed)) return;
        Region region = Region.getRegion(entity.getLocation());
        entity.getPersistentDataContainer().set(SPAWN_REGION_ID, PersistentDataType.STRING, region.getID().toString());
    }

    private void explode(List<Block> blockList, boolean destroy) {
        blockList.removeIf(block -> {
            Region region = Region.getRegion(block.getLocation());
            TNTMode value = region.getRegionData().get(Flag.TNT).getWithDefault();
            if (value == TNTMode.ALLOW) {
                if (destroy && block.getType() != Material.TNT) {
                    block.setType(Material.AIR);
                }
                return false;
            } else if (value == TNTMode.ONLY_TB) {
                if (region.getBuildArea().inRegion(block.getLocation(), true)) {
                    RegionUtils.actionBar(region, "REGION_TNT_BUILD_DESTROY");
                    return true;
                }
            }
            return value == TNTMode.DENY;
        });
    }

    @EventHandler
    public void onBlockExplode(BlockExplodeEvent event) {
        explode(event.blockList(), false);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        if (!(event.getEntity() instanceof TNTPrimed)) {
            event.blockList().clear();
            return;
        }

        Entity entity = event.getEntity();
        Region currentRegion = Region.getRegion(entity.getLocation());
        String spawningRegionIdString = entity.getPersistentDataContainer().get(SPAWN_REGION_ID, PersistentDataType.STRING);
        UUID spawningRegionId = spawningRegionIdString == null ? null : UUID.fromString(spawningRegionIdString);

        // TNT Only created block damage in the Region it spawned in or in a connected special region!
        if (!currentRegion.getID().equals(spawningRegionId)) {
            if (!currentRegion.getType().isSpecial()) {
                event.blockList().clear();
                return;
            }
            if (RegionSystem.INSTANCE.getConnectedRegions(currentRegion)
                    .noneMatch(region -> region.getID().equals(spawningRegionId))) {
                event.blockList().clear();
                return;
            }
        }

        explode(event.blockList(), true);
    }

    @Override
    public ScoreboardGroup getGroup() {
        return ScoreboardGroup.REGION;
    }

    @Override
    public int order() {
        return 0;
    }

    @Override
    public String get(Region region, Player p) {
        if (region.getRegionData().has(Flag.TNT).notVisibleInScoreboard()) return null;
        if (region.getRegionData().get(Flag.TNT).isWithDefault(TNTMode.ALLOW)) return null;
        return "§e" + BauSystem.MESSAGE.parse(Flag.TNT.getChatValue(), p) + "§8: " + BauSystem.MESSAGE.parse(region.getRegionData().get(Flag.TNT).getWithDefault().getChatValue(), p);
    }
}
