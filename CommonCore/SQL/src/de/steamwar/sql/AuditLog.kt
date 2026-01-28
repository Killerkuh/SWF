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

import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable
import org.jetbrains.exposed.v1.dao.IntEntity
import org.jetbrains.exposed.v1.dao.IntEntityClass
import org.jetbrains.exposed.v1.javatime.timestamp

object AuditLogTable: IntIdTable("AuditLog", "AuditLogId") {
    val time = timestamp("Time")
    val server = varchar("ServerName", 255)
    val serverType = varchar("ServerType", 255)
    val serverOwner = optReference("ServerOwner", SteamwarUserTable)
    val checkpointed = bool("Checkpointed")
    val actor = reference("Actor", SteamwarUserTable)
    val action = enumerationByName("ActionType", 255, AuditLog.Type::class)
    val actionText = text("ActionText")
    val actionArguments = text("ActionArguments")
    val duration = long("Duration")
    val errorType = text("ErrorType").nullable()
    val errorText = text("ErrorText").nullable()
    val stackTrace = text("StackTrace").nullable()
}

class AuditLog(id: EntityID<Int>): IntEntity(id) {
    companion object: IntEntityClass<AuditLog>(AuditLogTable) {
        @JvmField
        val SERVER_NAME_VELOCITY: String = "Velocity"
    }

    var time by AuditLogTable.time
    var server by AuditLogTable.server
    val serverType by AuditLogTable.serverType
    var serverOwner by AuditLogTable.serverOwner
    var actor by AuditLogTable.actor
    var checkpointed by AuditLogTable.checkpointed
    var action by AuditLogTable.action
    var actionText by AuditLogTable.actionText
    var actionArguments by AuditLogTable.actionArguments
    var duration by AuditLogTable.duration
    var errorType by AuditLogTable.errorType
    var errorText by AuditLogTable.errorText
    var stackTrace by AuditLogTable.stackTrace

    enum class Type {
        JOIN,
        LEAVE,
        COMMAND,
        SENSITIVE_COMMAND,
        CHAT,
        GUI_OPEN,
        GUI_CLOSE,
        GUI_CLICK,
    }
}