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

import org.gradle.api.artifacts.FileCollectionDependency
import org.gradle.api.artifacts.ResolvedArtifact
import org.gradle.api.artifacts.result.ResolvedArtifactResult
import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.artifacts.component.ProjectComponentIdentifier
import org.gradle.jvm.JvmLibrary
import org.gradle.language.base.artifact.SourcesArtifact
import java.util.concurrent.Callable

/*
 * Mixins (see de.steamwar.mixin.Mixin) live in mixinsrc/. They compile against the library jars and are then applied
 * to them (mixinJars), the main code compiles against the result and can use what the mixins add or make accessible.
 * At runtime the agent (Mixins.jar) applies the same mixins, it finds them through the index file in the
 * plugin jar. Types annotated with de.steamwar.mixin.ServerType go into the server class loader.
 *
 * The main code compiles against the mixin source set itself, so the IDE links the server types to their sources. That
 * also puts the mixin classes on its classpath, checkMixinUsages fails the build if the main code uses one of them.
 *
 * The mixed jars go into a local Maven repository (build/mixed-repo/ of the root project, declared in
 * settings.gradle.kts) as modules steamwar-mixed.<module>:<library>:mixed, with a sources jar if the library has one:
 * the library sources with what the mixins change (de.steamwar.MixinSources). IntelliJ only attaches sources to
 * modules from a repository, not to plain jar files. The modules are declared once a build wrote them, before that
 * the jars are plain file dependencies.
 *
 * A project with this plugin builds on all projects with this plugin it depends on, also transitively (upstream):
 * - mixinJars applies their mixins together with its own, in the same order as the agent, so the main code sees what
 *   all of them change
 * - its mixins compile against the library jars with only the upstream mixins applied (upstreamMixinJars), and
 *   against the upstream mixin source sets (server types)
 * - its main code compiles against the upstream mixin source sets too
 * A project without mixins of its own can apply this plugin to compile against the upstream changes.
 */

plugins {
    java
    id("affected")
}

// The agent jar is only used through a task dependency
the<AffectedExtension>().withProject(":Mixins")
// Projects are configured alphabetically, its shadowJar task has to exist before it is referenced below
evaluationDependsOn(":Mixins")

val mixins = extensions.create<MixinExtension>("mixins")

val agentJar = rootProject.project(":Mixins").tasks.named("shadowJar")
val toolClasspath = agentJar.get().outputs.files

val sourceSets = the<SourceSetContainer>()
val mixin = sourceSets.create("mixin") {
    java.setSrcDirs(listOf("mixinsrc/"))
    resources.setSrcDirs(emptyList<String>())
}

val mixedVersion = "mixed"
val moduleId = path.trim(':').replace(':', '_')
val mixedRepo: Directory = rootProject.layout.projectDirectory.dir("build/mixed-repo")
val mixedGroup = "steamwar-mixed.$moduleId"
val upstreamMixedGroup = "steamwar-mixed-upstream.$moduleId"
val mixedDir: Directory = mixedRepo.dir(mixedGroup.replace('.', '/'))
val upstreamMixedDir: Directory = mixedRepo.dir(upstreamMixedGroup.replace('.', '/'))
val mixedJarPattern = "*/$mixedVersion/*-$mixedVersion.jar"

/** The modules a previous build wrote into the group directory */
fun mixedModules(dir: Directory, group: String): List<String> = (dir.asFile.listFiles() ?: emptyArray())
    .filter { File(it, "$mixedVersion/${it.name}-$mixedVersion.jar").isFile }
    .map { "$group:${it.name}:$mixedVersion" }
    .sorted()

/** The poms of the modules, so Gradle (and the IDE) resolve them with their sources */
fun writePoms(dir: Directory, group: String) {
    for (library in dir.asFile.listFiles() ?: emptyArray()) {
        val versionDir = File(library, mixedVersion)
        if (!File(versionDir, "${library.name}-$mixedVersion.jar").isFile) continue
        File(versionDir, "${library.name}-$mixedVersion.pom").writeText(
            """<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0">
    <modelVersion>4.0.0</modelVersion>
    <groupId>$group</groupId>
    <artifactId>${library.name}</artifactId>
    <version>$mixedVersion</version>
</project>
""")
    }
}

/** Without the mixed modules and file dependencies */
fun Dependency.isLibraryOrProject() = this !is FileCollectionDependency && group?.startsWith("steamwar-mixed") != true
val mixinIndexDir = layout.buildDirectory.dir("mixin-index")
fun Project.mixinIndexFile() = layout.buildDirectory.file("mixin-index/steamwar-mixins/${path.trim(':').replace(':', '_')}.list")
fun Project.mixinClasses() = the<SourceSetContainer>()["mixin"].java.destinationDirectory

