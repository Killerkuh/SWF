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

import de.steamwar.lobby.particle.ParticleData;
import de.steamwar.lobby.particle.ParticleElement;
import de.steamwar.lobby.particle.ParticleTickData;

public class Group extends DelegatingParticleElement {

    private final ParticleElement[] rest;

    public Group(ParticleElement particleElement, ParticleElement... rest) {
        super(particleElement);
        this.rest = rest;
    }

    @Override
    public String attribute() {
        return null;
    }

    @Override
    public void aggregateAttributes(ParticleData particleData) {
        particleElement.aggregateAttributes(particleData);
        for (ParticleElement particleElement : rest) {
            particleElement.aggregateAttributes(particleData);
        }
    }

    @Override
    public void tick(ParticleTickData particleTickData) {
        particleElement.tick(particleTickData);
        for (ParticleElement particleElement : rest) {
            particleElement.tick(particleTickData);
        }
    }
}
