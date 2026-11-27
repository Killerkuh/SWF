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

public class Secret {
    private int hidden = 1;

    private Secret(String name) {
    }

    public Secret() {
        this("default");
    }

    private int compute() {
        return 41;
    }

    private static String name() {
        return "secret";
    }

    public static Object hidden(int value) {
        return new Hidden(value);
    }

    private static class Hidden {
        private final int value;

        private Hidden(int value) {
            this.value = value;
        }
    }
}