// Paths of all projects this one depends on, also transitively. From a copy without the file dependencies: they are
// computed from this (upstreamMixinClasses), resolving the compile classpath itself would be circular.
val upstreamPaths by lazy {
    configurations.getByName("compileClasspath").copyRecursive { it.isLibraryOrProject() }
        .incoming.resolutionResult.allComponents
        .mapNotNull { (it.id as? ProjectComponentIdentifier)?.projectPath }
        .filter { it != project.path }
        .distinct().sorted()
}

/**
 * All projects with this plugin this one depends on, also transitively. Only call it once all projects are
 * configured (at execution, or from a Callable Gradle evaluates for the task graph or the classpath).
 */
fun upstreamProjects(): List<Project> = upstreamPaths.map { rootProject.project(it) }.filter { it.plugins.hasPlugin("mixins") }

// The mixin source sets of the upstream projects, for their server types
val upstreamMixinClasses = files(Callable { upstreamProjects().map { it.the<SourceSetContainer>()["mixin"].output } })

val ownModules = mixedModules(mixedDir, mixedGroup)
val upstreamModules = mixedModules(upstreamMixedDir, upstreamMixedGroup)

project.dependencies {
    // Before the original libraries on the classpath, so javac sees the patched classes
    upstreamModules.forEach { add(mixin.compileOnlyConfigurationName, it) }
    add(mixin.compileOnlyConfigurationName, project(":Mixins"))
    add(mixin.compileOnlyConfigurationName, upstreamMixinClasses)
    if (ownModules.isEmpty()) {
        // Not built yet. Only the jars: javac would compile the sources in the sources jars.
        add("compileOnly", fileTree(mixedDir) { include(mixedJarPattern) })
    } else {
        ownModules.forEach { add("compileOnly", it) }
    }
    // Server types, as source set outputs the IDE maps them to their sources
    add("compileOnly", mixin.output)
    add("compileOnly", upstreamMixinClasses)
    // The mixed jars carry de.steamwar.mixin.Patched markers
    add("compileOnly", project(":Mixins"))
}

/** The library jars of this project and of the upstream projects, from the compile classpath of this project */
fun libraryArtifacts(): List<ResolvedArtifact> {
    val wanted = (listOf(project) + upstreamProjects()).flatMap { it.the<MixinExtension>().libraries.get() }.toSortedSet()
    val artifacts = configurations.getByName("compileClasspath").resolvedConfiguration.resolvedArtifacts
    return wanted.map { library ->
        artifacts.firstOrNull { "${it.moduleVersion.id.group}:${it.moduleVersion.id.name}" == library }
            ?: throw GradleException("[mixins] ${project.path} builds on mixins for $library, which is not on its compile classpath")
    }.distinctBy { it.file }.sortedBy { it.file.name }
}

fun libraryJars(): List<File> = libraryArtifacts().map { it.file }

/** Library jar -> its sources jar, for the libraries that have one */
val librarySources by lazy {
    libraryArtifacts().mapNotNull { artifact ->
        val result = dependencies.createArtifactResolutionQuery()
            .forComponents(artifact.id.componentIdentifier)
            .withArtifacts(JvmLibrary::class.java, SourcesArtifact::class.java)
            .execute()
        val sources = result.resolvedComponents.flatMap { it.getArtifacts(SourcesArtifact::class.java) }
            .filterIsInstance<ResolvedArtifactResult>().firstOrNull()?.file
        sources?.let { artifact.file to it }
    }
}

/** The mixin sources of this project and of the upstream projects, MixinTool copies their members */
fun mixinSourceDirs(): List<File> = (listOf(project) + upstreamProjects()).flatMap { it.the<SourceSetContainer>()["mixin"].java.srcDirs }
val sourceInputs = files(Callable { mixinSourceDirs() + librarySources.map { it.second } })

fun sourceArguments() = mixinSourceDirs().flatMap { listOf("--mixin-sources", it.absolutePath) } +
        librarySources.flatMap { (jar, sources) -> listOf("--library-sources", jar.absolutePath, sources.absolutePath) }

/** What MixinTool reads of the upstream projects: their mixin classes and indexes (built by their mixinJars) */
val upstreamInputs = files(Callable {
    upstreamProjects().flatMap { upstream ->
        listOf(upstream.the<SourceSetContainer>()["mixin"].output.classesDirs, upstream.tasks.named("mixinJars").map { upstream.layout.buildDirectory.dir("mixin-index").get() })
    }
})
val libraryInputs = files(Callable { libraryJars() })

fun upstreamArguments() = upstreamProjects().flatMap { upstream ->
    listOf("--upstream", upstream.mixinClasses().get().asFile.absolutePath, upstream.mixinIndexFile().get().asFile.absolutePath)
}

