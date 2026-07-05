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

plugins {
    `java-library`
    id("org.jetbrains.kotlin.jvm")
}

val libs = the<VersionCatalogsExtension>().named("libs")

kotlin {
    jvmToolchain(21)
}

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

tasks.compileJava {
    options.encoding = "UTF-8"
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
    val lombok = libs.findLibrary("lombok").get()
    annotationProcessor(lombok)
    compileOnly(lombok)
    testCompileOnly(lombok)
    testAnnotationProcessor(lombok)
}
