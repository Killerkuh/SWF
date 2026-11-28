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

import org.gradle.api.artifacts.component.ModuleComponentIdentifier

/*
 * Mixins (see de.steamwar.mixin.Mixin) live in mixinsrc/. They compile against the library jars and are then applied
 * to them (mixinJars), the main code compiles against the result and can use what the mixins add or make accessible.
 * At runtime the agent (Mixins.jar) applies the same mixins, it finds them through the index file in the
 * plugin jar. Types annotated with de.steamwar.mixin.ServerType go into the server class loader, the main code
 * compiles against them (build/mixed/server-types.jar).
 */

plugins {
    java
    id("affected")
}

// The agent jar is only used through a task dependency
the<AffectedExtension>().withProject(":Mixins")
// What mixins add only exists in the mixed jars of this project, projects compiling against it cannot see it
the<AffectedExtension>().internal(projectDir.relativeTo(rootDir).invariantSeparatorsPath + "/mixinsrc/")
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

project.dependencies {
    add(mixin.compileOnlyConfigurationName, project(":Mixins"))
    // Before the original libraries on the classpath, so javac sees the patched classes
    add("compileOnly", project.fileTree("build/mixed"))
    // The mixed jars carry de.steamwar.mixin.Patched markers
    add("compileOnly", project(":Mixins"))
}

// Libraries of the main code (Minecraft, Paper API, netty, ...). Project dependencies are plugins: mixin code runs in
// the server class loader and cannot see them.
mixin.compileClasspath += files(configurations.named("compileClasspath").map { classpath ->
    classpath.incoming.artifactView { componentFilter { it is ModuleComponentIdentifier } }.files
})

tasks.named<JavaCompile>(mixin.compileJavaTaskName) {
    options.encoding = "UTF-8"
}

val mixedDir = layout.buildDirectory.dir("mixed")
val mixinIndexDir = layout.buildDirectory.dir("mixin-index")
val mixinIndexFile = mixinIndexDir.map { it.file("steamwar-mixins/${project.path.trim(':').replace(':', '_')}.list") }

val mixinJars = tasks.register<JavaExec>("mixinJars") {
    description = "Applies the mixins of mixinsrc/ to the library jars, the main code compiles against the result."
    group = "mixins"

    val mixinClasses = mixin.java.destinationDirectory
    inputs.files(mixins.inputJars)
    inputs.files(mixin.output.classesDirs)
    outputs.dir(mixedDir)
    outputs.dir(mixinIndexDir)

    classpath = toolClasspath
    mainClass.set("de.steamwar.MixinTool")
    dependsOn(agentJar, mixin.classesTaskName)

    doFirst {
        if (mixins.inputJars.isEmpty) logger.warn("[mixins] No library jars configured for ${project.name}, mixins { fromCatalog(...) } is missing.")
        mixedDir.get().asFile.deleteRecursively()
    }
    argumentProviders.add(CommandLineArgumentProvider {
        buildList {
            add(mixinClasses.get().asFile.absolutePath)
            add(mixinIndexFile.get().asFile.absolutePath)
            // @ServerTypes, the main code compiles against them like against the mixed jars
            add(mixedDir.get().file("server-types.jar").asFile.absolutePath)
            mixins.inputJars.files.sortedBy { it.name }.forEach {
                add(it.absolutePath)
                add(mixedDir.get().file("${it.nameWithoutExtension}-mixed.jar").asFile.absolutePath)
            }
        }
    })
}

tasks.named("compileJava") {
    dependsOn(mixinJars)
}

// The plugin jar carries the compiled mixins and the index for the agent
sourceSets.named("main") {
    output.dir(mapOf("builtBy" to mixin.classesTaskName), mixin.java.destinationDirectory)
    output.dir(mapOf("builtBy" to mixinJars), mixinIndexDir)
}
