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
 * Wraps the target method or constructor with the same descriptor.
 * <p>
 * Methods: the original is renamed to a private method, the mixin method takes its place. Declare a stub annotated
 * with {@link Original} to call the original. Several mixins can surround the same method, they nest.
 * <p>
 * Constructors: the {@code super(...)} call of the mixin constructor is replaced by a call of the original
 * constructor with the same arguments. The arguments written in {@code super(...)} are evaluated and discarded.
 * Code after it runs after the original constructor. Code before the original cannot use {@code this}.
 * <p>
 * Requires {@link #since()}, so changes to the surrounded method are noticed.
 */
@Retention(RetentionPolicy.CLASS)
@Target({ElementType.METHOD, ElementType.CONSTRUCTOR})
public @interface Surround {
    /**
     * Fingerprint of the target method's original code, required. The build fails if it is missing or differs and
     * prints the current value: review what changed in the target (e.g. after a Paper update), adapt the mixin, then
     * paste the new value. Line number changes do not change the fingerprint. A mixin with several targets lists one
     * fingerprint per target, separated by commas.
     */
    String since() default "";
}
