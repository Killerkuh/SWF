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

package de.steamwar.mixin.fixture.valid;

import de.steamwar.mixin.Mixin;
import de.steamwar.mixin.Redirect;
import de.steamwar.mixin.fixture.target.Calls;

@Mixin(Calls.class)
public abstract class CallsMixin {
    @Redirect.Call(method = "run", owner = String.class, name = "length")
    private static int steamwar$length(String s) {
        return 10;
    }

    @Redirect.Call(method = "run", owner = Calls.class, name = "twice")
    private static int steamwar$twice(int x) {
        return 100;
    }

    @Redirect.Call(method = "three", owner = String.class, name = "length", ordinal = {0, 2})
    @Redirect.Call(method = "other", owner = String.class, name = "length")
    private static int steamwar$some(String s) {
        return 20;
    }

    @Redirect.Field(method = "readWrite", owner = Calls.class, name = "field")
    private static void steamwar$writeField(Calls calls, int value) {
        calls.field = value * 10;
    }

    @Redirect.Field(method = "readWrite", owner = Calls.class, name = "counter")
    private static int steamwar$readCounter() {
        return 7;
    }
}
