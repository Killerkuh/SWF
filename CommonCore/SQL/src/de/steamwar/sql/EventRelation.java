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

package de.steamwar.sql;

import de.steamwar.sql.internal.Field;
import de.steamwar.sql.internal.SqlTypeMapper;
import de.steamwar.sql.internal.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.Map;
import java.util.Optional;

@AllArgsConstructor
@Getter
@Setter
public class EventRelation {

    static {
        SqlTypeMapper.ordinalEnumMapper(FightTeam.class);
        SqlTypeMapper.ordinalEnumMapper(FromType.class);
    }

    private static final Table<EventRelation> table = new Table<>(EventRelation.class);

    @Field(keys = Table.PRIMARY)
    private final int id;

    @Field
    private int fightId;

    @Field
    private FightTeam fightTeam;

    @Field
    private FromType fromType;

    @Field
    private int fromId;

    @Field
    private int fromPlace;

    public EventFight getFight() {
        return EventFight.get(fightId);
    }

    public Optional<EventFight> getFromFight() {
        if(fromType == FromType.FIGHT) {
            return Optional.of(EventFight.get(fromId));
        } else {
            return Optional.empty();
        }
    }

    public Optional<EventGroup> getFromGroup() {
        if(fromType == FromType.GROUP) {
            return EventGroup.get(fromId);
        } else {
            return Optional.empty();
        }
    }

    public Optional<Team> getAdvancingTeam() {
        if (fromType == FromType.FIGHT) {
            return getFromFight().flatMap(EventFight::getWinner);
        } else if (fromType == FromType.GROUP) {
            return getFromGroup().map(EventGroup::calculatePoints)
                    .flatMap(points -> points.entrySet().stream()
                            .max(Map.Entry.comparingByValue())
                            .map(Map.Entry::getKey));
        } else {
            return Optional.empty();
        }
    }

    public boolean apply() {
        Optional<Integer> team = getAdvancingTeam().map(Team::getTeamId);
        if(!team.isPresent())
            return false;

        EventFight fight = getFight();
        if(fightTeam == FightTeam.RED) {
            fight.update(
                    fight.getStartTime(),
                    fight.getSpielmodus(),
                    fight.getMap(),
                    team.get(),
                    fight.getTeamBlue(),
                    fight.getSpectatePort()
            );
        } else {
            fight.update(
                    fight.getStartTime(),
                    fight.getSpielmodus(),
                    fight.getMap(),
                    fight.getTeamRed(),
                    team.get(),
                    fight.getSpectatePort()
            );
        }

        return true;
    }

    public static enum FightTeam {
        RED,
        BLUE
    }

    public static enum FromType {
        FIGHT,
        GROUP
    }
}
