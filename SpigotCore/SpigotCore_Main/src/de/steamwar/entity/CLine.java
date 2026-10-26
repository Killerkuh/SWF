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

package de.steamwar.entity;

import lombok.AccessLevel;
import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Can be used for Axis Aligned Lines of near infinite length.
 * The line is a single display, which is shown to players based on their view distance.
 */
@Getter
public class CLine extends CEntity {

    public static final float DEFAULT_WIDTH = 1 / 16f;
    private static final float offset = 1 / 1024f;
    private static final Vector offsetVec = new Vector(offset, offset, offset);

    @Getter(AccessLevel.NONE)
    private LineDisplay line;
    private Location from;
    private Location to;
    private float width = DEFAULT_WIDTH;
    private BlockData blockData = RBlockDisplay.DEFAULT_BLOCK;
    private boolean hide = false;

    public CLine(REntityServer server) {
        super(server);
    }

    private <T> CLine checkAndSet(T currentValue, T newValue, Consumer<T> setter) {
        if (Objects.equals(currentValue, newValue)) return this;
        setter.accept(newValue);
        tick();
        return this;
    }

    public CLine setFromAndTo(Location from, Location to) {
        if (Objects.equals(from, this.from) && Objects.equals(to, this.to)) return this;
        this.from = from;
        this.to = to;
        hide(true);
        tick();
        hide(false);
        return this;
    }

    public CLine setFrom(Location from) {
        return checkAndSet(this.from, from, location -> this.from = location);
    }

    public CLine setTo(Location to) {
        return checkAndSet(this.to, to, location -> this.to = location);
    }

    public CLine setWidth(float width) {
        return checkAndSet(this.width, width, w -> this.width = w);
    }

    public CLine setBlock(BlockData blockData) {
        if (this.blockData.equals(blockData)) return this;
        if (blockData == null) {
            this.blockData = RBlockDisplay.DEFAULT_BLOCK;
        } else {
            this.blockData = blockData;
        }
        getEntitiesByType(RBlockDisplay.class).forEach(display -> {
            display.setBlock(blockData);
        });
        return this;
    }

    @Override
    public void hide(boolean hide) {
        if (hide == this.hide) return;
        this.hide = hide;
        if (hide) {
            if (line != null) line.hide(true);
        } else {
            tick();
        }
    }

    @Override
    void tick() {
        if (from == null || to == null || hide) {
            if (line != null) line.hide(true);
            return;
        }

        if (line == null) {
            line = new LineDisplay(server);
            line.setBrightness(new Display.Brightness(15, 15));
            line.setViewRange(560);
            line.setBlock(blockData);
            entities.add(line);
        } else {
            line.hide(false);
        }

        Vector vec = to.clone().subtract(from).toVector();
        line.setSpan(from, to);
        line.move(from.clone().subtract(offsetVec));
        line.setTransform(new Transformation(new Vector3f(0, 0, 0), new Quaternionf(0, 0, 0, 1), addWidth(vec).toVector3f(), new Quaternionf(0, 0, 0, 1)));
        server.updateViewers(line);
    }

    private Vector addWidth(Vector vector) {
        vector = vector.clone();
        if (vector.getX() == 0) {
            vector.setX(vector.getX() + width);
        }
        if (vector.getY() == 0) {
            vector.setY(vector.getY() + width);
        }
        if (vector.getZ() == 0) {
            vector.setZ(vector.getZ() + width);
        }
        vector.add(offsetVec).add(offsetVec);
        return vector;
    }

    /**
     * The line is one display that is visible for a player as soon as any chunk it passes through is in the view distance,
     * independent of the chunk its origin is in.
     */
    private static class LineDisplay extends RBlockDisplay {

        private int minChunkX, maxChunkX, minChunkZ, maxChunkZ;

        private LineDisplay(REntityServer server) {
            super(server, new Location(null, 0, 0, 0));
        }

        private void setSpan(Location from, Location to) {
            minChunkX = Math.floorDiv((int) Math.floor(Math.min(from.getX(), to.getX())), 16);
            maxChunkX = Math.floorDiv((int) Math.floor(Math.max(from.getX(), to.getX())), 16);
            minChunkZ = Math.floorDiv((int) Math.floor(Math.min(from.getZ(), to.getZ())), 16);
            maxChunkZ = Math.floorDiv((int) Math.floor(Math.max(from.getZ(), to.getZ())), 16);
        }

        @Override
        protected boolean canView(Player player, int playerChunkX, int playerChunkZ, int entityChunkX, int entityChunkZ) {
            int distanceX = Math.max(0, Math.max(minChunkX - playerChunkX, playerChunkX - maxChunkX));
            int distanceZ = Math.max(0, Math.max(minChunkZ - playerChunkZ, playerChunkZ - maxChunkZ));
            return inViewDistance(player, Math.max(distanceX, distanceZ));
        }
    }
}
