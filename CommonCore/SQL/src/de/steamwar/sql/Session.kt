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

package de.steamwar.sql

import de.steamwar.sql.internal.useDb
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.javatime.CurrentTimestamp
import org.jetbrains.exposed.v1.javatime.timestamp
import org.jetbrains.exposed.v1.jdbc.insert
import java.sql.Timestamp
import java.time.Instant

object SessionTable: Table("Session") {
    val userId = reference("UserId", SteamwarUserTable)
    val startTime = timestamp("StartTime")
    val endTime = timestamp("EndTime").defaultExpression(CurrentTimestamp)
}

class Session {
    companion object {
        @JvmStatic
        fun insertSession(userId: Int, startTime: Timestamp) = useDb {
            SessionTable.insert {
                it[SessionTable.userId] = EntityID(userId, SteamwarUserTable)
                it[SessionTable.startTime] = startTime.toInstant()
            }
        }
    }
}