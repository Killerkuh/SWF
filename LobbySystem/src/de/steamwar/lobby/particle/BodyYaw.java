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

import lombok.experimental.UtilityClass;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.WeakHashMap;

// The direction a player's body faces, worked out the way the Minecraft client turns the body, because the server's
// own body rotation for players does not follow what other players see. Walking turns the body towards the walking
// direction, and standing still it only turns once the head looks more than 50 degrees to the side.
@UtilityClass
public class BodyYaw {

    private final float MAX_HEAD_TURN = 50;
    private final double MOVING = 0.0025;

    private final Map<Player, State> states = new WeakHashMap<>();

    private static class State {
        private float body;
        private double x;
        private double z;
    }

    // Called once per server tick for every online player
    public void tick(Player player) {
        Location location = player.getLocation();
        State state = states.get(player);
        if (state == null) {
            state = new State();
            state.body = location.getYaw();
            state.x = location.getX();
            state.z = location.getZ();
            states.put(player, state);
            return;
        }

        float head = location.getYaw();
        double dx = location.getX() - state.x;
        double dz = location.getZ() - state.z;
        state.x = location.getX();
        state.z = location.getZ();

        float target = state.body;
        if (dx * dx + dz * dz > MOVING) {
            target = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
            // Walking backwards keeps the body facing forwards
            float away = Math.abs(wrap(head) - target);
            if (away > 95 && away < 265) {
                target -= 180;
            }
        }
        state.body += wrap(target - state.body) * 0.3f;
        float headTurn = wrap(head - state.body);
        if (Math.abs(headTurn) > MAX_HEAD_TURN) {
            state.body += headTurn - Math.signum(headTurn) * MAX_HEAD_TURN;
        }
    }

    // The tracked body direction in degrees, or the head direction for players not tracked yet
    public float of(Player player) {
        State state = states.get(player);
        return state == null ? player.getLocation().getYaw() : state.body;
    }

    private float wrap(float degrees) {
        float wrapped = degrees % 360;
        if (wrapped >= 180) wrapped -= 360;
        if (wrapped < -180) wrapped += 360;
        return wrapped;
    }
}
