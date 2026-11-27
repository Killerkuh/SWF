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

plugins {
    java
    id("affected")
}

// The AccessWidener jar is only used through a task dependency
the<AffectedExtension>().withProject(":AccessWidener")

val widener = extensions.create<WidenerExtension>("widener")

widener.accessWidenerFiles.setFrom(
    fileTree("src/") { include("**/*.accesswidener") }
)

val accessWidenerJar = rootProject.project(":AccessWidener").tasks.named("shadowJar")
val jarWidenerClasspath = accessWidenerJar.get().outputs.files

val allWidenedJars = objects.fileCollection()

project.gradle.projectsEvaluated {
    if (widener.inputJars.isEmpty) {
        logger.warn("[widener] No input JARs configured for ${project.name} — widenedJar tasks will not be registered.")
        return@projectsEvaluated
    }

    widener.inputJars.forEachIndexed { index, inputJar ->
        val taskName = if (index == 0) "widenedJar" else "widenedJar$index"
        val outputFile = layout.buildDirectory
            .file("widened/${inputJar.nameWithoutExtension}-widened.jar")

        val task = tasks.register<JavaExec>(taskName) {
            description = "Produces a widened copy of ${inputJar.name} for compile-time use."
            group = "widener"

            inputs.file(inputJar)
            inputs.files(widener.accessWidenerFiles)
            outputs.file(outputFile)

            classpath = jarWidenerClasspath
            mainClass.set("de.steamwar.Main")

            dependsOn(accessWidenerJar)

            doFirst {
                args = buildList {
                    add(inputJar.absolutePath)
                    add(outputFile.get().asFile.absolutePath)
                    addAll(widener.accessWidenerFiles.map { it.absolutePath })
                }
            }
        }

        allWidenedJars.from(task)
    }
}

/*
 * Mixins (see de.steamwar.mixin.Mixin) live in mixinsrc/. They compile against the widened jars and are then applied
 * to them (mixinJars), the main code compiles against the result and can use what the mixins add. At runtime the agent
 * applies the same mixins, it finds them through the index file in the plugin jar.
 */
val sourceSets = the<SourceSetContainer>()
val mixin = sourceSets.create("mixin") {
    java.setSrcDirs(listOf("mixinsrc/"))
    resources.setSrcDirs(emptyList<String>())
}

project.dependencies {
    add(mixin.compileOnlyConfigurationName, project(":AccessWidener"))
    add(mixin.compileOnlyConfigurationName, project.fileTree("build/widened"))
    add("compileOnly", project.fileTree("build/mixed"))
    // The mixed jars carry de.steamwar.mixin.Patched markers
    add("compileOnly", project(":AccessWidener"))
}

// Libraries of the main code (Paper API, netty, ...) to resolve Minecraft signatures. Project dependencies are
// plugins: mixin code runs in the server class loader and cannot see them.
mixin.compileClasspath += files(configurations.named("compileClasspath").map { classpath ->
    classpath.incoming.artifactView { componentFilter { it is ModuleComponentIdentifier } }.files
})

tasks.named<JavaCompile>(mixin.compileJavaTaskName) {
    options.encoding = "UTF-8"
    dependsOn(allWidenedJars)
}

val mixedDir = layout.buildDirectory.dir("mixed")
val mixinIndexDir = layout.buildDirectory.dir("mixin-index")
val mixinIndexFile = mixinIndexDir.map { it.file("steamwar-mixins/${project.path.trim(':').replace(':', '_')}.list") }

val mixinJars = tasks.register<JavaExec>("mixinJars") {
    description = "Applies the mixins of mixinsrc/ to the widened jars, the main code compiles against the result."
    group = "widener"

    val mixinClasses = mixin.java.destinationDirectory
    inputs.files(allWidenedJars)
    inputs.files(mixin.output.classesDirs)
    outputs.dir(mixedDir)
    outputs.dir(mixinIndexDir)

    classpath = jarWidenerClasspath
    mainClass.set("de.steamwar.mixin.MixinTool")
    dependsOn(accessWidenerJar, mixin.classesTaskName)

    doFirst {
        mixedDir.get().asFile.deleteRecursively()
    }
    argumentProviders.add(CommandLineArgumentProvider {
        buildList {
            add(mixinClasses.get().asFile.absolutePath)
            add(mixinIndexFile.get().asFile.absolutePath)
            allWidenedJars.files.sortedBy { it.name }.forEach {
                add(it.absolutePath)
                add(mixedDir.get().file(it.name.removeSuffix("-widened.jar") + "-mixed.jar").asFile.absolutePath)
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
