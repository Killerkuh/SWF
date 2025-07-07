/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2023  SteamWar.de-Serverteam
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

package de.steamwar.bausystem.features.tpslimit;

import de.steamwar.bausystem.BauSystem;
import de.steamwar.bausystem.Permission;
import de.steamwar.bausystem.SWUtils;
import de.steamwar.bausystem.linkage.specific.BauGuiItem;
import de.steamwar.bausystem.region.GlobalRegion;
import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.utils.NativeTickManager;
import de.steamwar.bausystem.utils.ScoreboardElement;
import de.steamwar.bausystem.utils.TickEndEvent;
import de.steamwar.bausystem.utils.bossbar.BauSystemBossbar;
import de.steamwar.bausystem.utils.bossbar.BossBarService;
import de.steamwar.command.AbstractSWCommand;
import de.steamwar.command.SWCommand;
import de.steamwar.core.Core;
import de.steamwar.core.TPSWarpUtils;
import de.steamwar.core.TPSWatcher;
import de.steamwar.inventory.SWAnvilInv;
import de.steamwar.inventory.SWItem;
import de.steamwar.linkage.Linked;
import de.steamwar.linkage.LinkedInstance;
import de.steamwar.linkage.MaxVersion;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.boss.BarColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;

@Linked
@MaxVersion(20)
public class TPSSystem implements Listener {

    private static double currentTPSLimit = 20;

    public TPSSystem() {
        if (TPSFreezeUtils.isCanFreeze()) {
            new TPSFreezeCommand();
            new TickFreezeCommand();
            new TickStepCommand();
        }
        new TPSLimitCommand();
        new TickLimitCommand();
        if (Core.getVersion() >= 15 && Core.getVersion() <= 20) {
            new TPSWarpCommand();
            new TickWarpCommand();
            if (TPSFreezeUtils.isCanFreeze()) {
                new TickWarpingCommand();
            }
        }
        new TPSDefaultCommand();
        new TickDefaultCommand();
        new TPSBaseCommand();
        new TickBaseCommand();
    }

    private void setTPS(double tps) {
        if (currentlyStepping) {
            currentlyStepping = false;
            Bukkit.getOnlinePlayers().forEach(player -> {
                BossBarService.instance.remove(player, GlobalRegion.getInstance(), "TickStep");
            });
        }
        TPSWarpUtils.warp(tps);
        if (currentTPSLimit == 0 && tps != 0) {
            TPSFreezeUtils.unfreeze();
        }
        currentTPSLimit = tps;
        if (tps == 0) {
            TPSLimitUtils.unlimit();
            TPSFreezeUtils.freeze();
        } else if (tps < 20.0) {
            TPSLimitUtils.limit(tps);
        } else if (tps >= 20) {
            TPSLimitUtils.unlimit();
        }

        Bukkit.getOnlinePlayers().forEach(player -> {
            if (currentTPSLimit == 0) {
                SWUtils.sendToActionbar(player, BauSystem.MESSAGE.parse("TPSLIMIT_FROZEN", player));
            } else {
                SWUtils.sendToActionbar(player, BauSystem.MESSAGE.parse("TPSLIMIT_SET", player, currentTPSLimit));
            }
        });
    }

    private boolean currentlyStepping = false;
    private double currentLimit;
    private int stepsTotal;
    private int stepsLeft;

    private void setSkip(int steps, double tpsLimitToUse) {
        currentLimit = tpsLimitToUse == 20 ? 0 : currentTPSLimit;
        setTPS(tpsLimitToUse);
        stepsLeft = steps;
        stepsTotal = steps;
        currentlyStepping = true;
    }

    @EventHandler
    public void onTickEnd(TickEndEvent event) {
        if (!currentlyStepping) return;
        if (stepsTotal > 1) {
            Bukkit.getOnlinePlayers().forEach(player -> {
                BauSystemBossbar bossbar = BossBarService.instance.get(player, GlobalRegion.getInstance(), "TickStep");
                bossbar.setColor(BarColor.YELLOW);
                bossbar.setTitle(BauSystem.MESSAGE.parse("TICK_BOSSBAR", player, (stepsTotal - stepsLeft), stepsTotal));
                bossbar.setProgress((stepsTotal - stepsLeft) / (double) stepsTotal);
            });
        }
        stepsLeft--;
        if (stepsLeft <= 0) {
            setTPS(currentLimit);
        }
    }

    private class TPSBaseCommand extends SWCommand {

