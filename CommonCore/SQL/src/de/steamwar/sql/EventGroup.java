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
import de.steamwar.sql.internal.SelectStatement;
import de.steamwar.sql.internal.SqlTypeMapper;
import de.steamwar.sql.internal.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@AllArgsConstructor
@Getter
@Setter
public class EventGroup {
    static {
        SqlTypeMapper.ordinalEnumMapper(EventGroupType.class);
    }

    private static final Table<EventGroup> table = new Table<>(EventGroup.class);

    private static final SelectStatement<EventGroup> get = table.select(Table.PRIMARY);
    private static final SelectStatement<EventGroup> byEvent = new SelectStatement<>(table, "SELECT * FROM EventGroup WHERE EventID = ?");

    public static List<EventGroup> get(Event eventID) {
        return byEvent.listSelect(eventID);
    }

    public static Optional<EventGroup> get(int id) {
        return Optional.ofNullable(get.select(id));
    }

    @Field(keys = Table.PRIMARY)
    private final int id;

    @Field
    private String name;

    @Field
    private EventGroupType type;

    @Field
    private int pointsPerWin;

    @Field
    private int pointsPerLoss;

    @Field
    private int pointsPerDraw;

    private Map<Team, Integer> points;

    public List<EventFight> getFights() {
        return EventFight.get(this);
    }

    public Optional<EventFight> getLastFight() {
        return EventFight.getLast(this);
    }

    public List<EventRelation> getDependents() {
        return EventRelation.getGroupRelations(this);
    }

    public Map<Team, Integer> calculatePoints() {
        if (points == null) {
            Map<Integer, Team> teams = new HashMap<>();

            for(EventFight fight : getFights()) {
                int blueTeamAdd = 0;
                int redTeamAdd = 0;

                switch (fight.getErgebnis()) {
                    case 1:
                        blueTeamAdd += pointsPerWin;
                        redTeamAdd += pointsPerLoss;
                        break;
                    case 2:
                        blueTeamAdd += pointsPerLoss;
                        redTeamAdd += pointsPerWin;
                        break;
                    case 0:
                        if (fight.getFightID() != 0) {
                            blueTeamAdd += pointsPerDraw;
                            redTeamAdd += pointsPerDraw;
                        }
                        break;
                }

                Team blueTeam = teams.computeIfAbsent(fight.getTeamBlue(), Team::get);
                Team redTeam = teams.computeIfAbsent(fight.getTeamRed(), Team::get);

                points.put(blueTeam, points.getOrDefault(blueTeam, 0) + blueTeamAdd);
                points.put(redTeam, points.getOrDefault(redTeam, 0) + redTeamAdd);
            }
        }

        return points;
    }

    public boolean needsTieBreak() {
        return calculatePoints().values().stream().sorted().limit(2).distinct().count() < 2;
    }

    public static enum EventGroupType {
        GROUP_STAGE,
        ELIMINATION_STAGE
    }
}
