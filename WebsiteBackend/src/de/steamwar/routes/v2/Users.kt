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

package de.steamwar.routes.v2

import de.steamwar.ResponseError
import de.steamwar.data.getCachedSkin
import de.steamwar.plugins.SWAuthPrincipal
import de.steamwar.plugins.SWPermissionCheck
import de.steamwar.routes.ResponseTeam
import de.steamwar.routes.ResponseUser
import de.steamwar.routes.ResponseUserList
import de.steamwar.routes.UserStats
import de.steamwar.routes.addUserFilter
import de.steamwar.routes.catchException
import de.steamwar.sql.Punishment
import de.steamwar.sql.SteamwarUser
import de.steamwar.sql.SteamwarUserTable
import de.steamwar.sql.Team
import de.steamwar.sql.UserPerm
import de.steamwar.sql.internal.useDb
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.auth.principal
import io.ktor.server.request.receive
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondFile
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.jdbc.selectAll
import java.sql.Timestamp
import java.time.Instant
import java.util.UUID

@Serializable
data class ResponsePunishment(
    val id: Int,
    val type: Punishment.PunishmentType,
    val reason: String,
    val issuer: ResponseUser,
    val startTime: Long,
    val endTime: Long,
    val perma: Boolean,
    val active: Boolean
) {
    constructor(punishment: Punishment) : this(
        punishment.id.value,
        punishment.type,
        punishment.reason,
        ResponseUser(SteamwarUser.byId(punishment.punisher)!!),
        punishment.startTime.toInstant().toEpochMilli(),
        punishment.endTime.toInstant().toEpochMilli(),
        punishment.perma,
        punishment.isCurrent()
    )
}

@Serializable
data class CreatePunishment(
    val type: Punishment.PunishmentType,
    val reason: String,
    val perma: Boolean,
    val endTime: Long
)

