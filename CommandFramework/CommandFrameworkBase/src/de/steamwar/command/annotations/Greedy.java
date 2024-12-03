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

package de.steamwar.command.annotations;

import de.steamwar.command.Handler;
import de.steamwar.command.handler.GreedyHandler;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * This annotation can have a huge performance impact. Both positive and negative.
 * You can design your command to be more flexible and allow performance improvements if used correctly.
 * <br><br>
 * The more restrictive the underlying array type is, the more performance can be gained.
 * <br><br>
 * Using this annotation on the varargs parameter of a command will not have any effect, since they are already treated as greedy arrays.
 * <br><br>
 * The {@link #backTrackingDepth()} can be used to limit the amount of backtracking that is done. This can be used to improve performance.
 * For varargs parameters, this value is defaulted to 0, since they are at the end of the parameter list.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.PARAMETER})
@Handler.Implementation(GreedyHandler.Impl.class)
public @interface Greedy {
    int backTrackingDepth() default Integer.MAX_VALUE;
}
