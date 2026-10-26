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

import java.util.function.UnaryOperator;

public class LocationMutator extends DelegatingParticleElement {

    private UnaryOperator<Location> mutator;
    // Set for plain offsets, which turn into right/up/forward when placed relative to the body
    private Vector offset;

    public LocationMutator(ParticleElement particleElement, UnaryOperator<Location> mutator) {
        super(particleElement);
        this.mutator = mutator;
    }

    public LocationMutator(ParticleElement particleElement, double vx, double vy, double vz) {
        this(particleElement, location -> location.add(vx, vy, vz));
        this.offset = new Vector(vx, vy, vz);
    }

    @Override
    public void tick(ParticleTickData particleTickData) {
        BodyFrame frame = particleTickData.getFrame();
        if (frame != null && offset != null) {
            Location location = particleTickData.getLocation().clone().add(frame.local(offset.getX(), offset.getY(), offset.getZ()));
            particleElement.tick(particleTickData.withLocation(location));
            return;
        }
        ParticleTickData nParticleTickData = particleTickData.withLocation(mutator.apply(particleTickData.getLocation()));
        particleElement.tick(nParticleTickData);
    }
}
