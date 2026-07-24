package de.steamwar.fightsystem.states;

import de.steamwar.fightsystem.Config;
import de.steamwar.fightsystem.winconditions.Winconditions;
import de.steamwar.gamecore.GameConfig;

import java.util.Set;

@Deprecated
public class OneShotStateDependent extends de.steamwar.gamecore.state.OneShotStateDependent<FightState> implements IStateDependent {
    public OneShotStateDependent(Set<de.steamwar.gamecore.ArenaMode> modes, Set<FightState> states, Runnable runnable) {
        super(FightState.lifecycle, modes, GameConfig.mode, states, runnable);
    }

    public OneShotStateDependent(Winconditions wincondition, Set<FightState> states, Runnable runnable) {
        this(Config.GameModeConfig.WinConditions.contains(wincondition), states, runnable);
    }

    public OneShotStateDependent(boolean active, Set<FightState> states, Runnable runnable) {
        super(FightState.lifecycle, active, states, runnable);
    }
}
