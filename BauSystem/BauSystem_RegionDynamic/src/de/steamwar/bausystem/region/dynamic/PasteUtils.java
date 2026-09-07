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

package de.steamwar.bausystem.region.dynamic;

import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.math.transform.AffineTransform;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.world.block.BlockTypes;
import de.steamwar.bausystem.region.Point;
import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.utils.FlatteningWrapper;
import de.steamwar.sql.SchematicData;
import de.steamwar.sql.SchematicNode;
import lombok.experimental.UtilityClass;
import org.bukkit.Bukkit;

import java.io.File;
import java.io.IOException;

@UtilityClass
public class PasteUtils {

    // TODO: Create special tiles for global water reset!
    private static final VariantSelector Reset = VariantSelector.Folder("Wet");

    public static void reset(Point minPoint, Point maxPoint) {
        if (true) {
            // TODO: Update to set Water Tile since no longer void world!
            Tile minTile = Tile.fromPoint(minPoint).orElseThrow();
            Tile maxTile = Tile.fromPoint(maxPoint).orElseThrow();
            for (int x = minTile.getTileX(); x <= maxTile.getTileX(); x++) {
                for (int z = minTile.getTileZ(); z <= maxTile.getTileZ(); z++) {
                    SchematicNode node = Reset.select().orElseThrow();
                    paste(node, Tile.fromTile(x, z).orElseThrow().getMinPoint().setY(Region.Area.WORLD_MIN_Y), 0);
                }
            }
            return;
        }

        EditSession editSession = WorldEdit.getInstance()
                .newEditSessionBuilder()
                .world(BukkitAdapter.adapt(Bukkit.getWorlds().get(0)))
                .checkMemory(false)
                .allowedRegionsEverywhere()
                .limitUnlimited()
                .changeSetNull()
                .build();
        editSession.setBlocks((com.sk89q.worldedit.regions.Region) new CuboidRegion(minPoint.toBlockVector3(), maxPoint.toBlockVector3()), BlockTypes.AIR.getDefaultState());
        editSession.close();
    }

    public static EditSession paste(File file, Point minPoint, int rotate) {
        try (Clipboard clipboard = FlatteningWrapper.impl.loadSchematic(file)) {
            return paste(clipboard, minPoint, rotate);
        } catch (SecurityException exception) {
            return null;
        }
    }

    public static EditSession paste(SchematicNode schematic, Point minPoint, int rotate) {
        try (Clipboard clipboard = new SchematicData(schematic).load()) {
            return paste(clipboard, minPoint, rotate);
        } catch (SecurityException | IOException exception) {
            return null;
        }
    }

    private static EditSession paste(Clipboard clipboard, Point minPoint, int rotate) {
        BlockVector3 offset = clipboard.getRegion().getMinimumPoint().subtract(clipboard.getOrigin());
        BlockVector3 to = minPoint.toBlockVector3().subtract(offset);
        return clipboard.paste(BukkitAdapter.adapt(Bukkit.getWorlds().get(0)), to, false, true, new AffineTransform().rotateY(rotate));
    }
}
