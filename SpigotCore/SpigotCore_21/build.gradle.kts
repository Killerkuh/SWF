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
    steamwar.java
}

dependencies {
    compileOnly(project(":SpigotCore:SpigotCore_Main", "default"))
    compileOnly(project(":SpigotCore:SpigotCore_18", "default"))
    compileOnly(project(":SpigotCore:SpigotCore_14", "default"))
    compileOnly(project(":SpigotCore:SpigotCore_9", "default"))

    compileOnly(libs.fawe21)

    compileOnly(libs.paperapi21) {
        attributes {
            // Very Hacky, but it works
            attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 21)
        }
    }
    compileOnly(libs.nms21) {
        attributes {
            // Very Hacky, but it works
            attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 21)
        }
    }
}
