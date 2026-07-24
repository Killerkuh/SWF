package de.steamwar.fightsystem.states;

import de.steamwar.fightsystem.Config;
import de.steamwar.fightsystem.winconditions.Winconditions;
import de.steamwar.gamecore.GameConfig;

import java.util.Set;

@Deprecated
public abstract class StateDependent extends de.steamwar.gamecore.state.StateDependent<FightState> implements IStateDependent {
    protected StateDependent(Winconditions wincondition, Set<FightState> states) {
        this(Config.GameModeConfig.WinConditions.contains(wincondition), states);
    }

    protected StateDependent(Set<de.steamwar.gamecore.ArenaMode> modes, Set<FightState> states) {
        super(FightState.lifecycle, modes, GameConfig.mode, states);
    }

    protected StateDependent(boolean enabled, Set<FightState> states) {
        super(FightState.lifecycle, enabled, states);
    }
}
