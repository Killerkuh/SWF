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

import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional
import java.util.UUID

open class FightServer : DevServer() {

    @get:Input
    @get:Optional
    var checkSchemID: Int? = 0

    @get:Input
    @get:Optional
    var prepareSchemID: Int? = 0

    @get:Input
    @get:Optional
    var replay: Int? = 0

    @get:Input
    @get:Optional
    var config: String? = null

    // Property: fightID
    @get:Input
    @get:Optional
    var eventKampfID: Int? = 0

    @get:Input
    @get:Optional
    var blueLeader: UUID? = null

    @get:Input
    @get:Optional
    var redLeader: UUID? = null

    init {
        doFirst {
            if (checkSchemID != 0) dParams.put("checkSchemID", "$checkSchemID")
            if (prepareSchemID != 0) dParams.put("prepareSchemID", "$prepareSchemID")
            if (replay != 0) dParams.put("replay", "$replay")
            if (eventKampfID != 0) dParams.put("fightID", "$eventKampfID")
            blueLeader?.let { dParams.put("blueLeader", it.toString()) }
            redLeader?.let { dParams.put("redLeader", it.toString()) }
            config?.let { dParams.put("config", it) }
        }
    }
}
