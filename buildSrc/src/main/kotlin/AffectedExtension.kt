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

import org.gradle.api.provider.SetProperty

abstract class AffectedExtension {

    /**
     * Paths relative to the root directory whose changes affect this project, a trailing / matches everything
     * below a directory. Defaults to the project directory, files of subprojects never affect this project.
     */
    abstract val files: SetProperty<String>

    /**
     * Watched paths whose changes cannot change what other projects compile against, in the same format as [files].
     * They rebuild this project and the projects bundling it, but not the projects only compiling against it.
     */
    abstract val internalFiles: SetProperty<String>

    /**
     * Projects whose changes affect this project in addition to its project dependencies
     */
    abstract val projects: SetProperty<String>

    fun whenChanged(vararg paths: String) {
        files.addAll(*paths)
    }

    fun internal(vararg paths: String) {
        internalFiles.addAll(*paths)
    }

    fun withProject(vararg paths: String) {
        projects.addAll(*paths)
    }
}
