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

val affected = extensions.create<AffectedExtension>("affected")

// By default a project watches its own directory, whenChanged adds to it and files.set replaces it
affected.files.add(projectDir.relativeTo(rootDir).invariantSeparatorsPath + "/")

// Reads changed-files and previous-dependency-versions from the CI directory, without changed-files everything is affected.
// Writes the reasons this project is affected and its dependency versions back for the CI scripts.
// The result is "affected", "internal" (only changes that dependents compiling against this project cannot see) or "unaffected".
tasks.register("checkAffected") {
    group = "help"
    description = "Checks whether this project has to be rebuilt because of the changes described in -PciDir"
    notCompatibleWithConfigurationCache("Inspects the project model and resolves configurations")

    // Upstream project -> whether this project bundles it (or uses it in another way than only compiling against it)
    val upstreamProjects = provider {
        val bundles = mutableMapOf<String, Boolean>()
        for (configuration in project.configurations) {
            val compileOnly = configuration.name.endsWith("compileOnly", ignoreCase = true)
            for (dependency in configuration.dependencies.withType<ProjectDependency>()) {
                bundles[dependency.path] = bundles[dependency.path] == true || !compileOnly
            }
        }
        affected.projects.get().forEach { bundles[it] = true }
        // The root project watches the files shared by all projects
        if (project.rootProject.plugins.hasPlugin("affected")) {
            bundles[project.rootProject.path] = true
        }
        bundles - project.path
    }
    dependsOn(upstreamProjects.map { upstreams -> upstreams.keys.map { "$it:checkAffected" } })

    doLast {
        val ciDir = project.ciDir ?: throw GradleException("checkAffected requires -PciDir")
        fun resultFile(target: Project) = target.layout.buildDirectory.file("affected/result").get().asFile

        // Reasons that may change what dependents compile against, and reasons that cannot
        val reasons = mutableListOf<String>()
        val internalReasons = mutableListOf<String>()
        fun matches(file: String, paths: Collection<String>) = paths.any { file == it || (it.endsWith("/") && file.startsWith(it)) }

        val changedFiles = ciDir.resolve("changed-files")
        if (changedFiles.exists()) {
            val subprojectDirs = project.subprojects.map { it.projectDir.relativeTo(project.rootDir).invariantSeparatorsPath + "/" }
            val watched = affected.files.get()
            val internal = affected.internalFiles.get()
            for (changedFile in changedFiles.readLines().filter { it.isNotBlank() }) {
                if (matches(changedFile, watched) && subprojectDirs.none { changedFile.startsWith(it) }) {
                    if (matches(changedFile, internal)) {
                        internalReasons += "$changedFile changed (internal)"
                    } else {
                        reasons += "$changedFile changed"
                    }
                }
            }
        } else {
            reasons += "no changed files known"
        }

        val previousVersionsFile = ciDir.resolve("previous-dependency-versions")
        if (previousVersionsFile.exists()) {
            val versions = project.configurations
                .filter { it.isCanBeResolved && (it.name.endsWith("Classpath") || it.name.endsWith("annotationProcessor", ignoreCase = true)) }
                .flatMap { it.incoming.resolutionResult.allComponents }
                .mapNotNull { it.id as? ModuleComponentIdentifier }
                .map { "${it.group}:${it.module}:${it.version}" }
                .toSortedSet()
            project.writeCiFile("dependency-versions", versions)

            val previousLines = previousVersionsFile.readLines()
            if (previousLines.none { it.isNotBlank() }) {
                reasons += "no previous dependency versions"
            } else {
                val previousVersions = previousLines
                    .filter { it.startsWith("${project.path} ") }
                    .map { it.substringAfter(' ') }
                    .toSet()
                (versions - previousVersions).forEach { reasons += "dependency $it added" }
                (previousVersions - versions).forEach { reasons += "dependency $it removed" }
            }
        }

        for ((upstream, bundles) in upstreamProjects.get()) {
            when (resultFile(project.project(upstream)).readText().trim()) {
                "affected" -> reasons += if (upstream == project.rootProject.path) "root project affected" else "depends on $upstream"
                "internal" -> if (bundles) internalReasons += "bundles $upstream"
            }
        }

        resultFile(project).apply {
            parentFile.mkdirs()
            writeText(if (reasons.isNotEmpty()) "affected" else if (internalReasons.isNotEmpty()) "internal" else "unaffected")
        }
        val allReasons = reasons + internalReasons
        // Projects without anything to build only pass their state on to their dependents
        project.writeCiFile("affected", if (project != project.rootProject && project.tasks.findByName("build") != null) allReasons else emptyList())
        if (allReasons.isNotEmpty()) {
            logger.quiet("${if (project == project.rootProject) "Root project" else project.path}: ${allReasons.joinToString(", ")}")
        }
    }
}
