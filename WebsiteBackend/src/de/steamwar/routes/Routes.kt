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

package de.steamwar.routes

import de.steamwar.routes.v2.configureAuthV2
import de.steamwar.routes.v2.configureGameModeRoutes
import de.steamwar.routes.v2.configureSchematicsV2Route
import de.steamwar.routes.v2.configureSteamWarRoute
import de.steamwar.routes.v2.configureTeamRoutes
import de.steamwar.routes.v2.configureUsersRouteV2
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.routing.*

fun Application.configureRoutes() {
    routing {
        authenticate("sw-session", optional = true) {
            configureEventsRoute()
            configureDataRoutes()
            configureUserPerms()
            configureStats()
            configurePage()
            configureSchematic()
            configureAuth()
            configureAuditLog()
            route("/v2") {
                configureAuditLog()
                configurePage()
                configureEventsRoute()
                configureAuthV2()
                configureTeamRoutes()
                configureSteamWarRoute()
                configureUsersRouteV2()
                configureSchematicsV2Route()
                configureGameModeRoutes()
            }
        }
    }
}