fun Route.configureUsersRouteV2() {
    get("/users/{user}/skin") {
        val user = call.receiveUser()
        if (user == null) {
            call.respond(HttpStatusCode.BadRequest, ResponseError("Invalid user"))
            return@get
        }

        val skin = getCachedSkin(user.uuid.toString())
        call.response.header("X-Cache", if (skin.second) "HIT" else "MISS")
        call.response.header("Cache-Control", "public, max-age=604800")
        call.respondFile(skin.first)
    }
    get("/users/{user}/stats") {
        val user = call.receiveUser()
        if (user == null) {
            call.respond(HttpStatusCode.BadRequest, ResponseError("Invalid user"))
            return@get
        }

        val authUser = call.principal<SWAuthPrincipal>()

        if (authUser == null || !(authUser.user.id == user.id || authUser.user.hasPerm(UserPerm.MODERATION))) {
            call.respond(HttpStatusCode.Forbidden)
            return@get
        }

        call.respond(UserStats(user))
    }
    route("/users") {
        install(SWPermissionCheck) {
            permission = UserPerm.MODERATION
        }
        get {
            val name = call.request.queryParameters["name"]
            val uuid = call.request.queryParameters["uuid"]?.let { catchException { UUID.fromString(it) } }
            val team = call.request.queryParameters.getAll("team")?.map { it.toInt() }?.toSet()

            val limit = call.request.queryParameters["limit"]?.toIntOrNull() ?: 100
            val page = call.request.queryParameters["page"]?.toIntOrNull() ?: 0

            val includePerms = call.request.queryParameters["includePerms"]?.toBoolean() ?: false
            val includeId = call.request.queryParameters["includeId"]?.toBoolean() ?: false

            call.respond(
                useDb {
                    ResponseUserList(
                        SteamwarUserTable.selectAll().addUserFilter(name, uuid, team).limit(limit)
                            .offset((page * limit).toLong())
                            .map { ResponseUser(it, includeId, includePerms) },
                        SteamwarUserTable.selectAll().addUserFilter(name, uuid, team).count()
                    )
                }
            )
        }

        route("/{user}") {
            get {
                @Serializable
                data class UserResponse(val user: ResponseUser, val team: ResponseTeam)

                val user = call.receiveUser()
                if (user == null) {
                    call.respond(HttpStatusCode.NotFound)
                    return@get
                }

                call.respond(
                    useDb {
                        UserResponse(ResponseUser(user), ResponseTeam(Team.byId(user.team)))
                    }
                )
            }

            put("/prefix/{prefix}") {
                val user = call.receiveUser()
                if (user == null) {
                    call.respond(HttpStatusCode.BadRequest, ResponseError("Invalid user"))
                    return@put
                }

                val prefix = call.parameters["prefix"]?.let { name -> UserPerm.entries.find { it.name == name } }
                if (prefix == null) {
                    call.respond(HttpStatusCode.BadRequest, ResponseError("Invalid prefix"))
                    return@put
                }

                user.perms().filter { it.name.startsWith("PREFIX_") }.forEach {
                    UserPerm.removePerm(user, it)
                }

                if (prefix != UserPerm.PREFIX_NONE) {
                    UserPerm.addPerm(user, prefix)
                }
                call.respond(HttpStatusCode.Accepted)
            }

            route("/perms") {
                get {
                    val user = call.receiveUser()
                    if (user == null) {
                        call.respond(HttpStatusCode.BadRequest, ResponseError("Invalid user"))
                        return@get
                    }

                    call.respond(user.perms())
                }
                route("/{perm}") {
                    put {
                        val user = call.receiveUser()
                        if (user == null) {
                            call.respond(HttpStatusCode.BadRequest, ResponseError("Invalid user"))
                            return@put
                        }

                        val perm = call.parameters["perm"]?.let { name -> UserPerm.entries.find { it.name == name } }
                        if (perm == null) {
                            call.respond(HttpStatusCode.BadRequest, ResponseError("Invalid perm"))
                            return@put
                        }

                        UserPerm.addPerm(user, perm)
                        call.respond(HttpStatusCode.Accepted)
                    }
                    delete {
                        val user = call.receiveUser()
                        if (user == null) {
                            call.respond(HttpStatusCode.BadRequest, ResponseError("Invalid user"))
                            return@delete
                        }

                        val perm = call.parameters["perm"]?.let { name -> UserPerm.entries.find { it.name == name } }
                        if (perm == null) {
                            call.respond(HttpStatusCode.BadRequest, ResponseError("Invalid perm"))
                            return@delete
                        }

                        UserPerm.removePerm(user, perm)
                        call.respond(HttpStatusCode.Accepted)
                    }
                }
            }
        }

        route("/punishments") {
            get {
                val user = call.receiveUser()
                if (user == null) {
                    call.respond(HttpStatusCode.BadRequest, ResponseError("Invalid user"))
                    return@get
                }

                val punishments = user.punishments.toList()

                call.respond(punishments.map { ResponsePunishment(it.second) })
            }
            post {
                val user = call.receiveUser()
                if (user == null) {
                    call.respond(HttpStatusCode.BadRequest, ResponseError("Invalid user"))
                    return@post
                }

                val punishment = call.receive<CreatePunishment>()
                val punisher = call.principal<SWAuthPrincipal>()?.user ?: return@post

                user.punish(punishment.type, Timestamp.from(Instant.ofEpochMilli(punishment.endTime)), punishment.reason, punisher.getId(), punishment.perma)

                call.respond(HttpStatusCode.Accepted)
            }
        }
    }
}

fun ApplicationCall.receiveUser(): SteamwarUser? {
    val userString = parameters["user"] ?: return null

    if (userString == "me") {
        return principal<SWAuthPrincipal>()?.user
    }

    userString.toIntOrNull()?.let { return SteamwarUser.byId(it) }
    userString.let { catchException { UUID.fromString(it) } }?.let { return SteamwarUser.get(it) }
    return null
}