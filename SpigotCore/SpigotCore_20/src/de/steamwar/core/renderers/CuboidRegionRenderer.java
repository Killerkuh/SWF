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

package de.steamwar.core.renderers;

import com.sk89q.worldedit.math.transform.Transform;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.regions.Region;
import com.sk89q.worldedit.session.ClipboardHolder;
import de.steamwar.core.WorldEditWrapper;
import de.steamwar.entity.RBlockDisplay;
import de.steamwar.entity.REntityServer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class CuboidRegionRenderer implements RegionRenderer<CuboidRegion> {

    private static final World WORLD = Bukkit.getWorlds().get(0);
    private static final float offset = 1 / 1024f;
    private static final float width = 1 / 16f;

    private Vector lastA = null;
    private Vector lastB = null;

    private RBlockDisplay bd01;
    private RBlockDisplay bd02;
    private RBlockDisplay bd03;
    private RBlockDisplay bd04;
    private RBlockDisplay bd05;
    private RBlockDisplay bd06;
    private RBlockDisplay bd07;
    private RBlockDisplay bd08;
    private RBlockDisplay bd09;
    private RBlockDisplay bd10;
    private RBlockDisplay bd11;
    private RBlockDisplay bd12;

    @Override
    public boolean canDisplay(Region region) {
        return region instanceof CuboidRegion;
    }

    public void update(REntityServer server, CuboidRegion region, ClipboardHolder holder, BlockData block) {
        Vector a;
        Vector b;
        if (holder != null) {
            Player player = server.getPlayers().stream().findFirst().orElse(null);
            if (player == null) return;
            Vector pos = player.getLocation().toVector();
            Transform transform = holder.getTransform();
            a = WorldEditWrapper.impl.applyTransform(WorldEditWrapper.impl.getMinimum(region).subtract(WorldEditWrapper.impl.getOrigin(holder.getClipboard())), transform).add(pos);
            b = WorldEditWrapper.impl.applyTransform(WorldEditWrapper.impl.getMaximum(region).subtract(WorldEditWrapper.impl.getOrigin(holder.getClipboard())), transform).add(pos);
        } else {
            a = WorldEditWrapper.impl.getMinimum(region);
            b = WorldEditWrapper.impl.getMaximum(region);
        }

        if (a.equals(lastA) && b.equals(lastB)) {
            return;
        }

        drawCuboid(server, toBlockVector(a), toBlockVector(b), block);
    }

    @Override
    public void clear() {
        if (bd01 != null) bd01.die();
        if (bd02 != null) bd02.die();
        if (bd03 != null) bd03.die();
        if (bd04 != null) bd04.die();
        if (bd05 != null) bd05.die();
        if (bd06 != null) bd06.die();
        if (bd07 != null) bd07.die();
        if (bd08 != null) bd08.die();
        if (bd09 != null) bd09.die();
        if (bd10 != null) bd10.die();
        if (bd11 != null) bd11.die();
        if (bd12 != null) bd12.die();
    }

    private void drawCuboid(REntityServer server, Vector min, Vector max, BlockData block) {
        max.add(new Vector(1 - width, 1 - width, 1 - width));

        bd01 = drawLine(bd01, server, new Vector(min.getX() - offset, min.getY(), min.getZ()), new Vector(max.getX() + width, min.getY(), min.getZ()), block);
        bd02 = drawLine(bd02, server, new Vector(min.getX() - offset, max.getY(), min.getZ()), new Vector(max.getX() + width, max.getY(), min.getZ()), block);
        bd03 = drawLine(bd03, server, new Vector(min.getX() - offset, min.getY(), max.getZ()), new Vector(max.getX() + width, min.getY(), max.getZ()), block);
        bd04 = drawLine(bd04, server, new Vector(min.getX() - offset, max.getY(), max.getZ()), new Vector(max.getX() + width, max.getY(), max.getZ()), block);

        bd05 = drawLine(bd05, server, new Vector(min.getX(), min.getY() - offset, min.getZ()), new Vector(min.getX(), max.getY() + width, min.getZ()), block);
        bd06 = drawLine(bd06, server, new Vector(max.getX(), min.getY() - offset, min.getZ()), new Vector(max.getX(), max.getY() + width, min.getZ()), block);
        bd07 = drawLine(bd07, server, new Vector(min.getX(), min.getY() - offset, max.getZ()), new Vector(min.getX(), max.getY() + width, max.getZ()), block);
        bd08 = drawLine(bd08, server, new Vector(max.getX(), min.getY() - offset, max.getZ()), new Vector(max.getX(), max.getY() + width, max.getZ()), block);

        bd09 = drawLine(bd09, server, new Vector(min.getX(), min.getY(), min.getZ() - offset), new Vector(min.getX(), min.getY(), max.getZ() + width), block);
        bd10 = drawLine(bd10, server, new Vector(max.getX(), min.getY(), min.getZ() - offset), new Vector(max.getX(), min.getY(), max.getZ() + width), block);
        bd11 = drawLine(bd11, server, new Vector(min.getX(), max.getY(), min.getZ() - offset), new Vector(min.getX(), max.getY(), max.getZ() + width), block);
        bd12 = drawLine(bd12, server, new Vector(max.getX(), max.getY(), min.getZ() - offset), new Vector(max.getX(), max.getY(), max.getZ() + width), block);
    }

    private RBlockDisplay drawLine(RBlockDisplay display, REntityServer server, Vector from, Vector to, BlockData block) {
        Location spawnLocation = from.clone().add(to).divide(new Vector(2, 2, 2)).toLocation(WORLD);
        if (display == null) {
            display = new RBlockDisplay(server, spawnLocation);
        }

        Vector vector = to.clone().subtract(from);
        if (vector.getX() == 0) {
            vector.setX(vector.getX() + width + offset * 2);
        }
        if (vector.getY() == 0) {
            vector.setY(vector.getY() + width + offset * 2);
        }
        if (vector.getZ() == 0) {
            vector.setZ(vector.getZ() + width + offset * 2);
        }

        Vector transformVec = from.subtract(spawnLocation.toVector());
        transformVec.subtract(new Vector(offset, offset, offset));

        display.setTransform(new Transformation(toVec3f(transformVec), new Quaternionf(0, 0, 0, 1), toVec3f(vector), new Quaternionf(0, 0, 0, 1)));
        display.setBrightness(new Display.Brightness(15, 15));
        display.setBlock(block);
        display.move(spawnLocation);

        return display;
    }

    private Vector toBlockVector(Vector vector) {
        return new Vector(vector.getBlockX(), vector.getBlockY(), vector.getBlockZ());
    }

    private Vector3f toVec3f(Vector vector) {
        return new Vector3f((float) vector.getX(), (float) vector.getY(), (float) vector.getZ());
    }
}
