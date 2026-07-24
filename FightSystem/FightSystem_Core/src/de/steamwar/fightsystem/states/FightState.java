package de.steamwar.fightsystem.states;

import de.steamwar.gamecore.state.GameStateMachine;
import de.steamwar.gamecore.state.IStateDependent;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public enum FightState {
    PRE_LEADER_SETUP,
    PRE_SCHEM_SETUP,
    POST_SCHEM_SETUP,
    PRE_RUNNING,
    RUNNING,
    SPECTATE;

    public static final Set<FightState> All = immutable(EnumSet.allOf(FightState.class));
    public static final Set<FightState> PreLeaderSetup = immutable(EnumSet.of(PRE_LEADER_SETUP));
    public static final Set<FightState> PreSchemSetup = immutable(EnumSet.of(PRE_SCHEM_SETUP));
    public static final Set<FightState> PostSchemSetup = immutable(EnumSet.of(POST_SCHEM_SETUP));
    public static final Set<FightState> PreRunning = immutable(EnumSet.of(PRE_RUNNING));
    public static final Set<FightState> Running = immutable(EnumSet.of(RUNNING));
    public static final Set<FightState> Spectate = immutable(EnumSet.of(SPECTATE));
    public static final Set<FightState> Setup = immutable(EnumSet.of(PRE_LEADER_SETUP, PRE_SCHEM_SETUP, POST_SCHEM_SETUP));
    public static final Set<FightState> Ingame = immutable(EnumSet.of(PRE_RUNNING, RUNNING));
    public static final Set<FightState> TeamFix = immutable(EnumSet.of(PRE_RUNNING, RUNNING, SPECTATE));
    public static final Set<FightState> Schem = complement(PRE_LEADER_SETUP, PRE_SCHEM_SETUP);
    public static final Set<FightState> Recording = complement(PRE_LEADER_SETUP, PRE_SCHEM_SETUP, SPECTATE);
    public static final Set<FightState> AntiRunning = complement(RUNNING);
    public static final Set<FightState> AntiIngame = complement(PRE_RUNNING, RUNNING);
    public static final Set<FightState> AntiSpectate = complement(SPECTATE);

    public static final GameStateMachine<FightState> lifecycle = new GameStateMachine<>(PRE_LEADER_SETUP);

    public static void registerStateDependent(IStateDependent<FightState> stateDependent) {
        lifecycle.registerStateDependent(stateDependent);
    }

    public static void setFightState(FightState state) {
        lifecycle.transitionTo(state);
    }

    public static FightState getFightState() {
        return lifecycle.getCurrentState();
    }

    public static Map<IStateDependent<FightState>, Boolean> getStateDependentFeatures() {
        return lifecycle.getStateDependentFeatures();
    }

    public static boolean setup() {
        return Setup.contains(getFightState());
    }

    public static boolean ingame() {
        return Ingame.contains(getFightState());
    }

    public static boolean infight() {
        return getFightState() == RUNNING;
    }

    private static Set<FightState> complement(FightState first, FightState... remaining) {
        EnumSet<FightState> excluded = EnumSet.of(first, remaining);
        return immutable(EnumSet.complementOf(excluded));
    }

    private static Set<FightState> immutable(EnumSet<FightState> states) {
        return Collections.unmodifiableSet(states);
    }
}