fun libraryArguments(outputDir: Directory) = libraryArtifacts().flatMap {
    val name = it.moduleVersion.id.name
    listOf(it.file.absolutePath, outputDir.file("$name/$mixedVersion/$name-$mixedVersion.jar").asFile.absolutePath)
}

val upstreamMixinJars = tasks.register<JavaExec>("upstreamMixinJars") {
    description = "Applies the mixins of the upstream projects to the library jars, the mixins of mixinsrc/ compile against the result."
    group = "mixins"

    inputs.files(upstreamInputs)
    inputs.files(libraryInputs)
    inputs.files(sourceInputs)
    outputs.dir(upstreamMixedDir)

    classpath = toolClasspath
    mainClass.set("de.steamwar.MixinTool")
    dependsOn(agentJar)

    doFirst {
        upstreamMixedDir.asFile.deleteRecursively()
    }
    argumentProviders.add(CommandLineArgumentProvider { upstreamArguments() + sourceArguments() + libraryArguments(upstreamMixedDir) })
    doLast { writePoms(upstreamMixedDir, upstreamMixedGroup) }
}

// First the upstream mixed jars, so javac sees the classes as the upstream mixins patched them. Once built they are
// modules in mixin.compileClasspath.
val upstreamMixed = files(Callable {
    if (upstreamModules.isNotEmpty() || upstreamProjects().isEmpty()) emptyList() else listOf(upstreamMixinJars.map { fileTree(upstreamMixedDir) { include(mixedJarPattern) } })
})
// Libraries of the main code (Minecraft, Paper API, netty, ...). Project dependencies are plugins: mixin code runs in
// the server class loader and cannot see them, only the upstream server types (in mixin.compileClasspath).
// Without the file dependencies: they include this source set, and their task dependencies would stay even if filtered
mixin.compileClasspath = upstreamMixed + mixin.compileClasspath + files(Callable {
    configurations.getByName("compileClasspath").copyRecursive { it.isLibraryOrProject() }
        .incoming.artifactView { componentFilter { it is ModuleComponentIdentifier } }.files
})

tasks.named<JavaCompile>(mixin.compileJavaTaskName) {
    options.encoding = "UTF-8"
    // The upstream modules are files of the repository, without a task dependency
    dependsOn(upstreamMixinJars)
}

val mixinJars = tasks.register<JavaExec>("mixinJars") {
    description = "Applies the mixins of mixinsrc/ and of the upstream projects to the library jars, the main code compiles against the result."
    group = "mixins"

    inputs.files(mixin.output.classesDirs)
    inputs.files(upstreamInputs)
    inputs.files(libraryInputs)
    inputs.files(sourceInputs)
    outputs.dir(mixedDir)
    outputs.dir(mixinIndexDir)

    classpath = toolClasspath
    mainClass.set("de.steamwar.MixinTool")
    dependsOn(agentJar, mixin.classesTaskName)

    doFirst {
        if (mixins.libraries.get().isEmpty()) logger.warn("[mixins] No library jars configured for ${project.name}, mixins { fromCatalog(...) } is missing.")
        mixedDir.asFile.deleteRecursively()
    }
    argumentProviders.add(CommandLineArgumentProvider {
        listOf("--mixins", mixin.java.destinationDirectory.get().asFile.absolutePath, mixinIndexFile().get().asFile.absolutePath) +
                upstreamArguments() + sourceArguments() + libraryArguments(mixedDir)
    })
    doLast { writePoms(mixedDir, mixedGroup) }
}

tasks.named<JavaCompile>("compileJava") {
    dependsOn(mixinJars)
}

val checkMixinUsages = tasks.register<JavaExec>("checkMixinUsages") {
    description = "Fails if the main code uses a mixin class instead of its target, mixin classes only exist in their targets."
    group = "mixins"

    val mainClasses = sourceSets["main"].output.classesDirs
    val ok = layout.buildDirectory.file("mixin-usages.ok")
    inputs.files(mainClasses)
    inputs.files(mixinJars)
    inputs.files(upstreamInputs)
    outputs.file(ok)

    classpath = toolClasspath
    mainClass.set("de.steamwar.MixinTool")
    dependsOn(agentJar)

    argumentProviders.add(CommandLineArgumentProvider {
        listOf("--check-usages") + mainClasses.files.map { it.absolutePath } +
                listOf("--indexes", mixinIndexFile().get().asFile.absolutePath) + upstreamProjects().map { it.mixinIndexFile().get().asFile.absolutePath }
    })
    doLast { ok.get().asFile.writeText("") }
}

tasks.named("classes") {
    dependsOn(checkMixinUsages)
}

// The plugin jar carries the compiled mixins and the index for the agent
sourceSets.named("main") {
    output.dir(mapOf("builtBy" to mixin.classesTaskName), mixin.java.destinationDirectory)
    output.dir(mapOf("builtBy" to mixinJars), mixinIndexDir)
}
