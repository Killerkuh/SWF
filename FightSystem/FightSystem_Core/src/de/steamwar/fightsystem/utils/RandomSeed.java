/*
 * This file is a part of the SteamWar software.
 *
 * Copyright (C) 2020  SteamWar.de-Serverteam
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.fightsystem.utils;

import de.steamwar.fightsystem.ArenaMode;
import de.steamwar.fightsystem.record.GlobalRecorder;
import de.steamwar.fightsystem.states.FightState;
import de.steamwar.fightsystem.states.OneShotStateDependent;
import lombok.Getter;

import java.util.Random;

public class RandomSeed {

    @Getter
    private boolean initialized = false;
    private long seed;

    public RandomSeed() {
        new OneShotStateDependent(ArenaMode.AntiReplay, FightState.PreSchemSetup, () -> {
            initialized = true;
            this.seed = System.nanoTime();
            GlobalRecorder.getInstance().seed(seed);
        });
    }

    public void setSeed(long seed) {
        initialized = true;
        this.seed = seed;
    }

    public Random getRandom(int derivation) {
        return new Random(seed ^ new Random(derivation).nextLong());
    }
}
