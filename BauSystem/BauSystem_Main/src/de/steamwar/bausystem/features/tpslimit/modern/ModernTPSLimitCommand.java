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
import de.steamwar.bausystem.utils.NativeTickManager;
import de.steamwar.command.SWCommand;
import de.steamwar.linkage.Linked;
import de.steamwar.linkage.MinVersion;
import org.bukkit.entity.Player;

import static de.steamwar.bausystem.features.tpslimit.modern.ModernTickCommand.sendTickRateChange;

@Linked
@MinVersion(21)
public class ModernTPSLimitCommand extends SWCommand {
    public ModernTPSLimitCommand() {
        super("tpslimit");
        setMessage(BauSystem.MESSAGE);
        addDefaultHelpMessage("TPSLIMIT_HELP");
    }

    @Register(value = "0", description = "TPSLIMIT_FREEZE_HELP")
    public void freeze(@Validator Player player) {
        NativeTickManager.impl.setFreeze(true);
        sendTickRateChange();
    }

    @Register(description = "TPSLIMIT_LIMIT_HELP")
    public void limit(@Validator Player player, @Min(doubleValue = 0.5) @Max(doubleValue = 20.0) float tpsLimit) {
        NativeTickManager.impl.setTickRate(tpsLimit);
        sendTickRateChange();
    }

    @Register(description = "TPSLIMIT_WARP_HELP")
    public void warp(@Validator Player player, @Min(doubleValue = 20.0, inclusive = false) float tpsLimit) {
        NativeTickManager.impl.setTickRate(tpsLimit);
        sendTickRateChange();
    }

    @Register(description = "TPSLIMIT_HELP")
    public void currentLimit(Player player) {
        BauSystem.MESSAGE.send("TPSLIMIT_CURRENT", player, NativeTickManager.impl.tickrate());
    }

    @Register(value = "default", description = "TPSLIMIT_DEFAULT_HELP")
    public void reset(@Validator Player player) {
        NativeTickManager.impl.setTickRate(20);
        sendTickRateChange();
    }
}
