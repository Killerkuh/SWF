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

package de.steamwar.fightsystem.fight;

import de.steamwar.gamecore.ArenaMode;
import de.steamwar.gamecore.GameConfig;
import de.steamwar.fightsystem.Config;
import de.steamwar.fightsystem.record.GlobalRecorder;
import de.steamwar.gamecore.team.TeamRegistry;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;

import java.util.Collection;
import java.util.List;

public class Fight {
    private Fight() {
    }

    @Getter
    private static final FightTeam redTeam = new FightTeam(Config.TeamRedName, Config.TeamRedColor, Config.TeamRedSpawn, Config.RedPasteRegion, Config.RedExtendRegion, Config.RedRotate, false, GameConfig.RedLeader);
    @Getter
    private static final FightTeam blueTeam = new FightTeam(Config.TeamBlueName, Config.TeamBlueColor, Config.TeamBlueSpawn, Config.BluePasteRegion, Config.BlueExtendRegion, Config.BlueRotate, true, GameConfig.BlueLeader);
    private static final TeamRegistry<FightTeam, LivingEntity> teamRegistry = new TeamRegistry<>(List.of(redTeam, blueTeam));

    public static FightTeam getPlayerTeam(LivingEntity player) {
        return teamRegistry.findTeam(player);
    }

    public static FightTeam getOpposite(FightTeam fightTeam) {
        return teamRegistry.opposite(fightTeam);
    }

    public static FightPlayer getFightPlayer(LivingEntity player) {
        if (redTeam.isPlayerInTeam(player)) {
            return redTeam.getFightPlayer(player);
        }
        if (blueTeam.isPlayerInTeam(player)) {
            return blueTeam.getFightPlayer(player);
        }
        return null;
    }

    public static boolean fighting(LivingEntity player) {
        return getPlayerTeam(player) != null;
    }

    public static Collection<FightTeam> teams() {
        return teamRegistry.getTeams();
    }

    public static boolean allTeamsReady() {
        return teamRegistry.allReady();
    }

    public static FightTeam getUnrotated() {
        return Config.blueNegZ() ? Fight.getBlueTeam() : Fight.getRedTeam();
    }

    public static void playSound(Sound sound, float volume, float pitch) {
        GlobalRecorder.getInstance().soundAtPlayer(Registry.SOUNDS.getKey(sound).getKey(), volume, pitch);
        //volume: max. 100, pitch: max. 2
        Bukkit.getServer().getOnlinePlayers().forEach(player -> player.playSound(player, sound, volume, pitch));
    }

    public static FightTeam getTeamByName(String name) {
        return teamRegistry.findById(name);
    }

    public static boolean publicOnly() {
        if (Config.OnlyPublicSchematics) {
            return true;
        }
        if (Config.GameModeConfig.Schematic.IgnorePublicOnly || ArenaMode.RankedEvent.contains(GameConfig.mode)) {
            return false;
        }
        if (redTeam.getLeader() == null || blueTeam.getLeader() == null) {
            return false;
        }
        return redTeam.isPublicsOnly() || blueTeam.isPublicsOnly();
    }
}
