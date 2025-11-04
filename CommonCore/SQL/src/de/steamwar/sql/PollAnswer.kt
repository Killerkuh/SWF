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
import org.jetbrains.exposed.v1.core.VarCharColumnType
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.dao.id.CompositeID
import org.jetbrains.exposed.v1.core.dao.id.CompositeIdTable
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.dao.CompositeEntity
import org.jetbrains.exposed.v1.dao.CompositeEntityClass

object PollAnswerTable: CompositeIdTable("PollAnswer") {
    val userId = reference("UserID", SteamwarUserTable)
    val question = varchar("Question", 150)
    val answer = integer("Answer")
}

class PollAnswer(id: EntityID<CompositeID>): CompositeEntity(id) {
    var userId by PollAnswerTable.userId
        private set
    var question by PollAnswerTable.question
        private set
    private var answerId by PollAnswerTable.answer
    var answer: Int
        get() = answerId
        set(value) = useDb {
            answerId = value
        }

    companion object: CompositeEntityClass<PollAnswer>(PollAnswerTable) {
        @JvmStatic
        var currentPoll: String? = null

        @JvmStatic
        fun get(userId: Int) = useDb {
            find { (PollAnswerTable.userId eq userId) and (PollAnswerTable.question eq currentPoll!!) }.firstOrNull()
                ?: new {
                    this.userId = EntityID(userId, SteamwarUserTable)
                    this.question = currentPoll!!
                    this.answerId = 0
                }
        }

        @JvmStatic
        fun getCurrentResults(): Map<Int, Int> = useDb {
            exec("SELECT Count(UserID) AS Times, Answer FROM PollAnswer WHERE Question = ? GROUP BY Answer ORDER BY Times ASC",
                args = listOf(VarCharColumnType() to currentPoll!!)) {
                val result = mutableMapOf<Int, Int>()
                while (it.next()) {
                    result[it.getInt("Answer")] = it.getInt("Times")
                }
                result
            } ?: emptyMap()
        }
    }

    fun hasAnswered() = answerId != 0
}