        private TPSBaseCommand() {
            super("tpslimit");
            setMessage(BauSystem.MESSAGE);
            addDefaultHelpMessage("TPSLIMIT_HELP");
        }
    }

    @AbstractSWCommand.PartOf(TPSBaseCommand.class)
    private class TPSFreezeCommand extends SWCommand {

        private TPSFreezeCommand() {
            super("");
        }

        @Register(value = "0", description = "TPSLIMIT_FREEZE_HELP")
        public void freeze(@Validator Player player) {
            setTPS(0);
        }
    }

    @AbstractSWCommand.PartOf(TPSBaseCommand.class)
    private class TPSLimitCommand extends SWCommand {

        private TPSLimitCommand() {
            super("");
        }

        @Register(description = "TPSLIMIT_LIMIT_HELP")
        public void limit(@Validator Player player, @Min(doubleValue = 0.5) @Max(doubleValue = 20.0) double tpsLimit) {
            setTPS(tpsLimit);
        }
    }

    @AbstractSWCommand.PartOf(TPSBaseCommand.class)
    private class TPSWarpCommand extends SWCommand {

        private TPSWarpCommand() {
            super("");
        }

        @Register(description = "TPSLIMIT_WARP_HELP")
        public void warp(@Validator Player player, @Min(doubleValue = 20.0, inclusive = false) double tpsLimit) {
            setTPS(tpsLimit);
        }
    }

    @AbstractSWCommand.PartOf(TPSBaseCommand.class)
    private class TPSDefaultCommand extends SWCommand {

        private TPSDefaultCommand() {
            super("");
        }

        @Register(description = "TPSLIMIT_HELP")
        public void currentLimit(Player player) {
            BauSystem.MESSAGE.send("TPSLIMIT_CURRENT", player, currentTPSLimit);
        }

        @Register(value = "default", description = "TPSLIMIT_DEFAULT_HELP")
        public void reset(@Validator Player player) {
            setTPS(20);
        }
    }

    private class TickBaseCommand extends SWCommand {

        public TickBaseCommand() {
            super("tick");
            setMessage(BauSystem.MESSAGE);
        }
    }

    @AbstractSWCommand.PartOf(TickBaseCommand.class)
    private class TickFreezeCommand extends SWCommand {

        private TickFreezeCommand() {
            super("");
        }

        @Register(value = {"rate", "0"}, description = "TICK_FREEZE_HELP")
        @Register(value = "freeze", description = "TICK_FREEZE_HELP_2")
        public void freeze(@Validator Player player) {
            setTPS(0);
        }

        @Register(value = "unfreeze", description = "TICK_UNFREEZE_HELP")
        public void unfreeze(@Validator Player player) {
            setTPS(20);
        }
    }

    @AbstractSWCommand.PartOf(TickBaseCommand.class)
    private class TickStepCommand extends SWCommand {

        public TickStepCommand() {
            super("");
        }

        @Register(value = "step", description = "TICK_STEPPING_HELP")
        public void step(@Validator Player player, @Min(intValue = 1) @OptionalValue("1") int steps) {
            setSkip(steps, 20);
        }
    }

    @AbstractSWCommand.PartOf(TickBaseCommand.class)
    private class TickWarpingCommand extends SWCommand {

        public TickWarpingCommand() {
            super("");
        }

        @Register(value = "warp", description = "TICK_WARPING_HELP")
        public void warp(@Validator Player player, @Min(intValue = 1) @OptionalValue("1") int steps, @Min(doubleValue = 20) @OptionalValue("4000") double tps) {
            setSkip(steps, tps);
        }
    }

    @AbstractSWCommand.PartOf(TickBaseCommand.class)
    private class TickLimitCommand extends SWCommand {

        private TickLimitCommand() {
            super("");
        }

        @Register(value = "rate", description = "TICK_LIMIT_HELP")
        public void limit(@Validator Player player, @Min(doubleValue = 0.5, inclusive = false) @Max(doubleValue = 20.0) double tpsLimit) {
            setTPS(tpsLimit);
        }
    }

    @AbstractSWCommand.PartOf(TickBaseCommand.class)
    private class TickWarpCommand extends SWCommand {

        private TickWarpCommand() {
            super("");
        }

        @Register(value = "rate", description = "TICK_WARP_HELP")
        public void warp(@Validator Player player, @Min(doubleValue = 20.0, inclusive = false) double tpsLimit) {
            setTPS(tpsLimit);
        }
    }

