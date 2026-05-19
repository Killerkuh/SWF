/*
 * This file is a part of the SteamWar software.
 *
 * Copyright (C) 2025 SteamWar.de-Serverteam
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Affero General Public License as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
 * even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License along with this program.
 * If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.fightsystem.commands;

import de.steamwar.fightsystem.ArenaMode;
import de.steamwar.fightsystem.FightSystem;
import de.steamwar.fightsystem.states.FightState;
import de.steamwar.fightsystem.states.StateDependentCommand;
import de.steamwar.fightsystem.utils.TpsWarper;
import de.steamwar.linkage.Linked;
import net.minecraft.server.MinecraftServer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

@Linked
public class TPSWarpCommand implements CommandExecutor {

    public TPSWarpCommand() {
        new StateDependentCommand(ArenaMode.Prepare, FightState.PostSchemSetup, "tpswarp", this);
        new StateDependentCommand(ArenaMode.Prepare, FightState.PostSchemSetup, "tpslimit", this);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        float tps;
        try {
            tps = Float.parseFloat(args[0]);
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
            FightSystem.getMessage().send("TPSWARP_HELP", sender);
            return false;
        }

        TpsWarper warper = TpsWarper.impl;
        MinecraftServer.getServer().tickRateManager().setTickRate(tps);

        FightSystem.getMessage().broadcastActionbar("TPSWARP_SET", tps);
        return false;
    }
}
