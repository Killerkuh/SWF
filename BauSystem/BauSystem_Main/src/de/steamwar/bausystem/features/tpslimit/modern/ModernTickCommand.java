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

package de.steamwar.bausystem.features.tpslimit.modern;

import de.steamwar.bausystem.BauSystem;
import de.steamwar.bausystem.SWUtils;
import de.steamwar.bausystem.utils.NativeTickManager;
import de.steamwar.command.SWCommand;
import de.steamwar.linkage.Linked;
import de.steamwar.linkage.MinVersion;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

@Linked
@MinVersion(21)
public class ModernTickCommand extends SWCommand implements Listener {
    public ModernTickCommand() {
        super("tick");
        setMessage(BauSystem.MESSAGE);
    }

    public static void sendTickRateChange() {
        Bukkit.getOnlinePlayers().forEach(player -> {
            if (NativeTickManager.impl.getFreezeState()) {
                SWUtils.sendToActionbar(player, BauSystem.MESSAGE.parse("TPSLIMIT_FROZEN", player));
            } else {
                SWUtils.sendToActionbar(player, BauSystem.MESSAGE.parse("TPSLIMIT_SET", player, NativeTickManager.impl.tickrate()));
            }
        });
    }

    @Register(value = {"rate", "0"}, description = "TICK_FREEZE_HELP")
    @Register(value = "freeze", description = "TICK_FREEZE_HELP_2")
    public void freeze(@Validator Player player) {
        NativeTickManager.impl.setFreeze(true);
        sendTickRateChange();
    }

    @Register(value = "unfreeze", description = "TICK_UNFREEZE_HELP")
    public void unfreeze(@Validator Player player) {
        NativeTickManager.impl.setFreeze(false);
        sendTickRateChange();
    }

    @Register(value = "step", description = "TICK_STEPPING_HELP")
    public void step(@Validator Player player, @Min(intValue = 1) @OptionalValue("1") int steps) {
        NativeTickManager.impl.stepTick(steps);
    }

    @Register(value = "warp", description = "TICK_WARP_HELP")
    public void warp(@Validator Player player, @Min(intValue = 1) @OptionalValue("1") int steps) {
        NativeTickManager.impl.sprintTicks(steps);
    }

    @Register(value = "rate", description = "TICK_LIMIT_HELP")
    public void limit(@Validator Player player, @Min(doubleValue = 0.5, inclusive = false) float tpsLimit) {
        NativeTickManager.impl.setTickRate(tpsLimit);
        sendTickRateChange();
    }

    @Register(value = "rate", description = "TICK_HELP")
    public void currentLimit(Player player) {
        BauSystem.MESSAGE.send("TPSLIMIT_CURRENT", player, NativeTickManager.impl.tickrate());
    }

    @Register(value = {"rate", "default"}, description = "TICK_DEFAULT_HELP")
    public void reset(@Validator Player player) {
        NativeTickManager.impl.setTickRate(20);
        sendTickRateChange();
    }

    @Register(value = "normalclient")
    public void smooth(@Validator Player player) {
        NativeTickManager.impl.blockTpsPacket(true);
    }

    @Register(value = "slowclient")
    public void unsmooth(@Validator Player player) {
        NativeTickManager.impl.blockTpsPacket(false);
    }
}
