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

package de.steamwar.velocitycore.advancements;

import de.steamwar.messages.Chatter;
import de.steamwar.persistent.Storage;
import lombok.Getter;
import lombok.experimental.UtilityClass;
import net.kyori.adventure.text.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@UtilityClass
public class Advancements {

    @Getter
    static final List<Advancement> all = new ArrayList<>();

    @Getter
    private static final List<Advancement> playtime = new ArrayList<>();

    public static final Advancement ROOT = new Advancement(
            "steamwar:advancements/root",
            Optional.empty(),
            new Advancement.Display(
                    Component.text("SteamWar"),
                    Component.text("Join SteamWar for the first time!"),
                    "cactus_flower",
                    Advancement.Display.FrameType.CHALLENGE,
                    Optional.of("minecraft:gui/advancements/backgrounds/adventure"),
                    0f,
                    0f
            ),
            Advancement.HidePolicy.NEVER,
            1,
            user -> 1
    );

    static {
        Advancement previous = ROOT;
        int[] playTimes = new int[]{1, 10, 100, 500, 1000, 2500, 5000, 7500, 10000, 15000, 20000};
        for (int i = 0; i < playTimes.length; i++) {
            int neededPlayTime = playTimes[i];
            previous = new Advancement(
                    "steamwar:advancements/playtime_" + neededPlayTime + "_hour",
                    Optional.of(previous),
                    new Advancement.Display(
                            Component.text("Play " + neededPlayTime + " Hour" + (neededPlayTime > 1 ? "s" : "")),
                            Component.text("Play " + neededPlayTime + " hour" + (neededPlayTime > 1 ? "s" : "") + " on SteamWar"),
                            "clock",
                            Advancement.Display.FrameType.TASK,
                            i + 1f,
                            0f
                    ),
                    Advancement.HidePolicy.PREVIOUS_UNFINISHED,
                    Math.min(neededPlayTime, 100),
                    user -> {
                        double playtime = user.getOnlinetime();
                        playtime += Instant.now().getEpochSecond() - Storage.sessions.get(Chatter.of(user).getPlayer()).toInstant().getEpochSecond();
                        playtime /= 60d * 60d;

                        if (playtime > neededPlayTime) return Math.min(neededPlayTime, 100);
                        return (int) (playtime / (neededPlayTime / 100));
                    }
            );
            playtime.add(previous);
        }
    }
}
