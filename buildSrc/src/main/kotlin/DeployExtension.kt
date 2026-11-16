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
import org.gradle.api.file.RegularFile
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.tasks.TaskProvider
import org.gradle.api.tasks.bundling.AbstractArchiveTask
import javax.inject.Inject

abstract class DeployExtension {

    @get:Inject
    abstract val project: Project

    /**
     * Deployed file name -> build output, the CI deploys every file whose content changed.
     * The producing task has to run as part of the build task.
     */
    abstract val artifacts: MapProperty<String, RegularFile>

    /**
     * Shell commands run in the deploy directory on the deploy server after one of the artifacts changed,
     * only for deployments of main
     */
    abstract val commands: ListProperty<String>

    fun artifact(task: TaskProvider<out AbstractArchiveTask>, name: String = "${project.name}.jar") {
        artifacts.put(name, task.flatMap { it.archiveFile })
    }

    fun afterDeploy(command: String) {
        commands.add(command)
    }
}