    @AbstractSWCommand.PartOf(TickBaseCommand.class)
    private class TickDefaultCommand extends SWCommand {

        private TickDefaultCommand() {
            super("");
        }

        @Register(value = "rate", description = "TICK_HELP")
        public void currentLimit(Player player) {
            BauSystem.MESSAGE.send("TPSLIMIT_CURRENT", player, currentTPSLimit);
        }

        @Register(value = {"rate", "default"}, description = "TICK_DEFAULT_HELP")
        public void reset(@Validator Player player) {
            setTPS(20);
        }
    }

    @Linked
    public static class TPSScoreboardElement implements ScoreboardElement {

        @LinkedInstance
        public TPSSystem tpsSystem;

        @Override
        public ScoreboardGroup getGroup() {
            return ScoreboardGroup.FOOTER;
        }

        @Override
        public int order() {
            return 0;
        }

        @Override
        public String get(Region region, Player p) {
            boolean isWarping = tpsSystem.currentlyStepping;
            boolean isFrozen = TPSFreezeUtils.frozen();
            if (Core.getVersion() >= 21) {
                isWarping = NativeTickManager.impl.isSprinting();
                isFrozen = NativeTickManager.impl.getFreezeState();
            }

            if (tpsSystem != null && isWarping) {
                long time = System.currentTimeMillis() % 1000;
                if (time < 250) {
                    return "§e" + BauSystem.MESSAGE.parse("SCOREBOARD_TPS", p) + "§8: §7•••";
                } else if (time < 500) {
                    return "§e" + BauSystem.MESSAGE.parse("SCOREBOARD_TPS", p) + "§8: §e•§7••";
                } else if (time < 750) {
                    return "§e" + BauSystem.MESSAGE.parse("SCOREBOARD_TPS", p) + "§8: §7•§e•§7•";
                } else {
                    return "§e" + BauSystem.MESSAGE.parse("SCOREBOARD_TPS", p) + "§8: §7••§e•";
                }
            } else if (isFrozen) {
                return "§e" + BauSystem.MESSAGE.parse("SCOREBOARD_TPS", p) + "§8: " + BauSystem.MESSAGE.parse("SCOREBOARD_TPS_FROZEN", p);
            } else {
                return "§e" + BauSystem.MESSAGE.parse("SCOREBOARD_TPS", p) + "§8: " + tpsColor() + TPSWatcher.getTPSUnlimited(TPSWatcher.TPSType.ONE_SECOND) + tpsLimit();
            }
        }

        private String tpsColor() {
            double tps = TPSWatcher.getTPSUnlimited(TPSWatcher.TPSType.ONE_SECOND);
            if (tps > TPSSystem.getCurrentTPSLimit() * 0.9) {
                return "§a";
            }
            if (tps > TPSSystem.getCurrentTPSLimit() * 0.5) {
                return "§e";
            }
            return "§c";
        }

        private String tpsLimit() {
            if (TPSSystem.getCurrentTPSLimit() == 20) {
                return "";
            }
            return "§8/§7" + TPSSystem.getCurrentTPSLimit();
        }
    }

    public static double getCurrentTPSLimit() {
        if (Core.getVersion() >= 21) {
            return NativeTickManager.impl.tickrate();
        } else {
            return currentTPSLimit;
        }
    }

    @Linked
    public static class TPSSystemBauGuiItem extends BauGuiItem {

        @LinkedInstance
        public TPSSystem tpsSystem;

        public TPSSystemBauGuiItem() {
            super(19);
        }

        @Override
        public ItemStack getItem(Player player) {
            return new SWItem(Material.CLOCK, BauSystem.MESSAGE.parse("TPSLIMIT_GUI_ITEM_NAME", player), Arrays.asList(BauSystem.MESSAGE.parse("TPSLIMIT_GUI_ITEM_LORE", player, tpsSystem.currentTPSLimit)), false, clickType -> {
            }).getItemStack();
        }

        @Override
        public boolean click(ClickType click, Player p) {
            p.closeInventory();
            SWAnvilInv inv = new SWAnvilInv(p, BauSystem.MESSAGE.parse("TPSLIMIT_ANVIL_GUI", p));
            inv.setItem(Material.CLOCK);
            inv.setCallback(s -> p.performCommand("tpslimit " + s));
            inv.open();
            return false;
        }

        @Override
        public Permission permission() {
            return Permission.BUILD;
        }
    }
}
