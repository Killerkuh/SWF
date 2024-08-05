/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2024  SteamWar.de-Serverteam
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
    id("java")
    id("base")
}

group = "de.steamwar"
version = ""

tasks.compileJava {
    options.encoding = "UTF-8"
    options.isWarnings = false
    options.compilerArgs.add("-AprojectDir=$projectDir")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

sourceSets {
    main {
        java {
            srcDirs("src/", "build/generated/sources/annotationProcessor/java/main/")
        }
        resources {
            srcDirs("src/")
            exclude("**/*.java", "**/*.kt")
        }
    }
}

dependencies {
    compileOnly("org.projectlombok:lombok:1.18.32")
    annotationProcessor("org.projectlombok:lombok:1.18.32")

    implementation(project(":BauSystem:BauSystem_Linkage"))
    annotationProcessor(project(":BauSystem:BauSystem_Linkage"))
    compileOnly(project(":SpigotCore"))
    annotationProcessor(project(":SpigotCore"))

    compileOnly("de.steamwar:spigot:1.20")
    compileOnly("de.steamwar:fastasyncworldedit:1.18")
    compileOnly("de.steamwar:axiompaper:RELEASE")

    implementation("org.luaj:luaj-jse:3.0.1")
    implementation(files("$projectDir/../libs/YAPION-SNAPSHOT.jar"))
    compileOnly("org.spigotmc:spigot-api:1.20-R0.1-SNAPSHOT")
    compileOnly("com.mojang:authlib:1.5.25")
    compileOnly("io.netty:netty-all:4.1.68.Final")
}
