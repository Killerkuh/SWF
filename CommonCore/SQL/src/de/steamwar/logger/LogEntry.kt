/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2026 SteamWar.de-Serverteam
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

package de.steamwar.logger

import de.steamwar.sql.AuditLog
import de.steamwar.sql.AuditLogTable
import de.steamwar.sql.SQLWrapper
import de.steamwar.sql.SteamwarUser
import de.steamwar.sql.internal.useDb
import org.jetbrains.exposed.v1.jdbc.insertIgnore

class LogEntry(val type: AuditLog.Type, val user: SteamwarUser) {
    private val start = System.currentTimeMillis()

    var text: String = ""
    var arguments: String = ""

    private var exceptionType: String? = null
    private var exceptionText: String? = null
    private var exceptionStacktrace: String? = null

    private var owner: SteamwarUser? = null

    fun addException(e: Throwable) {
        exceptionType = e.javaClass.name
        exceptionText = e.message
        exceptionStacktrace = e.stackTraceToString()
    }

    fun addServerOwner(owner: SteamwarUser) {
        this.owner = owner
    }

    fun finish() {
        val end = System.currentTimeMillis()
        val info = SQLWrapper.impl.serverInfo
        useDb {
            AuditLogTable.insertIgnore {
                it[this.action] = type
                it[this.actor] = user.getId()
                it[this.actionText] = text
                it[this.actionArguments] = arguments
                it[this.duration] = end - start
                it[this.errorType] = exceptionType
                it[this.errorText] = exceptionText
                it[this.stackTrace] = exceptionStacktrace
                it[this.server] = info.name
                it[this.checkpointed] = info.checkpointed
                it[this.duration] = end - start
                it[this.serverOwner] = owner?.getId()
            }
        }
    }
}