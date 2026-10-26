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

package de.steamwar.lobby.particle.elements;

import de.steamwar.lobby.particle.BodyFrame;
import de.steamwar.lobby.particle.ParticleElement;
import de.steamwar.lobby.particle.ParticleTickData;
import org.bukkit.Location;
import org.bukkit.util.Vector;

public class Circle extends DelegatingParticleElement {

    private double distance;
    private double speed;
    private double phase;

    public Circle(ParticleElement particleElement) {
        super(particleElement);
        this.distance = 1;
        this.speed = 1;
    }

    public Circle(ParticleElement particleElement, double distance, double speed) {
        super(particleElement);
        this.distance = distance;
        this.speed = speed;
    }

    public Circle(ParticleElement particleElement, double distance, double speed, double phaseDegrees) {
        this(particleElement, distance, speed);
        this.phase = Math.toRadians(phaseDegrees);
    }

    @Override
    public void tick(ParticleTickData particleTickData) {
        Location location = particleTickData.getLocation();
        BodyFrame frame = particleTickData.getFrame();
        if (frame != null) {
            particleElement.tick(particleTickData.withLocation(location.clone().add(frame.ring(distance, (particleTickData.getDeg() * speed) % 360 + phase))));
            return;
        }

        Vector vector = new Vector(distance, 0, 0);
        vector.rotateAroundY((particleTickData.getDeg() * speed) % 360 + phase);
        ParticleTickData nParticleTickData = particleTickData.withLocation(location.clone().add(vector));
        particleElement.tick(nParticleTickData);
    }
}
