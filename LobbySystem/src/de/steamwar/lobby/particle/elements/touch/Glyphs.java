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

package de.steamwar.lobby.particle.elements.touch;

import de.steamwar.lobby.particle.ParticleElement;
import de.steamwar.lobby.particle.ParticleTickData;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.util.Vector;

// Enchanting glyphs that fly along a path. Spawned with an amount of 0, the offset becomes the glyph's motion: it
// appears at location + offset and flies back to the location, like glyphs flying into an enchanting table.
public class Glyphs implements ParticleElement {

    public enum Path {
        // From random points on the ground around the player into the chest
        INTO_PLAYER,
        // From the chest outwards to a ring around the player
        OUT_OF_PLAYER,
    }

    private static final double CHEST = 1.2;

    private final Path path;
    private final int amount;
    private final double radius;

    public Glyphs(Path path, int amount, double radius) {
        this.path = path;
        this.amount = amount;
        this.radius = radius;
    }

    @Override
    public void tick(ParticleTickData particleTickData) {
        Location chest = particleTickData.getPlayer().getLocation().add(0, CHEST, 0);
        for (int i = 0; i < amount; i++) {
            Location target;
            Vector from;
            if (path == Path.INTO_PLAYER) {
                double angle = RANDOM.nextDouble() * 2 * Math.PI;
                double distance = radius * (0.5 + RANDOM.nextDouble() / 2);
                target = chest;
                from = new Vector(Math.cos(angle) * distance, -CHEST, Math.sin(angle) * distance);
            } else {
                double angle = 2 * Math.PI * i / amount;
                Vector out = new Vector(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
                target = chest.clone().add(out);
                from = out.multiply(-1);
            }
            Location spawn = target;
            display(particleTickData, player -> player.spawnParticle(Particle.ENCHANT, spawn, 0, from.getX(), from.getY(), from.getZ(), 1));
        }
    }
}
