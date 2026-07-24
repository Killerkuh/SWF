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

package de.steamwar.fightsystem.winconditions;

import de.steamwar.fightsystem.FightSystem;
import de.steamwar.fightsystem.fight.Fight;
import de.steamwar.fightsystem.fight.FightTeam;
import de.steamwar.fightsystem.states.FightState;
import de.steamwar.gamecore.state.StateDependentCountdown;
import de.steamwar.gamecore.countdown.Countdown;
import de.steamwar.gamecore.wincondition.GameResult;
import lombok.Getter;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

public abstract class Wincondition implements de.steamwar.gamecore.wincondition.WinCondition<FightTeam> {

    @Getter
    protected static WinconditionBasePercent percentWincondition = null;
    protected static StateDependentCountdown<FightState> timeOverCountdown = null;
    @Getter
    protected static final List<PrintableWincondition> printableWinconditions = new ArrayList<>();

    private final String windescription;

    protected Wincondition(String windescription) {
        this.windescription = windescription;
    }

    @Override
    public String id() {
        return windescription;
    }

    public static Countdown getTimeOverCountdown() {
        if (timeOverCountdown == null) return null;
        return timeOverCountdown.getCountdown();
    }

    protected void win(FightTeam team, String subtitle, Object... params) {
        FightSystem.setSpectateState(team, windescription, subtitle, params);
    }

    protected FightTeam isTarget(Entity player) {
        if (!(player instanceof LivingEntity)) return null;

        return Fight.getPlayerTeam((LivingEntity) player);
    }

    protected void comparisonWin(ToDoubleFunction<FightTeam> evaluate, String winMessage, String tieMessage) {
        GameResult<FightTeam> result = de.steamwar.gamecore.wincondition.WinConditions.winnerByScore(Fight.teams(), evaluate);
        if (result instanceof GameResult.Winner<FightTeam> winner) {
            FightTeam team = winner.getWinner();
            win(team, winMessage, team.getColoredName());
        } else {
            win(null, tieMessage);
        }
    }
}
