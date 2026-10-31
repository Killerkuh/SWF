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

package de.steamwar.bausystem.features.techhider;

import de.steamwar.bausystem.features.hullhider.HullHiderCommand;
import de.steamwar.bausystem.features.world.SpectatorListener;
import de.steamwar.bausystem.features.xray.XrayCommand;
import de.steamwar.linkage.Linked;
import de.steamwar.linkage.LinkedInstance;
import de.steamwar.techhider.AccessPrivilegeProvider;
import de.steamwar.techhider.TechHider;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * The single TechHider of the server. It combines the hiding rules of the spectator techhider, /techhider and /xray and the hulls of /hullhider per player.
 */
@Linked
public class BauTechHider implements AccessPrivilegeProvider {

    private static final HidingRule[] NO_RULES = new HidingRule[0];
    private static final HiddenHull[] NO_HULLS = new HiddenHull[0];

    // Injected after construction, until then nothing is hidden
    @LinkedInstance
    public XrayCommand xrayCommand;
    @LinkedInstance
    public TechHiderCommand techHiderCommand;
    @LinkedInstance
    public SpectatorListener spectatorListener;
    @LinkedInstance
    public HullHiderCommand hullHiderCommand;

    public BauTechHider() {
        new TechHider(this);
    }

    @Override
    public ForPlayer forPlayer(Player p) {
        if (xrayCommand == null || techHiderCommand == null || spectatorListener == null || hullHiderCommand == null) {
            return new BauPlayerAccess(p, NO_RULES, NO_HULLS);
        }

        // Region rules first: where rules overlap, the first one decides the obfuscation block
        List<HidingRule> rules = new ArrayList<>();
        xrayCommand.addHidingRules(p, rules);
        techHiderCommand.addHidingRules(p, rules);
        spectatorListener.addHidingRules(p, rules);

        List<HiddenHull> hulls = new ArrayList<>();
        hullHiderCommand.addHiddenHulls(p, hulls);
        return new BauPlayerAccess(p, rules.toArray(NO_RULES), hulls.toArray(NO_HULLS));
    }

    @Override
    public boolean isPlayerPrivilegedToPerformAction(Player p) {
        return true;
    }

    /**
     * Snapshot of the hiding rules of one player, taken once per outgoing packet on the netty thread.
     */
    private record BauPlayerAccess(Player player, HidingRule[] rules, HiddenHull[] hulls) implements ForPlayer {

        @Override
        public Player getPlayer() {
            return player;
        }

        @Override
        public boolean canAccessAllDataWithinChunk(int chunkX, int chunkZ) {
            for (HidingRule rule : rules) {
                if (rule.coversChunk(chunkX, chunkZ)) return false;
            }
            for (HiddenHull hull : hulls) {
                if (!hull.hull().getRegion().chunkOutside(chunkX, chunkZ)) return false;
            }
            return true;
        }

        @Override
        public boolean canAccessPosition(int blockX, int blockY, int blockZ) {
            for (HiddenHull hull : hulls) {
                if (hull.hull().isBlockHidden(player, blockX, blockY, blockZ)) return false;
            }
            return true;
        }

        @Override
        public boolean canAccessBlock(int blockX, int blockY, int blockZ, Block block) {
            for (HidingRule rule : rules) {
                if (rule.covers(blockX, blockY, blockZ) && rule.obfuscation().hidesBlock(block)) return false;
            }
            return true;
        }

        @Override
        public boolean canAccessBlockState(int blockX, int blockY, int blockZ, BlockState blockState) {
            for (HidingRule rule : rules) {
                if (rule.covers(blockX, blockY, blockZ) && rule.obfuscation().hidesBlockState(blockState)) return false;
            }
            return true;
        }

        @Override
        public boolean canAccessEntity(int entityId) {
            if (hulls.length == 0) return true;

            net.minecraft.world.entity.Entity nmsEntity = ((CraftWorld) player.getWorld()).getHandle().moonrise$getEntityLookup().get(entityId);
            return nmsEntity == null || canAccessPosition(nmsEntity.getBlockX(), nmsEntity.getBlockY(), nmsEntity.getBlockZ());
        }

        @Override
        public boolean canAccessBlockEntity(int blockX, int blockY, int blockZ, BlockEntityType<?> type) {
            for (HidingRule rule : rules) {
                if (rule.covers(blockX, blockY, blockZ) && rule.obfuscation().hidesBlockEntity(type)) return false;
            }
            return true;
        }

        @Override
        public BlockState getObfuscation(int blockX, int blockY, int blockZ) {
            for (HidingRule rule : rules) {
                if (rule.covers(blockX, blockY, blockZ)) return rule.obfuscation().getObfuscationState();
            }
            for (HiddenHull hull : hulls) {
                if (hull.hull().getRegion().contains(blockX, blockY, blockZ)) return hull.obfuscation();
            }
            // Only asked for positions a rule or hull hides
            return Blocks.END_STONE.defaultBlockState();
        }
    }
}
