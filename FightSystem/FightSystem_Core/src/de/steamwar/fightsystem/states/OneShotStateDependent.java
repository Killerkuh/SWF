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

package de.steamwar.fightsystem.states;

import de.steamwar.fightsystem.ArenaMode;
import de.steamwar.fightsystem.Config;
import de.steamwar.fightsystem.winconditions.Winconditions;

import java.util.Set;

public class OneShotStateDependent extends StateDependent {

    private final Runnable runnable;

    public OneShotStateDependent(Set<ArenaMode> mode, Set<FightState> states, Runnable runnable) {
        super(mode, states);
        this.runnable = runnable;
        register();
    }

    public OneShotStateDependent(Winconditions wincondition, Set<FightState> states, Runnable runnable) {
        super(Config.GameModeConfig.WinConditions.contains(wincondition), states);
        this.runnable = runnable;
        register();
    }

    public OneShotStateDependent(boolean active, Set<FightState> states, Runnable runnable) {
        super(active, states);
        this.runnable = runnable;
        register();
    }

    @Override
    public void enable() {
        runnable.run();
    }

    @Override
    public void disable() {
        //Do nothing, oneshot
    }
}
