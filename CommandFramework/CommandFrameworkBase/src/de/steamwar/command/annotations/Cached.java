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

import de.steamwar.command.AbstractTypeMapper;
import de.steamwar.command.Handler;
import de.steamwar.command.handler.CachedHandler;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.concurrent.TimeUnit;

/**
 * This annotation is used to register a or {@link Mapper}
 * on registration as being cached. Only TabCompletions are cached for the duration
 * denoted by {@link #timeUnit()} and {@link #cacheDuration()} using
 * {@link TimeUnit#toMillis(long)}. If {@link #global()} is {@code true}, the
 * cache will not be created per player but for everyone. This is useful for
 * commands that are not player specific.
 * <br><br>
 * To calculate the cache key for a {@link AbstractTypeMapper} the
 * {@link AbstractTypeMapper#normalize(Object, String)} method is called.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD})
@Handler.Implementation(CachedHandler.Impl.class)
public @interface Cached {
    long cacheDuration() default 5;

    TimeUnit timeUnit() default TimeUnit.SECONDS;

    boolean global() default false;
}
