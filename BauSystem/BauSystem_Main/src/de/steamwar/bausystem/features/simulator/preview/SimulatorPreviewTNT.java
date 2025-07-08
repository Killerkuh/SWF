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

import org.bukkit.Axis;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.bukkit.util.VoxelShape;

import java.util.Random;

public class SimulatorPreviewTNT {

    private static final double size = 0.98;
    private static final Random random = new Random();

    private final SimulatorPreviewCalculator data;
    private boolean gravity = true;
    int fuse = 80;
    double x;
    double y;
    double z;
    double vx;
    double vy;
    double vz;

    private SimulatorPreviewVec collide = new SimulatorPreviewVec();
    private boolean onGround;
    boolean removed = false;

    public SimulatorPreviewTNT(SimulatorPreviewCalculator data, double x, double y, double z) {
        this.data = data;

        this.x = x;
        this.y = y;
        this.z = z;

        double d = random.nextDouble() * Math.PI * 2;
        this.vx = -Math.sin(d) * 0.02;
        this.vy = 0.2;
        this.vz = -Math.cos(d) * 0.02;
    }

    public void tick() {
        System.out.println(x + " " + y + " " + z);
        // TODO: Issue in movement still!
        // System.out.println(x + " " + y + " " + z);
        // Gravity
        if (gravity) {
            vy -= 0.04;
        }

        // Movement
        move();

        // TODO: EffectsFromOtherBlocks

        // Velocity * 0.98
        vx *= 0.98;
        vy *= 0.98;
        vz *= 0.98;

        // OnGround Velocity * 0.7 -0.5 0.7
        if (onGround) {
            vx *= 0.7;
            vy *= -0.5;
            vz *= 0.7;
        }

        // Decrease Fuse
        fuse--;
        if (fuse <= 0) {
            // Explode on zero Fuse
            explode();
        } else {
            // TODO: or do water Movement!
        }
    }

    public void move() {
        collide();
        double collisionLengthSquared = collide.lengthSquared();
        if (collisionLengthSquared > 1.0E-7 || new Vector(vx, vy, vz).lengthSquared() - collisionLengthSquared < 1.0E-7) {
            x += collide.x;
            y += collide.y;
            z += collide.z;
        }

        boolean xCollision = !equal(vx, collide.x);
        boolean zCollision = !equal(vz, collide.z);
        boolean horizontalCollision = xCollision || zCollision;
        if (Math.abs(vy) > 0.0F) {
            boolean verticalCollision = vy != collide.y;
            onGround = verticalCollision && vy < (double) 0.0F;
        }

        if (horizontalCollision) {
            if (xCollision) vx = 0;
            if (zCollision) vz = 0;
        }
        vx = collide.x;
        vy = collide.y;
        vz = collide.z;
        // TODO: Get Block -> updateEntityMovementAfterFallOn!
        // TODO: Get BlockSpeedFactor multiply
    }

    public static boolean equal(double first, double second) {
        return Math.abs(second - first) < (double) 1.0E-5F;
    }

    public void collide() {
        boolean xZero = vx == 0;
        boolean zZero = vz == 0;
        if (xZero && vy == 0 && zZero) {
            collide.x = 0;
            collide.y = 0;
            collide.z = 0;
            return;
        }
        SimulatorPreviewAABB box = new SimulatorPreviewAABB(x, y, z, x + size, y + size, z + size);

        double vx = this.vx;
        double vy = this.vy;
        double vz = this.vz;

        if (vy != 0) {
            vy = iterateBlocks(box.copy(), Axis.Y, vy);
            if (vy != 0) box.add(0, vy, 0);
        }

        boolean xSmaller = Math.abs(vx) < Math.abs(vz);
        if (xSmaller && vz != 0) {
            vz = iterateBlocks(box.copy(), Axis.Z, vz);
            if (vz != 0) box.add(0, 0, vz);
        }

        if (vx != 0) {
            vx = iterateBlocks(box.copy(), Axis.X, vx);
            if (vx != 0) box.add(vx, 0, 0);
        }

        if (!xSmaller && vz != 0) {
            vz = iterateBlocks(box.copy(), Axis.Z, vz);
            if (vz != 0) box.add(0, 0, vz);
        }

        collide.x = vx;
        collide.y = vy;
        collide.z = vz;
    }

    private double iterateBlocks(SimulatorPreviewAABB box, Axis axis, double v) {
        switch (axis) {
            case X -> box.expandTowards(v, 0, 0);
            case Y -> box.expandTowards(0, v, 0);
            case Z -> box.expandTowards(0, 0, v);
        }
        boolean negative = v < 0;
        for (int x = floor(box.minX - 1.0E-7) - 1; x < floor(box.maxX + 1.0E-7) + 1; x++) {
            for (int y = floor(box.minY - 1.0E-7) - 1; y < floor(box.maxY + 1.0E-7) + 1; y++) {
                for (int z = floor(box.minZ - 1.0E-7) - 1; z < floor(box.maxZ + 1.0E-7) + 1; z++) {
                    VoxelShape shape = data.getBlockShape(x, y, z);
                    if (shape == null) continue;
                    for (BoundingBox other : shape.getBoundingBoxes()) {
                        switch (axis) {
                            case X -> {
                                if (box.intersects(x, y, z, other)) {
                                    if (negative) {
                                        v = Math.max(v, x + other.getMaxX() - this.x);
                                    } else {
                                        v = Math.min(v, x + other.getMinX() - this.x - size);
                                    }
                                }
                            }
                            case Y -> {
                                if (box.intersects(x, y, z, other)) {
                                    if (negative) {
                                        v = Math.max(v, y + other.getMaxY() - this.y);
                                    } else {
                                        v = Math.min(v, y + other.getMinY() - this.y - size);
                                    }
                                }
                            }
                            case Z -> {
                                if (box.intersects(x, y, z, other)) {
                                    if (negative) {
                                        v = Math.max(v, z + other.getMaxZ() - this.z);
                                    } else {
                                        v = Math.min(v, z + other.getMinZ() - this.z - size);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return v;
    }

    public static int floor(double value) {
        int i = (int) value;
        return value < (double) i ? i - 1 : i;
    }

    public void explode() {
        removed = true;
        // TODO: Implement
    }
}
