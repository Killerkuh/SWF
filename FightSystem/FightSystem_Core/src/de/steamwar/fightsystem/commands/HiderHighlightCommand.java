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

package de.steamwar.fightsystem.commands;

import de.steamwar.entity.RBlockDisplay;
import de.steamwar.entity.REntityServer;
import de.steamwar.fightsystem.ArenaMode;
import de.steamwar.fightsystem.Config;
import de.steamwar.fightsystem.FightSystem;
import de.steamwar.fightsystem.fight.Fight;
import de.steamwar.fightsystem.states.FightState;
import de.steamwar.fightsystem.utils.Region;
import de.steamwar.linkage.Linked;
import de.steamwar.techhider.ObfuscationConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

@Linked
public class HiderHighlightCommand extends FightSWCommand {

    private static final BlockData HIGHLIGHT = Material.RED_STAINED_GLASS.createBlockData();
    private static final Transformation TRANSFORM = new Transformation(new Vector3f(-0.005f), new Quaternionf(), new Vector3f(1.01f), new Quaternionf());

    private REntityServer entityServer = new REntityServer();

    public HiderHighlightCommand() {
        super(ArenaMode.Check, FightState.All, "hiderhighlight");
    }

    @Register
    public void execute(Player player) {
        if (entityServer.getPlayers().contains(player)) {
            entityServer.removePlayer(player);
            FightSystem.getMessage().send("HIDERHIGHLIGHT_OFF", player);
            return;
        }

        int highlighted = rebuild();
        entityServer.addPlayer(player);
        FightSystem.getMessage().send("HIDERHIGHLIGHT_ON", player, highlighted);
    }

    private int rebuild() {
        List<Player> viewers = entityServer.getPlayers();
        entityServer.close();
        entityServer = new REntityServer();

        ObfuscationConfig obfuscation = FightSystem.getHullHider().getObfuscation();
        ServerLevel level = ((CraftWorld) Config.world).getHandle();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int highlighted = 0;

        Region region = Fight.getBlueTeam().getSchemRegion();
        for (int x = region.getMinX(); x < region.getMaxX(); x++) {
            for (int z = region.getMinZ(); z < region.getMaxZ(); z++) {
                for (int y = region.getMinY(); y < region.getMaxY(); y++) {
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    if (!obfuscation.hidesBlockState(state)) continue;
                    if (state.isCollisionShapeFullBlock(level, pos)) continue;

                    RBlockDisplay display = new RBlockDisplay(entityServer, new Location(Config.world, x, y, z));
                    display.setBlock(HIGHLIGHT);
                    display.setTransform(TRANSFORM);
                    highlighted++;
                }
            }
        }

        viewers.forEach(entityServer::addPlayer);
        return highlighted;
    }
}
