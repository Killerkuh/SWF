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
import de.steamwar.sql.internal.Statement;
import de.steamwar.sql.internal.Table;
import lombok.AllArgsConstructor;

import java.sql.Timestamp;

@AllArgsConstructor
public class Session {

    private static final Table<Session> table = new Table<>(Session.class);
    private static final Statement insert = table.insert(Table.PRIMARY);

    public static void insertSession(int userID, Timestamp startTime){
        insert.update(userID, startTime);
    }

    @Field(keys = {Table.PRIMARY})
    private int userId;
    @Field(keys = {Table.PRIMARY})
    private Timestamp startTime;
    @Field(def = "CURRENT_TIMESTAMP")
    private Timestamp endTime;
}
