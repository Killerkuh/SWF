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
    id("base")
    id("application")

    id("com.github.johnrengelman.shadow")
}

group = "de.steamwar"
version = ""

tasks.build {
    finalizedBy(tasks.shadowJar)
}

tasks.compileJava {
    options.encoding = "UTF-8"
}

java {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
}

sourceSets {
    main {
        java {
            srcDirs("src/")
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

    compileOnly(project(":SpigotCore:SpigotCore_Main"))
    compileOnly(project(":SpigotCore:SpigotCore_8"))
    compileOnly(project(":SpigotCore:SpigotCore_9"))
    compileOnly(project(":SpigotCore:SpigotCore_10"))
    compileOnly(project(":SpigotCore:SpigotCore_12"))
    compileOnly(project(":SpigotCore:SpigotCore_14"))
    compileOnly(project(":SpigotCore:SpigotCore_15"))
    compileOnly(project(":SpigotCore:SpigotCore_18"))
    compileOnly(project(":SpigotCore:SpigotCore_19"))
    compileOnly(project(":SpigotCore:SpigotCore_20"))

    implementation(project(":CommonCore"))
    implementation(project(":CommandFramework"))
}
