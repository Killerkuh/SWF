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

package de.steamwar.core.mixin;

import de.steamwar.core.PlayerComponent;
import de.steamwar.mixin.Add;
import de.steamwar.mixin.Mixin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** {@link PlayerComponent}s on {@link Player}, stored by {@link CraftPlayerMixin} */
@Mixin(Player.class)
public interface PlayerMixin extends Player {

    /** The storage of the components, by class. Use the other methods, they call onMount and onUnmount. */
    @Add
    default Map<Class<? extends PlayerComponent>, PlayerComponent> steamwar$components() {
        throw new UnsupportedOperationException(getClass().getName() + " cannot store player components");
    }

    @Add
    default boolean steamwar$hasComponent(Class<? extends PlayerComponent> type) {
        return steamwar$components().containsKey(type);
    }

    @Add
    default <T extends PlayerComponent> Optional<T> steamwar$getComponent(Class<T> type) {
        return Optional.ofNullable(type.cast(steamwar$components().get(type)));
    }

    /** The component of the class, or the new one from create, which is set */
    @Add
    default <T extends PlayerComponent> T steamwar$getComponentOrDefault(Class<T> type, Supplier<T> create) {
        T component = type.cast(steamwar$components().get(type));
        if (component != null) return component;
        component = create.get();
        steamwar$setComponent(component);
        return component;
    }

    /** Replaces the component of the same class */
    @Add
    default void steamwar$setComponent(PlayerComponent component) {
        PlayerComponent previous = steamwar$components().put(component.getClass(), component);
        if (previous != null) previous.onUnmount(this);
        component.onMount(this);
    }

    @Add
    default void steamwar$removeComponent(Class<? extends PlayerComponent> type) {
        PlayerComponent previous = steamwar$components().remove(type);
        if (previous != null) previous.onUnmount(this);
    }

    /** Removes all components, e.g. on quit */
    @Add
    default void steamwar$clearComponents() {
        Map<Class<? extends PlayerComponent>, PlayerComponent> components = steamwar$components();
        List<PlayerComponent> removed = new ArrayList<>(components.values());
        components.clear();
        for (PlayerComponent component : removed) component.onUnmount(this);
    }

    /** The components of the class of all online players */
    @Add
    static <T extends PlayerComponent> Stream<T> steamwar$allComponents(Class<T> type) {
        return Bukkit.getOnlinePlayers().stream()
                .map(player -> ((PlayerMixin) player).steamwar$getComponent(type))
                .flatMap(Optional::stream);
    }
}
