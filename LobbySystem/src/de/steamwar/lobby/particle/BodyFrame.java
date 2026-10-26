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

package de.steamwar.lobby.particle;

import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.util.Vector;

// The player's body as a coordinate system: origin at the feet, up towards the head, forward out of the chest.
// Standing it turns with the body (as BodyMotion tracks it); gliding or swimming the body lies along the look direction.
@Getter
public class BodyFrame {

    private static final Vector WORLD_UP = new Vector(0, 1, 0);
    private static final double HALF_BODY = 0.9;

    private final Location origin;
    private final Vector right;
    private final Vector up;
    private final Vector forward;
    // Reference directions of rings around the body; they do not turn with the body
    private final Vector ringStart;
    private final Vector ringSide;

    private BodyFrame(Location origin, Vector right, Vector up, Vector forward) {
        this.origin = origin;
        this.right = right;
        this.up = up;
        this.forward = forward;

        // World east projected onto the plane around the body, so a standing ring matches the world ring
        Vector start = new Vector(1, 0, 0).subtract(up.clone().multiply(up.getX()));
        if (start.lengthSquared() < 1e-6) {
            start = new Vector(0, 0, 1).subtract(up.clone().multiply(up.getZ()));
        }
        this.ringStart = start.normalize();
        this.ringSide = up.clone().crossProduct(ringStart);
    }

    public static BodyFrame of(Player player) {
        Location location = player.getLocation();
        Pose pose = player.getPose();
        if (pose == Pose.FALL_FLYING || pose == Pose.SWIMMING) {
            Vector up = location.getDirection().normalize();
            Vector right = up.clone().crossProduct(WORLD_UP);
            if (right.lengthSquared() < 1e-6) {
                right = horizontal(BodyMotion.yaw(player)).crossProduct(WORLD_UP);
            }
            right.normalize();
            Vector forward = up.clone().crossProduct(right).normalize();
            // The lying body is centred in its short hitbox, its feet lie behind the centre
            Location origin = location.clone().add(0, player.getHeight() / 2, 0).subtract(up.clone().multiply(HALF_BODY));
            return new BodyFrame(origin, right, up, forward);
        }

        Vector forward = horizontal(BodyMotion.yaw(player));
        Vector right = forward.clone().crossProduct(WORLD_UP).normalize();
        return new BodyFrame(location, right, WORLD_UP.clone(), forward);
    }

    private static Vector horizontal(float yaw) {
        double radians = Math.toRadians(yaw);
        return new Vector(-Math.sin(radians), 0, Math.cos(radians));
    }

    public Vector local(double right, double up, double forward) {
        return this.right.clone().multiply(right)
                .add(this.up.clone().multiply(up))
                .add(this.forward.clone().multiply(forward));
    }

    // A point on a ring around the up axis; angle 0 and the turning direction match the world rings
    public Vector ring(double distance, double angle) {
        return ringStart.clone().multiply(Math.cos(angle) * distance).add(ringSide.clone().multiply(Math.sin(angle) * distance));
    }
}
