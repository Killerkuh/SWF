/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2026 SteamWar.de-Serverteam
 *
 *   This program is free software: you can redistribute it and/or modify
 *   it under the terms of the GNU Affero General Public License as published by
 *   the Free Software Foundation, either version 3 of the License, or
 *   (at your option) any later version.
 */

plugins {
    steamwar.kotlin
}

dependencies {
    compileOnly(libs.paperapi)
    compileOnly(project(":KotlinCore", "default"))

    testImplementation(libs.junit)
    testImplementation(libs.hamcrest)
}
