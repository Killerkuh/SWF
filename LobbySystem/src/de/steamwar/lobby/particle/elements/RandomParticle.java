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

import de.steamwar.lobby.particle.ParticleElement;
import de.steamwar.lobby.particle.ParticleEnum;
import de.steamwar.lobby.particle.ParticleTickData;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.WeakHashMap;

public class RandomParticle implements ParticleElement {

    // Weak keys drop players once they quit, so each player rolls again on their next session
    private final Map<Player, Integer> data = new WeakHashMap<>();
    private final ParticleEnum[] particleEnums;

    public RandomParticle(ParticleEnum... particleEnums) {
        if (particleEnums.length == 0) {
            throw new IllegalArgumentException("ParticleEnums must not be empty");
        }
        this.particleEnums = particleEnums;
    }

    @Override
    public void tick(ParticleTickData particleTickData) {
        int currentNumber = data.computeIfAbsent(particleTickData.getPlayer(), player -> RANDOM.nextInt(particleEnums.length));
        particleEnums[currentNumber].getParticle().getParticleElement().tick(particleTickData);
    }
}
