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
package de.steamwar.lobby.particle.elements.touch;

import de.steamwar.lobby.particle.ParticleElement;
import de.steamwar.lobby.particle.ParticleTickData;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.util.Vector;

// Enchanting glyphs that fly between each point and the player's chest. Spawned with an amount of 0, the offset becomes
// the glyph's path: it appears at location + offset and flies to the location, like glyphs flying into an enchanting
// table.
public class GlyphPath implements ParticleElement {

    public enum Direction {
        INTO_PLAYER,
        OUT_OF_PLAYER,
    }

    private static final double CHEST = 1.2;

    private final Direction direction;
    private final double spreadX;
    private final double spreadY;
    private final double spreadZ;
    private final int count;

    public GlyphPath(Direction direction, double spreadX, double spreadY, double spreadZ, int count) {
        this.direction = direction;
        this.spreadX = spreadX;
        this.spreadY = spreadY;
        this.spreadZ = spreadZ;
        this.count = count;
    }

    @Override
    public void tick(ParticleTickData particleTickData) {
        Location chest = particleTickData.getPlayer().getLocation().add(0, CHEST, 0);
        for (int i = 0; i < count; i++) {
            // Spread like the game spreads particles, as the game does not spread those spawned with an amount of 0
            Location point = particleTickData.getLocation().clone().add(RANDOM.nextGaussian() * spreadX, RANDOM.nextGaussian() * spreadY, RANDOM.nextGaussian() * spreadZ);
            Vector fromChest = point.toVector().subtract(chest.toVector());
            Location target = direction == Direction.INTO_PLAYER ? chest : point;
            Vector path = direction == Direction.INTO_PLAYER ? fromChest : fromChest.multiply(-1);
            display(particleTickData, player -> player.spawnParticle(Particle.ENCHANT, target, 0, path.getX(), path.getY(), path.getZ(), 1));
        }
    }
}
