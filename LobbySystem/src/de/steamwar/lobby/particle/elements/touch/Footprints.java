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
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.WeakHashMap;

// Leaves a print every given distance on the ground and keeps showing it for a while after the player walked on
public class Footprints extends DelegatingParticleElement {

    private record Print(Location location, int age) {
    }

    private final int lifetime;
    private final double step;
    // Weak keys drop players once they quit
    private final Map<Player, Deque<Print>> prints = new WeakHashMap<>();

    public Footprints(ParticleElement particleElement, int lifetime, double step) {
        super(particleElement);
        this.lifetime = lifetime;
        this.step = step;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void tick(ParticleTickData particleTickData) {
        Player player = particleTickData.getPlayer();
        Deque<Print> playerPrints = prints.computeIfAbsent(player, key -> new ArrayDeque<>());
        Location feet = player.getLocation();
        Print last = playerPrints.peekLast();
        if (player.isOnGround() && (last == null || last.location().getWorld() != feet.getWorld() || last.location().distanceSquared(feet) > step * step)) {
            playerPrints.addLast(new Print(feet, 0));
        }

        int size = playerPrints.size();
        for (int i = 0; i < size; i++) {
            Print print = playerPrints.pollFirst();
            if (print.age() >= lifetime) continue;
            particleElement.tick(particleTickData.withLocation(print.location().clone()));
            playerPrints.addLast(new Print(print.location(), print.age() + 1));
        }
    }
}
