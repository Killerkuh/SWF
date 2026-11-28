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

package de.steamwar.mixin;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A type of the mixin source set that the agent puts into the server class loader (the one of Minecraft, CraftBukkit
 * and Paper), so mixin code can use it. Classes, interfaces, enums, records and annotations, including their nested
 * types.
 * <pre>{@code
 * @ServerType
 * public interface ExplosionPushListener {
 *     Vec3 onPush(ServerExplosion explosion, Entity entity, Vec3 knockback);
 * }
 *
 * @Mixin(ServerExplosion.class)
 * public abstract class ServerExplosionMixin {
 *     @Add public static ExplosionPushListener steamwar$pushListener;
 *     ...
 * }
 * }</pre>
 * Plugin code uses the same type: plugin class loaders ask the server class loader first, so there is only one copy
 * (with one set of static fields), even though the type is also in the plugin jar. The main code of the module and of
 * the modules building on it compiles against the mixin source set, so the IDE shows the type's source and usages.
 * <p>
 * Like mixin code, a server type may only use JDK, Minecraft, Bukkit and Paper types and other server types, not
 * plugin classes or mixins. It stays loaded when the plugin is disabled, reset static state in {@code onDisable}.
 */
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.TYPE)
public @interface ServerType {
}
