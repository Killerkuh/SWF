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

    compileOnly(project(":CommonCore"))
    compileOnly(project(":CommandFramework"))

    compileOnly("de.steamwar:worldedit:1.12")

    compileOnly("org.spigotmc:spigot-api:1.19-R0.1-SNAPSHOT")
    compileOnly("io.netty:netty-all:4.1.68.Final")
    compileOnly("com.mojang:authlib:1.5.25")
    compileOnly("mysql:mysql-connector-java:5.1.49")
    compileOnly("com.viaversion:viaversion-api:4.3.1")
    compileOnly("it.unimi.dsi:fastutil:8.5.6")
    implementation("net.wesjd:anvilgui:1.7.0-SNAPSHOT")

    try {
        Class.forName("org.eclipse.openj9.criu.CRIUSupport")
    } catch (e: ClassNotFoundException) {
        compileOnly(project(":SpigotCore:CRIUDummy"))
    }
}
