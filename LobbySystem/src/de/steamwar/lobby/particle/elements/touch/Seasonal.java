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
import de.steamwar.lobby.particle.elements.DelegatingParticleElement;

import java.time.LocalDate;
import java.time.Month;

// Only shows during the given month
public class Seasonal extends DelegatingParticleElement {

    private final Month month;

    public Seasonal(Month month, ParticleElement particleElement) {
        super(particleElement);
        this.month = month;
    }

    @Override
    public void tick(ParticleTickData particleTickData) {
        if (LocalDate.now().getMonth() == month) {
            particleElement.tick(particleTickData);
        }
    }
}
