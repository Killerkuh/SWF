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

package de.steamwar.mixin.fixture.itf;

import de.steamwar.mixin.Add;
import de.steamwar.mixin.Mixin;
import de.steamwar.mixin.fixture.target.Named;

import java.util.function.Supplier;

/** Extends the target to call name() and to pass this as a Named */
@Mixin(Named.class)
public interface NamedMixin extends Named {

    @Add
    default String steamwar$greeting() {
        return steamwar$prefix() + name();
    }

    @Add
    default Supplier<String> steamwar$lazyGreeting() {
        return () -> steamwar$greeting();
    }

    @Add
    default String steamwar$joined(Named other) {
        return steamwar$join(this, other);
    }

    @Add
    static String steamwar$join(Named first, Named second) {
        return first.name() + "+" + second.name();
    }

    @Add
    private String steamwar$prefix() {
        return "Hello ";
    }
}
