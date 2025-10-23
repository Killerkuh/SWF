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
import de.steamwar.sql.internal.Statement;
import de.steamwar.sql.internal.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@AllArgsConstructor
public class FightPlayer {

    private static final Table<FightPlayer> table = new Table<>(FightPlayer.class);
    private static final Statement create = table.insertAll();
    private static final SelectStatement<FightPlayer> batchGet = new SelectStatement<>(table, "SELECT * FROM FightPlayer WHERE FightID IN ?");

    @Getter
    @Field(keys = {Table.PRIMARY})
    private final int fightID;
    @Getter
    @Field(keys = {Table.PRIMARY})
    private final int userID;
    @Getter
    @Field
    private final int team;
    @Field
    private final String kit;
    @Field
    private final int kills;
    @Field
    private final boolean isOut;

    public static void create(int fightID, int userID, boolean blue, String kit, int kills, boolean isOut) {
        create.update(fightID, userID, blue ? 1 : 2, kit, kills, isOut);
    }

    public static List<FightPlayer> batchGet(Stream<Integer> fightIds) {
        try (SelectStatement<FightPlayer> batch = new SelectStatement<>(table, "SELECT * FROM FightPlayer WHERE FightID IN (" + fightIds.map(Object::toString).collect(Collectors.joining(", ")) + ")")) {
            return batch.listSelect();
        }
    }
}
