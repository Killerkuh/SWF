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
    steamwar.java
    kotlin("jvm")
}

kotlin {
    jvmToolchain(8)
}

sourceSets {
    main {
        java {
            srcDirs("src/")
            exclude("**/*.kt")
        }
        kotlin {
            srcDirs("src/")
            exclude("**/*.java")
        }
        resources {
            srcDirs("src/")
            exclude("**/*.java", "**/*.kt")
        }
    }
    test {
        java {
            srcDirs("testsrc/")
            exclude("**/*.kt")
        }
        kotlin {
            srcDirs("testsrc/")
            exclude("**/*.java")
        }
        resources {
            srcDirs("testsrc/")
            exclude("**/*.java", "**/*.kt")
        }
    }
}

dependencies {
    compileOnly(libs.sqlite)

    implementation("org.yaml:snakeyaml:2.2")

    api(libs.exposedCore)
    api(libs.exposedDao)
    api(libs.exposedJdbc)
    api(libs.exposedTime)
}