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
 * Replaces the body of the target method or constructor with the same descriptor. The target keeps its access,
 * signature and annotations. A method can only be overwritten once, overwrites are applied before surrounds.
 * <p>
 * An overwritten constructor does not run the field initializers of the target anymore.
 * <p>
 * Requires {@link #since()}, so a changed target method cannot silently lose its changes.
 */
@Retention(RetentionPolicy.CLASS)
@Target({ElementType.METHOD, ElementType.CONSTRUCTOR})
public @interface Overwrite {
    /**
     * Fingerprint of the target method's original code, required. The build fails if it is missing or differs and
     * prints the current value: review what changed in the target (e.g. after a Paper update), adapt the mixin, then
     * paste the new value. Line number changes do not change the fingerprint. A mixin with several targets lists one
     * fingerprint per target, separated by commas.
     */
    String since() default "";
}
