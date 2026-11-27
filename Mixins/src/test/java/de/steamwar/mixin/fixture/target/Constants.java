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

public class Constants {
    private final int base;

    public Constants() {
        this(7);
    }

    public Constants(int base) {
        super();
        this.base = base;
    }

    public int base() {
        return base;
    }

    public int ticks() {
        return 20;
    }

    public int sum(int x) {
        return x + 3 + x * 3;
    }

    public long big() {
        return 123456789012L;
    }

    public float scale() {
        return 1.5f;
    }

    public double ratio() {
        return 0.25;
    }

    public String text() {
        return "hello";
    }

    public Class<?> type() {
        return String.class;
    }

    public boolean flag() {
        return true;
    }

    public int overloaded() {
        return 100;
    }

    public int overloaded(int x) {
        return x + 100;
    }

    public static int staticValue() {
        return 42;
    }

    public char letter() {
        return 'a';
    }

    public int limit() {
        return 64;
    }

    public int perInstance() {
        return 5;
    }

    public int fromBase() {
        return 9;
    }

    public int fives(int x) {
        return x * 5 + x * 5 + x * 5;
    }

    public int moreFives(int x) {
        return x * 5;
    }

    public int sevenA() {
        return 77;
    }

    public int sevenB() {
        return 77;
    }

    public byte smallByte() {
        return 12;
    }

    public short smallShort() {
        return 1000;
    }
}
