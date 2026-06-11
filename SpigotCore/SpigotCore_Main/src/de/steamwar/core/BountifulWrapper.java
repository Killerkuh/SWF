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

package de.steamwar.core;

import de.steamwar.Reflection;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.BaseComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

public class BountifulWrapper {
    public static final BountifulWrapper impl = new BountifulWrapper();

    public void playPling(Player player) {
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1, 1);
    }

    public void sendMessage(Player player, ChatMessageType type, BaseComponent... msg) {
        if (type == ChatMessageType.CHAT) type = ChatMessageType.SYSTEM;
        player.spigot().sendMessage(type, msg);
    }

    private static final Class<?> dataWatcherRegistry = EntityDataSerializers.class;
    private static final Class<?> dataWatcherSerializer = EntityDataSerializer.class;

    public Object getDataWatcherObject(int index, Class<?> type) {
        return new EntityDataAccessor<>(index, (EntityDataSerializer<Object>) Reflection.getField(dataWatcherRegistry, dataWatcherSerializer, 0, type).get(null));
    }

    public Object getDataWatcherItem(Object dwo, Object value) {
        return new SynchedEntityData.DataItem<>((EntityDataAccessor<Object>) dwo, value);
    }
}
