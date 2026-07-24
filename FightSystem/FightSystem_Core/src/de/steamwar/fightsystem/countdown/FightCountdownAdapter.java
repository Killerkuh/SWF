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

package de.steamwar.fightsystem.countdown;

import de.steamwar.fightsystem.FightSystem;
import de.steamwar.fightsystem.fight.Fight;
import de.steamwar.fightsystem.fight.FightPlayer;
import de.steamwar.fightsystem.record.GlobalRecorder;
import de.steamwar.fightsystem.utils.Message;
import de.steamwar.fightsystem.utils.SWSound;
import de.steamwar.gamecore.countdown.CountdownMessageSink;
import de.steamwar.gamecore.countdown.CountdownPresentation;
import net.md_5.bungee.api.ChatMessageType;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Binds FightSystem's transports to GameCore's presentation engine.
 */
public final class FightCountdownAdapter {
    private FightCountdownAdapter() {
    }

    public static CountdownPresentation presentation(Message appendix, SWSound sound, boolean level) {
        return presentation(
                appendix,
                sound,
                level,
                (message, displayTime) -> {
                    GlobalRecorder.getInstance().countdown(message.getKey(), displayTime, appendix);
                    Bukkit.getOnlinePlayers().forEach(player ->
                            sendCountdownMessage(player, message.getKey(), displayTime, appendix)
                    );
                }
        );
    }

    public static CountdownPresentation presentation(
            Message appendix,
            SWSound sound,
            boolean level,
            CountdownMessageSink messageSink
    ) {
        return new CountdownPresentation(
                messageSink,
                sound != null
                        ? pitch -> Fight.playSound(sound.getSound(), 100.0F, pitch)
                        : null,
                level
                        ? timeLeft -> Bukkit.getOnlinePlayers().forEach(player -> player.setLevel(timeLeft))
                        : null
        );
    }

    public static CountdownPresentation playerPresentation(
            FightPlayer fightPlayer,
            Message appendix,
            SWSound sound
    ) {
        return new CountdownPresentation(
                (message, displayTime) -> fightPlayer.ifPlayer(player ->
                        sendCountdownMessage(player, message.getKey(), displayTime, appendix)
                ),
                pitch -> fightPlayer.ifPlayer(player ->
                        player.playSound(player.getLocation(), sound.getSound(), 100.0F, pitch)
                ),
                pitch -> Fight.playSound(sound.getSound(), 100.0F, pitch),
                null,
                true
        );
    }

    public static void sendCountdownMessage(Player player, String message, int displayTime, Message appendix) {
        FightSystem.getMessage().sendPrefixless(
                message,
                player,
                ChatMessageType.ACTION_BAR,
                displayTime,
                FightSystem.getMessage().parse(appendix.getMsg(), player, appendix.getParams())
        );
    }
}
