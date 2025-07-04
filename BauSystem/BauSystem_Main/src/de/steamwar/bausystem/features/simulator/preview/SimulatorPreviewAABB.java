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

package de.steamwar.bausystem.features.simulator.preview;

import lombok.AllArgsConstructor;
import lombok.ToString;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.VoxelShape;

import java.util.List;
import java.util.stream.Collectors;

@AllArgsConstructor
@ToString
public class SimulatorPreviewAABB {
    public double minX;
    public double minY;
    public double minZ;
    public double maxX;
    public double maxY;
    public double maxZ;

    public SimulatorPreviewAABB copy() {
        return new SimulatorPreviewAABB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    public void expandTowards(double vx, double vy, double vz) {
        if (vx < 0) {
            minX += vx;
        } else {
            maxX += vx;
        }
        if (vy < 0) {
            minY += vy;
        } else {
            maxY += vy;
        }
        if (vz < 0) {
            minZ += vz;
        } else {
            maxZ += vz;
        }
    }

    public void add(double vx, double vy, double vz) {
        minX += vx;
        minY += vy;
        minZ += vz;
    }

    public double sizeX() {
        return maxX - minX;
    }

    public double sizeY() {
        return maxY - minY;
    }

    public double sizeZ() {
        return maxZ - minZ;
    }

    public List<BoundingBox> intersects(int x, int y, int z, VoxelShape voxelShape) {
        return voxelShape.getBoundingBoxes()
                .stream()
                .filter(boundingBox -> {
                    System.out.println(boundingBox);
                    return minX - (x + boundingBox.getMaxX()) < -1.0E-7 &&
                            maxX - (x + boundingBox.getMinX()) > 1.0E-7 ||
                            minY - (y + boundingBox.getMaxY()) < -1.0E-7 &&
                                    maxY - (y + boundingBox.getMinY()) > 1.0E-7 ||
                            minZ - (z + boundingBox.getMaxZ()) < -1.0E-7 &&
                                    maxZ - (z + boundingBox.getMinZ()) > 1.0E-7;
                })
                .collect(Collectors.toList());
    }

    public boolean intersects(double x, double y, double z, BoundingBox boundingBox) {
        return minX - (x + boundingBox.getMaxX()) < -1.0E-7 &&
                maxX - (x + boundingBox.getMinX()) > 1.0E-7 &&
                minY - (y + boundingBox.getMaxY()) < -1.0E-7 &&
                maxY - (y + boundingBox.getMinY()) > 1.0E-7 &&
                minZ - (z + boundingBox.getMaxZ()) < -1.0E-7 &&
                maxZ - (z + boundingBox.getMinZ()) > 1.0E-7;
    }

    public boolean intersectsX(double x, double y, double z, BoundingBox boundingBox) {
        return minX - (x + boundingBox.getMaxX()) < -1.0E-7 &&
                maxX - (x + boundingBox.getMinX()) > 1.0E-7;
    }

    public boolean intersectsY(int x, int y, int z, BoundingBox boundingBox) {
        return (minY < y + boundingBox.getMinY() && maxY > y + boundingBox.getMinY()) ||
                (minY < y + boundingBox.getMaxY() && maxY > y + boundingBox.getMaxY()) ||
                (minY > y + boundingBox.getMinY() && maxY < y + boundingBox.getMaxY());
    }

    public boolean intersectsZ(double x, double y, double z, BoundingBox boundingBox) {
        return minZ - (z + boundingBox.getMaxZ()) < -1.0E-7 &&
                maxZ - (z + boundingBox.getMinZ()) > 1.0E-7;
    }
}
