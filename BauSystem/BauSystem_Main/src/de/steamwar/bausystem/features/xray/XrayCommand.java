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

package de.steamwar.bausystem.features.xray;

import com.comphenix.tinyprotocol.TinyProtocol;
import de.steamwar.bausystem.BauSystem;
import de.steamwar.bausystem.features.hullhider.HullHiderCommand;
import de.steamwar.bausystem.features.techhider.HidingRule;
import de.steamwar.bausystem.features.techhider.TechHiderCommand;
import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.utils.ScoreboardElement;
import de.steamwar.command.SWCommand;
import de.steamwar.core.CraftbukkitWrapper;
import de.steamwar.linkage.Linked;
import de.steamwar.linkage.LinkedInstance;
import de.steamwar.techhider.ObfuscationConfig;
import net.md_5.bungee.api.ChatMessageType;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;

@Linked
public class XrayCommand extends SWCommand implements Listener, ScoreboardElement {

    public XrayCommand() {
        super("xray");
    }

    // Read on netty threads by the BauTechHider and the movement filter
    private Map<Region, Optional<HidingRule>> hidingRules = new ConcurrentHashMap<>();
    private Map<Region, Set<Material>> xrayedBlocks = new HashMap<>();
    private Map<Region, Set<Player>> hidden = new ConcurrentHashMap<>();

    @LinkedInstance
    public TechHiderCommand techHiderCommand;

    @LinkedInstance
    public HullHiderCommand hullHiderCommand;

    @Register(description = "XRAY_HELP")
    public void toggleHider(@Validator Player player) {
        Region region = Region.getRegion(player.getLocation());
        if (region.getType().isGlobal()) {
            BauSystem.MESSAGE.send("XRAY_GLOBAL", player);
            return;
        }

        Optional<HidingRule> hidingRule = hidingRules.computeIfAbsent(region, rg -> {
            if (!region.getGameModeConfig().Techhider.Active) {
                return Optional.empty();
            }

            hidden.put(rg, ConcurrentHashMap.newKeySet());

            Set<Material> blocks = new HashSet<>(Arrays.asList(region.getGameModeConfig().Techhider.ObfuscateWith));
            if (blocks.contains(Material.END_STONE)) blocks.add(Material.END_STONE_BRICKS);
            xrayedBlocks.put(region, blocks);
            return Optional.of(HidingRule.of(rg.getBuildArea(), new ObfuscationConfig(Material.STRUCTURE_VOID, blocks, Collections.emptySet())));
        });
        if (!hidingRule.isPresent()) {
            return;
        }

        techHiderCommand.disable(region, player);
        hullHiderCommand.disable(region, player);
        if (hidden.get(region).contains(player)) {
            hidden.get(region).remove(player);
            BauSystem.MESSAGE.sendPrefixless("XRAY_OFF", player, ChatMessageType.ACTION_BAR);
        } else {
            hidden.get(region).add(player);
            BauSystem.MESSAGE.sendPrefixless("XRAY_ON", player, ChatMessageType.ACTION_BAR);
        }
        region.getBuildArea().forEachChunk((x, z) -> {
            CraftbukkitWrapper.sendChunk(player, x, z);
        });
    }

    {
        BiFunction<Player, ServerboundMovePlayerPacket, Object> positionSetter = (player, packet) -> {
            Region region = Region.getRegion(player.getLocation());
            if (hidden.containsKey(region) && hidden.get(region).contains(player)) {
                Bukkit.getScheduler().runTaskLater(BauSystem.getInstance(), () -> {
                    ServerPlayer serverPlayer = ((CraftPlayer) player).getHandle();
                    if (packet.hasPos) {
                        serverPlayer.setPosRaw(packet.x, packet.y, packet.z);
                    }
                    if (packet.hasRot) {
                        serverPlayer.setXRot(packet.xRot);
                        serverPlayer.setYRot(packet.yRot);
                    }
                }, 0);
                return null;
            }
            return packet;
        };

        TinyProtocol.instance.addFilter(ServerboundMovePlayerPacket.Pos.class, positionSetter);
        TinyProtocol.instance.addFilter(ServerboundMovePlayerPacket.PosRot.class, positionSetter);
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (!event.hasItem() || event.getItem().getType().isAir()) return;
        Region region = Region.getRegion(event.getPlayer().getLocation());
        if (!(hidden.containsKey(region) && hidden.get(region).contains(event.getPlayer()))) {
            return;
        }

        Set<Material> types = xrayedBlocks.getOrDefault(region, new HashSet<>());
        if (event.getItem() != null && types.contains(event.getItem().getType())) {
            return;
        }
        if (types.contains(event.getClickedBlock().getType())) {
            event.getClickedBlock().setType(Material.AIR, false);
        } else if (types.contains(event.getClickedBlock().getRelative(event.getBlockFace()).getType())) {
            event.getClickedBlock().getRelative(event.getBlockFace()).setType(Material.AIR, false);
        }
    }

    public void addHidingRules(Player player, List<HidingRule> rules) {
        hidden.forEach((region, players) -> {
            if (players.contains(player)) {
                hidingRules.getOrDefault(region, Optional.empty()).ifPresent(rules::add);
            }
        });
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        hidden.values().forEach(set -> set.remove(event.getPlayer()));
    }

    public void disable(Region region, Player player) {
        hidden.computeIfPresent(region, (rg, set) -> {
            set.remove(player);
            return set;
        });
    }

    @Override
    public ScoreboardGroup getGroup() {
        return ScoreboardGroup.OTHER;
    }

    @Override
    public int order() {
        return 0;
    }

    @Override
    public String get(Region region, Player p) {
        if (!hidden.getOrDefault(region, Collections.emptySet()).contains(p)) return null;
        return "§e" + BauSystem.MESSAGE.parse("SCOREBOARD_XRAY", p);
    }
}
