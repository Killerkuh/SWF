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

import de.steamwar.lobby.particle.BodyMotion;
import de.steamwar.lobby.particle.ParticleElement;
import de.steamwar.lobby.particle.ParticleTickData;
import de.steamwar.lobby.particle.elements.DelegatingParticleElement;
import org.bukkit.entity.Player;

// Shows the burst once at the player's feet in the tick the event happens
public class EventBurst extends DelegatingParticleElement {

    public enum Trigger {
        JUMP,
        LAND,
        SNEAK,
    }

    private final Trigger trigger;
    // Landings from lower than this many blocks are ignored
    private final double minimumFall;

    public EventBurst(Trigger trigger, ParticleElement burst) {
        this(trigger, 0, burst);
    }

    public EventBurst(Trigger trigger, double minimumFall, ParticleElement burst) {
        super(burst);
        this.trigger = trigger;
        this.minimumFall = minimumFall;
    }

    @Override
    public void tick(ParticleTickData particleTickData) {
        Player player = particleTickData.getPlayer();
        boolean happened = switch (trigger) {
            case JUMP -> BodyMotion.jumped(player);
            case LAND -> BodyMotion.landed(player) >= minimumFall;
            case SNEAK -> BodyMotion.startedSneaking(player);
        };
        if (happened) {
            particleElement.tick(particleTickData.withLocation(player.getLocation()));
        }
    }
}
