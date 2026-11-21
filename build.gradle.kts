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

import java.util.concurrent.TimeUnit

plugins {
    base
    affected
}

// Files shared by all projects, every project is affected when the root project is
affected {
    files.set(
        listOf(
            "build.gradle.kts",
            "settings.gradle.kts",
            "gradle.properties",
            "gradlew",
            "gradlew.bat",
            "gradle/",
            "buildSrc/",
            ".gitea/workflows/",
            ".gitea/actions/",
            ".gitea/scripts/",
        )
    )
}

allprojects {
    group = "de.steamwar"
    version = ""

    // Byte identical archives for identical inputs, so CI only deploys jars whose content changed
    tasks.withType<AbstractArchiveTask>().configureEach {
        isPreserveFileTimestamps = false
        isReproducibleFileOrder = true
    }

    // CI checks RELEASE and SNAPSHOT dependencies for updates, all other dependencies stay cached
    if (providers.gradleProperty("refreshDynamicVersions").isPresent) {
        // de.steamwar artifacts are republished under the fixed version RELEASE
        dependencies.components.all {
            if (id.version == "RELEASE") {
                isChanging = true
            }
        }
        configurations.configureEach {
            resolutionStrategy {
                cacheDynamicVersionsFor(0, TimeUnit.SECONDS)
                cacheChangingModulesFor(0, TimeUnit.SECONDS)
            }
        }
    }
}

subprojects {
    apply(plugin = "affected")
}

tasks.register("0_ClearAllGradle") {
    group = "run"
    description = "Clears the gradle build caches"

    doLast {
        File("~/.gradle/").deleteRecursively()
    }
}

tasks.register("1_ClearGradleBuilds") {
    group = "run"
    description = "Clears the gradle build caches"

    doLast {
        File("~/.gradle/build-cache-1/").deleteRecursively()
    }
}

tasks.register("2_ClearAllGradleDependencies") {
    group = "run"
    description = "Clears the dependencies in the .gradle folder"

    doLast {
        File("~/.gradle/modules-2/files-2.1/").deleteRecursively()
    }
}

tasks.register("2_ClearSWGradleDependencies") {
    group = "run"
    description = "Clears the dependencies in the .gradle folder"

    doLast {
        File("~/.gradle/modules-2/files-2.1/de.steamwar/").deleteRecursively()
    }
}
