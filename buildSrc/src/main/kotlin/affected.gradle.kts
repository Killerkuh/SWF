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
tasks.register("checkAffected") {
    group = "help"
    description = "Checks whether this project has to be rebuilt because of the changes described in -PciDir"
    notCompatibleWithConfigurationCache("Inspects the project model and resolves configurations")

    val upstreamProjects = provider {
        val projectDependencies = project.configurations
            .flatMap { it.dependencies.withType<ProjectDependency>() }
            .map { it.path }
        // The root project watches the files shared by all projects
        val rootProject = listOfNotNull(project.rootProject.path.takeIf { project.rootProject.plugins.hasPlugin("affected") })
        (projectDependencies + affected.projects.get() + rootProject).toSet() - project.path
    }
    dependsOn(upstreamProjects.map { paths -> paths.map { "$it:checkAffected" } })

    doLast {
        val ciDir = project.ciDir ?: throw GradleException("checkAffected requires -PciDir")
        fun resultFile(target: Project) = target.layout.buildDirectory.file("affected/result").get().asFile

        val reasons = mutableListOf<String>()

        val changedFiles = ciDir.resolve("changed-files")
        if (changedFiles.exists()) {
            val subprojectDirs = project.subprojects.map { it.projectDir.relativeTo(project.rootDir).invariantSeparatorsPath + "/" }
            val watched = affected.files.get()
            for (changedFile in changedFiles.readLines().filter { it.isNotBlank() }) {
                if (watched.any { changedFile == it || (it.endsWith("/") && changedFile.startsWith(it)) } && subprojectDirs.none { changedFile.startsWith(it) }) {
                    reasons += "$changedFile changed"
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

        for (upstream in upstreamProjects.get()) {
            if (resultFile(project.project(upstream)).readText().trim() == "affected") {
                reasons += if (upstream == project.rootProject.path) "root project affected" else "depends on $upstream"
            }
        }

        resultFile(project).apply {
            parentFile.mkdirs()
            writeText(if (reasons.isEmpty()) "unaffected" else "affected")
        }
        // Projects without anything to build only pass their state on to their dependents
        project.writeCiFile("affected", if (project != project.rootProject && project.tasks.findByName("build") != null) reasons else emptyList())
        if (reasons.isNotEmpty()) {
            logger.quiet("${if (project == project.rootProject) "Root project" else project.path}: ${reasons.joinToString(", ")}")
        }
    }
}
