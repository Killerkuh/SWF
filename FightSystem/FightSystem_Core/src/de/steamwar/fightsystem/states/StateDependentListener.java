package de.steamwar.fightsystem.states;

import de.steamwar.fightsystem.Config;
import de.steamwar.fightsystem.FightSystem;
import de.steamwar.fightsystem.winconditions.Winconditions;
import de.steamwar.gamecore.GameConfig;
import org.bukkit.event.Listener;

import java.util.Set;

@Deprecated
public class StateDependentListener extends de.steamwar.gamecore.state.StateDependentListener<FightState> implements IStateDependent {
    public StateDependentListener(Winconditions wincondition, Set<FightState> states, Listener listener) {
        this(Config.GameModeConfig.WinConditions.contains(wincondition), states, listener);
    }

    public StateDependentListener(boolean active, Set<FightState> states, Listener listener) {
        super(FightState.lifecycle, active, states, FightSystem.getPlugin(), listener);
    }

    public StateDependentListener(Set<de.steamwar.gamecore.ArenaMode> modes, Set<FightState> states, Listener listener) {
        super(FightState.lifecycle, modes, GameConfig.mode, states, FightSystem.getPlugin(), listener);
    }
}
