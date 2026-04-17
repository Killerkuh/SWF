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

import com.sun.tools.jdeprscan.Main.call
import de.steamwar.ResponseError
import de.steamwar.plugins.SWAuthPrincipal
import de.steamwar.plugins.SWPermissionCheck
import de.steamwar.routes.ResponseSchematic
import de.steamwar.routes.ResponseSchematicType
import de.steamwar.routes.UploadSchematic
import de.steamwar.routes.nbt
import de.steamwar.routes.receiveSchematic
import de.steamwar.sql.NodeData
import de.steamwar.sql.NodeData.SchematicFormat
import de.steamwar.sql.NodeDownload
import de.steamwar.sql.SWException
import de.steamwar.sql.SchematicNode
import de.steamwar.sql.SchematicType
import dev.dewy.nbt.tags.collection.CompoundTag
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.auth.authentication
import io.ktor.server.auth.principal
import io.ktor.server.request.receive
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import java.io.BufferedInputStream
import java.io.DataInputStream
import java.util.Base64
import java.util.zip.GZIPInputStream

data class ListedSchematicNode(val name: String, val id: Int, val type: String)

fun Route.configureSchematicsV2Route() {
    route("/schematics") {
        get("/types") {
            call.respond(SchematicType.values().filter { !it.check() }
                .map { ResponseSchematicType(it.name(), it.toDB()) })
        }

        get("/list/{path...}") {
            val path = call.parameters.getAll("path")?.joinToString("/") ?: "/"

            val user = call.authentication.principal<SWAuthPrincipal>()
            if (user == null) {
                call.respond(HttpStatusCode.Unauthorized)
                return@get
            }

            val node = SchematicNode.getNodeFromPath(user.user, path)
            call.respond(SchematicNode.list(user.user, node?.id?.value).map { ListedSchematicNode(it.name, it.id.value, it.schemtype.toDB()) })
        }

        get("/download/{code}") {
            val node = call.receiveSchematic() ?: return@get

            val user = call.principal<SWAuthPrincipal>()?.user
            if(user != null && !node.accessibleByUser(user)) {
                call.respond(HttpStatusCode.Forbidden)
                SWException.log("User ${user.userName} tried to download schematic ${node.name} without permission", user.id.toString())
                return@get
            }

            val data = NodeData.getLatest(node) ?: run {
                call.respond(HttpStatusCode.InternalServerError)
                return@get
            }

            call.response.header("Content-Disposition", "attachment; filename=\"${node.name}${data.nodeFormat.fileEnding}\"")
            call.respondBytes(data.schemData(false).readAllBytes(), contentType = ContentType.Application.OctetStream, status = HttpStatusCode.OK)
        }

        post("/upload") {
            val user = call.principal<SWAuthPrincipal>()?.user
            if (user == null) {
                call.respond(HttpStatusCode.Unauthorized)
                return@post
            }

            val file = call.receive<UploadSchematic>()
            val schemName = file.name.substringBeforeLast(".")

            if (SchematicNode.invalidSchemName(arrayOf(schemName))) {
                call.respond(HttpStatusCode.BadRequest, ResponseError(
                    error = "INVALID_NAME"
                ))
                return@post
            }

            val schemType = file.name.substringAfterLast(".")

            if (schemType != "schem" && schemType != "schematic") {
                call.respond(HttpStatusCode.BadRequest, ResponseError(
                    error = "INVALID_SUFFIX"
                ))
                return@post
            }

            var node = SchematicNode.getSchematicNode(user.getId(), schemName, null as Int?)
            if (node == null) {
                node = SchematicNode.createSchematic(user.getId(), schemName, null)
            }

            try {
                val content = Base64.getDecoder().decode(file.content)

                var schem = nbt.fromStream(DataInputStream(BufferedInputStream(GZIPInputStream(content.inputStream()))))

                if (schem.size() == 1) schem = schem.first() as CompoundTag

                val version = schem.let {
                    if (it.contains("Materials"))
                        return@let SchematicFormat.MCEDIT
                    else if (it.contains("Blocks"))
                        return@let SchematicFormat.SPONGE_V3
                    else
                        return@let SchematicFormat.SPONGE_V2
                }

                if (version == SchematicFormat.SPONGE_V3) {
                    try {
                        val fawe = schem.getCompound("Metadata")
                            .getCompound("WorldEdit")
                            .getString("Version")
                            .value

                        if (fawe.equals("2.12.3-SNAPSHOT")) {
                            SWException.log("Schematic with Bugged Version Uploaded", """
                            Schematic=$schemName
                            User=${user.userName}
                            Id=${user.id}
                        """.trimIndent())
                        }
                    } catch (_: Exception) {}
                }

                NodeData.saveFromStream(node, content.inputStream(), version)

                call.respond(ResponseSchematic(node))
            } catch (e: Exception) {
                call.respond(HttpStatusCode.BadRequest, ResponseError(
                    error = e.message ?: "GENERIC", code = "UPLOAD_ERROR"
                ))
            }
        }
        route("/{id}") {
            install(SWPermissionCheck) {
                mustAuth = true
            }

            get {
                val node = call.receiveSchem() ?: return@get
                call.respond(ResponseSchematic(node))
            }

            post("/download") {
                val node = call.receiveSchem() ?: return@post

                call.respond(HttpStatusCode.OK, NodeDownload.getLink(node))
            }
        }
    }
}

suspend fun ApplicationCall.receiveSchem(): SchematicNode? {
    val schemId = parameters["id"]?.toIntOrNull()
    if (schemId == null) {
        respond(HttpStatusCode.BadRequest)
        return null
    }

    val schem = SchematicNode.getSchematicNode(schemId)
    if (schem == null) {
        respond(HttpStatusCode.NotFound)
        return null
    }

    if (!(principal<SWAuthPrincipal>()?.user?.let { schem.accessibleByUser(it) } ?: false)) {
        respond(HttpStatusCode.Forbidden)
        return null
    }

    return schem
}