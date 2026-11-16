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

val deploy = extensions.create<DeployExtension>("deploy")

tasks.register("deployInfo") {
    group = "help"
    description = "Writes the deployed files and after deploy commands of this project to -PciDir"
    notCompatibleWithConfigurationCache("Inspects the project model")

    doLast {
        project.writeCiFile("deploy-artifacts", deploy.artifacts.get().map { (name, file) ->
            "${file.asFile.relativeTo(project.rootDir).invariantSeparatorsPath} $name"
        })
        project.writeCiFile("deploy-commands", deploy.commands.get())
    }
}
