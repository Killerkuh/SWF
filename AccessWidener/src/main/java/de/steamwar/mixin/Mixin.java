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
 * Marks a class in the mixin source set (mixinsrc/) as a mixin into the given target class.
 * <p>
 * Every member needs an annotation: {@link Add}, {@link Shadow}, {@link Overwrite}, {@link Surround},
 * {@link Original}, {@link Initializer} or {@link ModifyConstant}. The mixin class itself is never loaded: its bytecode is copied into the
 * target, references to the mixin type are rewritten to the target type.
 * Write {@code (Target) (Object) this} to use the target type in mixin code.
 * <p>
 * Mixin code runs inside the target class, i.e. in Paper's server class loader. It may only reference JDK,
 * Minecraft, Bukkit and Paper classes and members added by mixins, never plugin classes. To call into plugin code,
 * add a static field of a JDK functional interface type and let the plugin set it.
 * <p>
 * A mixin that touches constructors has to extend the superclass of its target, so {@code super(...)} compiles.
 */
@Retention(RetentionPolicy.CLASS)
@Target({ElementType.TYPE})
public @interface Mixin {
    /** Target class, if it is accessible from the mixin source set */
    Class<?> value() default void.class;

    /** Target class as binary name (e.g. "net.minecraft.Foo$Bar"), for targets that are not accessible */
    String target() default "";
}
