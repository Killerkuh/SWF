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

import lombok.RequiredArgsConstructor;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.bukkit.util.VoxelShape;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class SimulatorPreviewTNT {

    private static final Random random = new Random();

    private final SimulatorPreviewData data;
    private boolean gravity = true;
    private int fuse = 80;
    private double x;
    private double y;
    private double z;
    private double vx;
    private double vy;
    private double vz;

    private SimulatorPreviewVec collide = new SimulatorPreviewVec();
    private boolean onGround;

    public SimulatorPreviewTNT(SimulatorPreviewData data, double x, double y, double z) {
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
        // vx = collide.x;
        vy = collide.y;
        // vz = collide.z;
        // TODO: Get Block -> updateEntityMovementAfterFallOn!
        // TODO: Get BlockSpeedFactor multiply
    }

    public static boolean equal(double x, double y) {
        return Math.abs(y - x) < (double) 1.0E-5F;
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
        SimulatorPreviewAABB box = new SimulatorPreviewAABB(x, y, z, x + 0.98, y + 0.98, z + 0.98);
        SimulatorPreviewAABB initialCollisionBox = box.copy();
        initialCollisionBox.expandTowards(vx, vy, vz);
        System.out.println(vy);

        List<CollisionData> collisionDataList = new ArrayList<>();
        for (int x = floor(initialCollisionBox.minX - 1.0E-7) - 1; x < floor(initialCollisionBox.maxX + 1.0E-7) + 1; x++) {
            for (int y = floor(initialCollisionBox.minY - 1.0E-7) - 1; y < floor(initialCollisionBox.maxY + 1.0E-7) + 1; y++) {
                for (int z = floor(initialCollisionBox.minZ - 1.0E-7) - 1; z < floor(initialCollisionBox.maxZ + 1.0E-7) + 1; z++) {
                    System.out.println(x + " " + y + " " + z);
                    VoxelShape shape = data.getBlockShape(x, y, z);
                    if (shape == null) continue;
                    List<BoundingBox> collisionBoxes = initialCollisionBox.intersects(x, y, z, shape);
                    if (collisionBoxes.isEmpty()) continue;
                    collisionDataList.add(new CollisionData(x, y, z, collisionBoxes));
                }
            }
        }
        if (collisionDataList.isEmpty()) {
            System.out.println("No collision found");
            collide.x = vx;
            collide.y = vy;
            collide.z = vz;
            return;
        }

        double vx = this.vx;
        double vy = this.vy;
        double vz = this.vz;

        System.out.println(vx + " " + vy + " " + vz);

        if (vy != 0) {
            for (CollisionData collisionData : collisionDataList) {
                vy = collideY(box, collisionData, vy);
            }
            if (vy != 0) box.add(0, vy, 0);
        }

        boolean xSmaller = Math.abs(vx) < Math.abs(vz);
        if (xSmaller && vz != 0) {
            for (CollisionData collisionData : collisionDataList) {
                vz = collideZ(box, collisionData, vz);
            }
            if (vz != 0) box.add(0, 0, vz);
        }

        if (vx != 0) {
            for (CollisionData collisionData : collisionDataList) {
                vx = collideX(box, collisionData, vx);
            }
            if (vx != 0) box.add(vx, 0, 0);
        }

        if (!xSmaller && vz != 0) {
            for (CollisionData collisionData : collisionDataList) {
                vz = collideZ(box, collisionData, vz);
            }
            if (vz != 0) box.add(0, 0, vz);
        }

        System.out.println(vx + " " + vy + " " + vz);

        collide.x = vx;
        collide.y = vy;
        collide.z = vz;
    }

    public static int floor(double value) {
        int i = (int) value;
        return value < (double) i ? i - 1 : i;
    }

    public static double collideX(SimulatorPreviewAABB box, CollisionData collisionData, double vx) {
        if (vx < 0) {
            for (BoundingBox boundingBox : collisionData.collisions) {
                if (box.intersectsX(collisionData.x + vx, collisionData.y, collisionData.z, boundingBox)) {
                    vx = Math.max(vx, boundingBox.getMaxX());
                }
            }
        } else {
            for (BoundingBox boundingBox : collisionData.collisions) {
                if (box.intersectsX(collisionData.x + vx, collisionData.y, collisionData.z, boundingBox)) {
                    vx = Math.min(vx, boundingBox.getMinX());
                }
            }
            vx -= box.sizeY();
        }
        return vx;
    }

    public static double collideY(SimulatorPreviewAABB box, CollisionData collisionData, double vy) {
        double size = box.sizeY();
        box = box.copy();
        box.expandTowards(0, vy, 0);
        if (vy < 0) {
            for (BoundingBox boundingBox : collisionData.collisions) {
                if (box.intersectsY(collisionData.x, collisionData.y, collisionData.z, boundingBox)) {
                    vy = Math.max(vy, boundingBox.getMaxY() + collisionData.y - box.minY - size);
                }
            }
            System.out.println("N: " + vy);
        } else {
            for (BoundingBox boundingBox : collisionData.collisions) {
                if (box.intersectsY(collisionData.x, collisionData.y, collisionData.z, boundingBox)) {
                    vy = Math.min(vy, boundingBox.getMinY() + collisionData.y - box.minY - size);
                }
            }
            System.out.println("P: " + vy);
        }
        return vy;
    }

    public static double collideZ(SimulatorPreviewAABB box, CollisionData collisionData, double vz) {
        if (vz < 0) {
            for (BoundingBox boundingBox : collisionData.collisions) {
                if (box.intersectsZ(collisionData.x, collisionData.y, collisionData.z + vz, boundingBox)) {
                    vz = Math.max(vz, boundingBox.getMaxZ());
                }
            }
        } else {
            for (BoundingBox boundingBox : collisionData.collisions) {
                if (box.intersectsZ(collisionData.x, collisionData.y, collisionData.z + vz, boundingBox)) {
                    vz = Math.min(vz, boundingBox.getMinZ());
                }
            }
            vz -= box.sizeZ();
        }
        return vz;
    }

    public void explode() {
        // TODO: Implement
    }

    @RequiredArgsConstructor
    private class CollisionData {
        private final int x;
        private final int y;
        private final int z;
        private final List<BoundingBox> collisions;
    }
}
