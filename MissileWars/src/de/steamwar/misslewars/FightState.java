package de.steamwar.misslewars;

import de.steamwar.gamecore.state.GameStateMachine;

public enum FightState {
    WAITING,
    FIGHTING,
    END;

    public static final GameStateMachine<FightState> lifecycle = new GameStateMachine<>(WAITING);
}
