/*
 * This file is a part of the SteamWar software.
 *
 * Copyright (C) 2024  SteamWar.de-Serverteam
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

rootProject.name = "SteamWar"

include("BauSystem")
include("BauSystem:BauSystem_15")
include("BauSystem:BauSystem_18")
include("BauSystem:BauSystem_19")
include("BauSystem:BauSystem_20")
include("BauSystem:BauSystem_Linkage")
include("BauSystem:BauSystem_Main")

include("CommandFramework")

include("CommonCore")
include("CommonCore:SQL")
include("CommonCore:Linkage")
include("CommonCore:Network")

include("FightSystem")
include("FightSystem:FightSystem_8")
include("FightSystem:FightSystem_9")
include("FightSystem:FightSystem_10")
include("FightSystem:FightSystem_12")
include("FightSystem:FightSystem_14")
include("FightSystem:FightSystem_15")
include("FightSystem:FightSystem_18")
include("FightSystem:FightSystem_19")
include("FightSystem:FightSystem_20")
include("FightSystem:FightSystem_Core")
include("FightSystem:FightSystem_Standalone")

// include("KotlinCore")

include("LobbySystem")

include("MissileWars")

include("Realtime")

include("SchematicSystem")
include("SchematicSystem:SchematicSystem_8")
include("SchematicSystem:SchematicSystem_15")
include("SchematicSystem:SchematicSystem_Core")

include("SpigotCore")
include("SpigotCore:CRIUDummy")
include("SpigotCore:SpigotCore_8")
include("SpigotCore:SpigotCore_9")
include("SpigotCore:SpigotCore_10")
include("SpigotCore:SpigotCore_12")
include("SpigotCore:SpigotCore_14")
include("SpigotCore:SpigotCore_15")
include("SpigotCore:SpigotCore_18")
include("SpigotCore:SpigotCore_19")
include("SpigotCore:SpigotCore_20")
include("SpigotCore:SpigotCore_Main")

include("Teamserver")

include("TowerRun")

include("TutorialSystem")

include("VelocityCore")
include("VelocityCore:Persistent")

include("KotlinCore")
