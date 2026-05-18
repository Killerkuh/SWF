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

package de.steamwar.fightsystem.listener;

import de.steamwar.fightsystem.Config;
import de.steamwar.fightsystem.states.FightState;
import de.steamwar.fightsystem.states.StateDependentListener;
import de.steamwar.linkage.Linked;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockFormEvent;
import java.util.EnumSet;
import java.util.Set;

@Linked
public class BlockFormListener implements Listener {

    private static final Set<Material> GENERATOR_BLOCKS = EnumSet.of(
            Material.COBBLESTONE,
            Material.STONE,
            Material.OBSIDIAN,
            Material.BASALT
    );

    public BlockFormListener() {
        boolean enabled = Config.GameModeConfig.Arena.DisableIceForm
                || Config.GameModeConfig.Arena.DisableBlockGenerators;
        new StateDependentListener(enabled,
                Config.GameModeConfig.Arena.DisableIceForm ? FightState.All : FightState.Running,
                this);
    }

    @EventHandler
    public void onBlockForm(BlockFormEvent event) {
        if (!Config.ArenaRegion.inRegion(event.getBlock())) return;

        Material material = event.getNewState().getType();
        if (Config.GameModeConfig.Arena.DisableIceForm && material == Material.ICE) {
            event.setCancelled(true);
        } else if (Config.GameModeConfig.Arena.DisableBlockGenerators
                && FightState.infight()
                && GENERATOR_BLOCKS.contains(material)) {
            event.setCancelled(true);
        }
    }
}
