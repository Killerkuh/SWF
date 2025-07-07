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

package de.steamwar.bausystem.utils;

import com.comphenix.tinyprotocol.TinyProtocol;
import net.minecraft.network.protocol.game.ClientboundTickingStatePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerTickRateManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class NativeTickManager21 implements NativeTickManager {
    private static final ServerTickRateManager manager = MinecraftServer.getServer().tickRateManager();

    private boolean blockTpsPacket = true;

    public NativeTickManager21() {
        TinyProtocol.instance.addFilter(ClientboundTickingStatePacket.class, this::blockPacket);
    }

    private Object blockPacket(Player player, Object packet) {
        if (blockTpsPacket) {
            return new ClientboundTickingStatePacket(20, manager.isFrozen());
        } else {
            return packet;
        }
    }

    @Override
    public void blockTpsPacket(boolean block) {
        blockTpsPacket = block;
        if (blockTpsPacket) {
            ClientboundTickingStatePacket packet = new ClientboundTickingStatePacket(20, manager.isFrozen());
            Bukkit.getOnlinePlayers().forEach(player -> TinyProtocol.instance.sendPacket(player, packet));
        } else {
            ClientboundTickingStatePacket packet = new ClientboundTickingStatePacket(manager.tickrate(), manager.isFrozen());
            Bukkit.getOnlinePlayers().forEach(player -> TinyProtocol.instance.sendPacket(player, packet));
        }
    }

    @Override
    public void setTickRate(float tickRate) {
        if (getFreezeState()) {
            setFreeze(false);
        }
        manager.setTickRate(tickRate);
    }

    @Override
    public boolean getFreezeState() {
        return manager.isFrozen();
    }

    @Override
    public void setFreeze(boolean freeze) {
        manager.setFrozen(freeze);
        manager.tick();
    }

    @Override
    public void stepTick(int ticks) {
        manager.stepGameIfPaused(ticks);
    }

    @Override
    public void sprintTicks(int ticks) {
        manager.requestGameToSprint(ticks, true);
    }

    @Override
    public boolean isSprinting() {
        return manager.isSprinting();
    }

    @Override
    public float tickrate() {
        return manager.tickrate();
    }
}
