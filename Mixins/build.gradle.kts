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

plugins {
    `java-library`
    alias(libs.plugins.shadow)
    deploy
}

deploy {
    artifact(tasks.shadowJar)
}

java {
    // The agent runs on the Java 21 servers, plugins compile their mixins against the annotations
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

dependencies {
    implementation("org.ow2.asm:asm:9.8")
    implementation("org.ow2.asm:asm-tree:9.8")
    implementation("org.ow2.asm:asm-commons:9.8")

    testImplementation(libs.junit)
}

tasks.shadowJar {
    manifest {
        attributes(
            "Manifest-Version" to "1.0",
            "Build-Jdk-Spec" to "21",
            "Main-Class" to "de.steamwar.MixinTool",
            "Premain-Class" to "de.steamwar.MixinAgent",
            "Can-Retransform-Classes" to "true",
            "Can-Redefine-Classes" to "true",
        )
    }
}

tasks.build {
    dependsOn(tasks.shadowJar)
}

tasks.test {
    // The agent opens URLClassLoader.addURL through Instrumentation, the tests run without it
    jvmArgs("--add-opens", "java.base/java.net=ALL-UNNAMED")
}
