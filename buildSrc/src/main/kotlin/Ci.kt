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

import org.gradle.api.Project
import java.io.File

/**
 * Directory for exchanging files with the CI scripts, set with -PciDir
 */
val Project.ciDir: File?
    get() = findProperty("ciDir")?.let { rootProject.file(it) }

/**
 * Writes the lines prefixed with the project path to the CI directory, where the CI scripts collect them from all projects.
 * Removes the file if there are no lines.
 */
fun Project.writeCiFile(kind: String, lines: Collection<String>) {
    val name = if (this == rootProject) "root" else path.removePrefix(":").replace(':', '.')
    val file = ciDir?.resolve("projects/$kind/$name") ?: return
    if (lines.isEmpty()) {
        file.delete()
    } else {
        file.parentFile.mkdirs()
        file.writeText(lines.joinToString("") { "$path $it\n" })
    }
}
