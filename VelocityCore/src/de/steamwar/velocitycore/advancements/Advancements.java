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
import de.steamwar.sql.CheckedSchematic;
import de.steamwar.sql.EventFight;
import de.steamwar.sql.FightPlayer;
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
                    3f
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
                            3f
                    ),
                    Advancement.HidePolicy.PREVIOUS_UNFINISHED,
                    Math.min(neededPlayTime, 100),
                    user -> {
                        double playtime = user.getOnlinetime();
                        playtime += Instant.now().getEpochSecond() - Storage.sessions.get(Chatter.of(user).getPlayer()).toInstant().getEpochSecond();
                        playtime /= 60d * 60d;

                        if (playtime > neededPlayTime) return Math.min(neededPlayTime, 100);
                        return (int) (playtime / Math.max(neededPlayTime / 100.0, 1));
                    }
            );
            playtime.add(previous);
        }
    }

    static {
        Advancement previous = ROOT;
        int[] fightCounts = new int[]{1, 10, 50, 100, 200, 500, 1000, 2500, 5000, 7500, 10000, 15000, 20000};
        for (int i = 0; i < fightCounts.length; i++) {
            int fightCount = fightCounts[i];
            previous = new Advancement(
                    "steamwar:advancements/fights_" + fightCount,
                    Optional.of(previous),
                    new Advancement.Display(
                            Component.text(fightCount + " Fight" + (fightCount > 1 ? "s" : "")),
                            Component.text(fightCount + " Fight" + (fightCount > 1 ? "s" : "")),
                            "iron_sword",
                            Advancement.Display.FrameType.TASK,
                            i + 1f,
                            4f
                    ),
                    Advancement.HidePolicy.PREVIOUS_UNFINISHED,
                    Math.min(fightCount, 100),
                    user -> {
                        long fights = FightPlayer.countFights(user.getId());
                        if (fights > fightCount) return Math.min(fightCount, 100);
                        return (int) (fights / Math.max(fightCount / 100.0, 1));
                    }
            );

            if (i == 0) {
                fightsPerType(previous, 5f, "WarGear", "stone_bricks");
                fightsPerType(previous, 6f, "MiniWarGear", "stone_brick_slab");
                fightsPerType(previous, 7f, "WarShip", "dark_oak_boat");
            }
        }
    }

    private static void fightsPerType(Advancement previous, float yCoord, String type, String item) {
        int[] fightCounts = new int[]{1, 10, 25, 50, 75, 100, 250, 500, 750, 1000};
        for (int i = 0; i < fightCounts.length; i++) {
            int fightCount = fightCounts[i];
            previous = new Advancement(
                    "steamwar:advancements/fights_" + type + "_" + fightCount,
                    Optional.of(previous),
                    new Advancement.Display(
                            Component.text(type + " " + fightCount + " Fight" + (fightCount > 1 ? "s" : "")),
                            Component.text(type + " " + fightCount + " Fight" + (fightCount > 1 ? "s" : "")),
                            item,
                            Advancement.Display.FrameType.TASK,
                            i + 2f,
                            yCoord
                    ),
                    i == 0 ? Advancement.HidePolicy.WITH_PREVIOUS : Advancement.HidePolicy.PREVIOUS_UNFINISHED,
                    Math.min(fightCount, 100),
                    user -> {
                        long fights = FightPlayer.countFights(user.getId(), type);
                        if (fights > fightCount) return Math.min(fightCount, 100);
                        return (int) (fights / Math.max(fightCount / 100.0, 1));
                    }
            );
        }
    }

    static {
        Advancement previous = ROOT;
        int[] eventFightCounts = new int[]{1, 5, 10, 15, 25, 50, 100, 150, 200, 250};
        for (int i = 0; i < eventFightCounts.length; i++) {
            int eventFightCount = eventFightCounts[i];
            previous = new Advancement(
                    "steamwar:advancements/event_fights_" + eventFightCount,
                    Optional.of(previous),
                    new Advancement.Display(
                            Component.text(eventFightCount + " Event-Fight" + (eventFightCount > 1 ? "s" : "")),
                            Component.text(eventFightCount + " Event-Fight" + (eventFightCount > 1 ? "s" : "")),
                            "golden_sword",
                            Advancement.Display.FrameType.TASK,
                            i + 1f,
                            8f
                    ),
                    Advancement.HidePolicy.PREVIOUS_UNFINISHED,
                    Math.min(eventFightCount, 100),
                    user -> {
                        long fights = EventFight.countEventFights(user);
                        if (fights > eventFightCount) return Math.min(eventFightCount, 100);
                        return (int) (fights / Math.max(eventFightCount / 100.0, 1));
                    }
            );
            // playtime.add(previous);
            // TODO: Implement per Type counter!

            if (i == 0) {
                Advancement third = new Advancement(
                        "steamwar:advancements/event_placement_3",
                        Optional.of(previous),
                        new Advancement.Display(
                                Component.text("3. Place in Event"),
                                Component.text(""),
                                "copper_block",
                                Advancement.Display.FrameType.TASK,
                                2f,
                                9.5f
                        ),
                        Advancement.HidePolicy.PREVIOUS_UNFINISHED,
                        1,
                        user -> EventFight.getHighestPlacement(user) <= 3 ? 1 : 0
                );
                Advancement first = new Advancement(
                        "steamwar:advancements/event_placement_1",
                        Optional.of(third),
                        new Advancement.Display(
                                Component.text("1. Place in Event"),
                                Component.text(""),
                                "gold_block",
                                Advancement.Display.FrameType.CHALLENGE,
                                3f,
                                9f
                        ),
                        Advancement.HidePolicy.WITH_PREVIOUS,
                        1,
                        user -> EventFight.getHighestPlacement(user) == 1 ? 1 : 0
                );
                new Advancement(
                        "steamwar:advancements/event_placement_2",
                        Optional.of(first),
                        new Advancement.Display(
                                Component.text("2. Place in Event"),
                                Component.text(""),
                                "iron_block",
                                Advancement.Display.FrameType.GOAL,
                                4f,
                                9.25f
                        ),
                        Advancement.HidePolicy.WITH_PREVIOUS,
                        1,
                        user -> EventFight.getHighestPlacement(user) <= 2 ? 1 : 0
                );
            }
        }
    }

    static {
        Advancement previous = ROOT;
        int[] checkedCounts = new int[]{1, 10, 100, 250, 500, 750, 1000, 1500, 2000, 2500, 3000, 3500, 4000, 4500, 5000};
        for (int i = 0; i < checkedCounts.length; i++) {
            int checkedCount = checkedCounts[i];
            previous = new Advancement(
                    "steamwar:advancements/checked_" + checkedCount,
                    Optional.of(previous),
                    new Advancement.Display(
                            Component.text(checkedCount + " Check Session" + (checkedCount > 1 ? "s" : "")),
                            Component.text(checkedCount + " Check Session" + (checkedCount > 1 ? "s" : "")),
                            "paper",
                            Advancement.Display.FrameType.TASK,
                            i + 1f,
                            0f
                    ),
                    i == 0 ? Advancement.HidePolicy.NO_PROGRESS : Advancement.HidePolicy.PREVIOUS_UNFINISHED,
                    Math.min(checkedCount, 100),
                    user -> {
                        long checked = CheckedSchematic.countChecked(user);
                        if (checked > checkedCount) return Math.min(checkedCount, 100);
                        return (int) (checked / Math.max(checkedCount / 100.0, 1));
                    }
            );
        }
    }

    static {
        // WarGear
        // MiniWarGear
        // WarShip
        Advancement previous = ROOT;
        int[] acceptedCounts = new int[]{1, 5, 10, 15, 25, 50, 100, 150, 200, 250, 500, 750, 1000};
        for (int i = 0; i < acceptedCounts.length; i++) {
            int acceptedCount = acceptedCounts[i];
            previous = new Advancement(
                    "steamwar:advancements/accepted_" + acceptedCount,
                    Optional.of(previous),
                    new Advancement.Display(
                            Component.text(acceptedCount + " Accepted Schematic" + (acceptedCount > 1 ? "s" : "")),
                            Component.text(acceptedCount + " Accepted Schematic" + (acceptedCount > 1 ? "s" : "")),
                            "cauldron",
                            Advancement.Display.FrameType.TASK,
                            i + 1f,
                            2f
                    ),
                    Advancement.HidePolicy.PREVIOUS_UNFINISHED,
                    Math.min(acceptedCount, 100),
                    user -> {
                        long accepted = CheckedSchematic.countAccepted(user);
                        if (accepted > acceptedCount) return Math.min(acceptedCount, 100);
                        return (int) (accepted / Math.max(acceptedCount / 100.0, 1));
                    }
            );

            if (i == 0) {
                acceptedPerType(previous, 2f, "WarGear", "end_stone_bricks");
                acceptedPerType(previous, 3f, "MiniWarGear", "end_stone_brick_slab");
                acceptedPerType(previous, 4f, "WarShip", "oak_boat");
            }
        }
    }

    private static void acceptedPerType(Advancement previous, float xCoord, String type, String item) {
        new Advancement(
                "steamwar:advancements/accepted_" + type,
                Optional.of(previous),
                new Advancement.Display(
                        Component.text(type + " Accepted"),
                        Component.text(""),
                        item,
                        Advancement.Display.FrameType.GOAL,
                        xCoord,
                        1f
                ),
                Advancement.HidePolicy.WITH_PREVIOUS,
                1,
                user -> CheckedSchematic.countAccepted(user, type) > 0 ? 1 : 0
        );
    }
}
