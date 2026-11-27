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
 * Marks the last parameter of a {@link Redirect} handler, which then gets the target instance whose method contains
 * the redirected call or field access ({@code this} there).
 * <pre>{@code
 * @Shadow private Entity source;
 *
 * @Redirect.Call(method = "hurtEntities", owner = Entity.class, name = "push", since = "...")
 * private static void steamwar$push(Entity entity, Vec3 knockback, @Self ServerExplosionMixin explosion) {
 *     if (explosion.source instanceof AbstractWindCharge) ...
 *     entity.push(knockback);
 * }
 * }</pre>
 * The parameter is of the mixin type, which also gives access to the {@link Shadow} members, or of the target type.
 * Only for instance methods, and not before {@code super(...)} in constructors.
 * <p>
 * Other mixin methods do not need it: {@link Surround}, {@link Overwrite} and {@link ModifyConstant} handlers of
 * instance methods are instance methods themselves, {@code this} is the target instance.
 */
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.PARAMETER)
public @interface Self {
}
