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

package de.steamwar.linkage;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.concurrent.TimeUnit;

/**
 * Runs the annotated method of a linked class (or of the value of a {@link Linked} field) repeatedly.
 * The method must not have parameters, its return value is ignored. It may be static.
 * The timer is not stopped on unlink, as the server stops anyway.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD})
public @interface LinkedTimer {

    /**
     * Time until the first run, in {@link #unit()}.
     */
    long delay();

    /**
     * Time between two runs, in {@link #unit()}.
     */
    long period();

    Unit unit() default Unit.TICKS;

    @AllArgsConstructor
    enum Unit {
        /**
         * 1 tick = 50 ms
         */
        TICKS(50, TimeUnit.MILLISECONDS),
        MILLISECONDS(1, TimeUnit.MILLISECONDS),
        SECONDS(1, TimeUnit.SECONDS),
        MINUTES(1, TimeUnit.MINUTES),
        HOURS(1, TimeUnit.HOURS);

        private final long factor;
        @Getter
        private final TimeUnit timeUnit;

        /**
         * @return the value in ticks, rounded down
         */
        public long toTicks(long value) {
            return timeUnit.toMillis(value * factor) / 50;
        }

        /**
         * @return the value in {@link #getTimeUnit()}
         */
        public long toTimeUnit(long value) {
            return value * factor;
        }
    }
}
