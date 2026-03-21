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

package de.steamwar.bausystem.features.region;

import de.steamwar.bausystem.BauSystem;
import de.steamwar.bausystem.region.Point;
import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.region.RegionUtils;
import de.steamwar.bausystem.region.flags.Flag;
import de.steamwar.bausystem.region.flags.TestblockMode;
import de.steamwar.bausystem.utils.PasteBuilder;
import de.steamwar.command.SWCommand;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.logging.Level;

public class WireframeCommand extends SWCommand {

    public WireframeCommand() {
        super("wireframe");
    }

    @Register
    public void wireframeCommand(@Validator Player p) {
        Region region = regionCheck(p);
        if (region == null) return;

        PasteBuilder.ClipboardProvider clipboardProvider = new PasteBuilder.FileProvider(region.getBuildArea().getResetFile());
        try {
            PasteBuilder pasteBuilder = new PasteBuilder(clipboardProvider)
                    .ignoreAir(true)
                    .color(region.getRegionData().get(Flag.COLOR).getWithDefault());
            region.getBuildArea().reset(pasteBuilder, false);
            RegionUtils.message(region, "REGION_TB_DONE");
        } catch (SecurityException e) {
            BauSystem.MESSAGE.send("REGION_TB_ERROR", p);
            Bukkit.getLogger().log(Level.WARNING, "Failed testblock", e);
        }
    }

    private Region regionCheck(Player player) {
        Region region = Region.getRegion(player.getLocation());
        if (region.getRegionData().has(Flag.TESTBLOCK).isWritable() && region.getRegionData().get(Flag.TESTBLOCK).isWithDefault(TestblockMode.NO_VALUE)) {
            Point minPoint = region.getArea().getMinPoint(false);
            Point maxPoint = region.getArea().getMaxPoint(false);
            // TODO: Check if empty!
            int half = minPoint.getZ() + (maxPoint.getZ() - minPoint.getZ()) / 2;
            if (player.getLocation().getBlockZ() <= half) {
                region.getRegionData().set(Flag.TESTBLOCK, TestblockMode.SOUTH);
            } else {
                region.getRegionData().set(Flag.TESTBLOCK, TestblockMode.NORTH);
            }
        }
        if (region.getTestblockArea().isEmpty()) {
            BauSystem.MESSAGE.send("REGION_TB_NO_REGION", player);
            return null;
        }
        return region;
    }
}
