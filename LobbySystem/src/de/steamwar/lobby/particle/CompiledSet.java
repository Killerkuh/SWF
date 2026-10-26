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

package de.steamwar.lobby.particle;

import de.steamwar.lobby.particle.slot.ParticleEntry;
import de.steamwar.lobby.particle.slot.ParticleSet;

import java.util.ArrayList;
import java.util.List;

public class CompiledSet {

    private final List<ParticleElement> always = new ArrayList<>();
    private final List<ParticleElement> move = new ArrayList<>();

    public static CompiledSet of(ParticleElement... particleElements) {
        CompiledSet compiledSet = new CompiledSet();
        for (ParticleElement particleElement : particleElements) {
            compiledSet.add(particleElement);
        }
        return compiledSet;
    }

    // Entries whose design or particle type is not unlocked are skipped, not removed
    public static CompiledSet of(ParticleSet particleSet, UnlockContext context) {
        CompiledSet compiledSet = new CompiledSet();
        for (ParticleEntry entry : particleSet.getEntries()) {
            if (entry.isUnlocked(context)) {
                compiledSet.add(entry.build());
                ParticleElement touch = entry.buildTouch();
                if (touch != null) {
                    compiledSet.add(touch);
                }
            }
        }
        return compiledSet;
    }

    public void add(ParticleElement particleElement) {
        if (particleElement.tickType() == ParticleTickType.ALWAYS) {
            always.add(particleElement);
        } else {
            move.add(particleElement);
        }
    }

    public boolean hasAlways() {
        return !always.isEmpty();
    }

    public boolean hasMove() {
        return !move.isEmpty();
    }

    public void tickAlways(ParticleTickData particleTickData) {
        always.forEach(particleElement -> particleElement.tick(particleTickData));
    }

    public void tickMove(ParticleTickData particleTickData) {
        move.forEach(particleElement -> particleElement.tick(particleTickData));
    }
}
