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

package de.steamwar.mixin.fixture.target;

public class Calls {
    public static int counter;
    public int field;

    public static int twice(int x) {
        return x * 2;
    }

    public int run(String s) {
        return s.length() + s.length() + twice(1);
    }

    public int three(String s) {
        return s.length() + s.length() + s.length();
    }

    public int other(String s) {
        return s.length();
    }

    public int scaled(String s) {
        return s.length();
    }

    public static int staticLength(String s) {
        return s.length();
    }

    public int readWrite() {
        field = 5;
        counter = 3;
        return field + counter;
    }
}
