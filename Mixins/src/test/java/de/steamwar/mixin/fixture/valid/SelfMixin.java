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
import de.steamwar.mixin.Self;
import de.steamwar.mixin.Shadow;
import de.steamwar.mixin.fixture.target.Calls;

@Mixin(Calls.class)
public abstract class SelfMixin {
    @Shadow
    public int field;

    /** Of the mixin type, reads a shadowed field */
    @Redirect.Call(method = "scaled", owner = String.class, name = "length")
    private static int steamwar$scaledLength(String s, @Self SelfMixin self) {
        return s.length() * self.field;
    }

    /** Of the target type */
    @Redirect.Field(method = "readWrite", owner = Calls.class, name = "counter")
    private static int steamwar$counter(@Self Calls calls) {
        return calls.field + 1;
    }
}
