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

package de.steamwar.lobby.particle.elements;

import de.steamwar.lobby.particle.Gradient;
import de.steamwar.lobby.particle.ParticleElement;
import de.steamwar.lobby.particle.ParticleTickData;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;

import java.util.function.BiFunction;

// A particle that needs extra data, computed per tick from the tick and spawn location so colours can follow a gradient
public class DataParticle implements ParticleElement {

    private final Particle particle;
    private final float vx;
    private final float vy;
    private final float vz;
    private final double speed;
    private final int count;
    private final BiFunction<ParticleTickData, Location, Object> data;

    public DataParticle(Particle particle, float vx, float vy, float vz, double speed, int count, BiFunction<ParticleTickData, Location, Object> data) {
        this.particle = particle;
        this.vx = vx;
        this.vy = vy;
        this.vz = vz;
        this.speed = speed;
        this.count = count;
        this.data = data;
    }

    // The gradient's colour at this tick, the same way dust particles pick it; a random colour without gradient
    public static Color color(Gradient gradient, ParticleTickData particleTickData) {
        if (gradient == null) {
            return Color.fromRGB(RANDOM.nextInt(256), RANDOM.nextInt(256), RANDOM.nextInt(256));
        }
        java.awt.Color color = gradient.getColor((particleTickData.getDeg() * 10) % 360, 360);
        return Color.fromRGB(color.getRed(), color.getGreen(), color.getBlue());
    }

    @Override
    public void tick(ParticleTickData particleTickData) {
        Location location = particleTickData.getLocation().add(0.0, 0.2, 0.0);
        Object value = data.apply(particleTickData, location);
        display(particleTickData, player -> player.spawnParticle(particle, location, count, vx, vy, vz, speed, value));
    }
}
