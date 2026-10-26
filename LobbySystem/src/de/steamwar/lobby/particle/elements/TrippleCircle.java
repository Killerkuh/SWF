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
import de.steamwar.lobby.particle.ParticleTickType;
import org.bukkit.Location;
import org.bukkit.util.Vector;

public class TrippleCircle extends Circle {

    private ParticleElement second;
    private ParticleElement third;

    private double distance;
    private double speed;

    public TrippleCircle(ParticleElement first, ParticleElement second, ParticleElement third) {
        super(first);
        this.second = second;
        this.distance = 1;
        this.speed = 1;
    }

    public TrippleCircle(ParticleElement first, ParticleElement second, ParticleElement third, double distance, double speed) {
        super(first);
        this.second = second;
        this.third = third;
        this.distance = distance;
        this.speed = speed;
    }

    @Override
    public ParticleTickType tickType() {
        if (particleElement.tickType() == second.tickType() && particleElement.tickType() == third.tickType()) {
            return particleElement.tickType();
        }
        return ParticleTickType.MOVE;
    }

    @Override
    public void tick(ParticleTickData particleTickData) {
        Location location = particleTickData.getLocation();
        BodyFrame frame = particleTickData.getFrame();
        if (frame != null) {
            double angle = (particleTickData.getDeg() * speed) % 360;
            particleElement.tick(particleTickData.withLocation(location.clone().add(frame.ring(distance, angle))));
            second.tick(particleTickData.withLocation(location.clone().add(frame.ring(distance, angle + Math.toRadians(120)))));
            third.tick(particleTickData.withLocation(location.clone().add(frame.ring(distance, angle + Math.toRadians(240)))));
            return;
        }

        Vector vector = new Vector(distance, 0, 0);
        vector.rotateAroundY((particleTickData.getDeg() * speed) % 360);

        particleElement.tick(particleTickData.withLocation(location.clone().add(vector)));

        vector.rotateAroundY(Math.toRadians(120));
        second.tick(particleTickData.withLocation(location.clone().add(vector)));

        vector.rotateAroundY(Math.toRadians(120));
        third.tick(particleTickData.withLocation(location.clone().add(vector)));
    }
}
