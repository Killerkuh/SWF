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
import de.steamwar.mixin.ModifyConstant;
import de.steamwar.mixin.Shadow;
import de.steamwar.mixin.fixture.target.Constants;

@Mixin(Constants.class)
public abstract class ConstantsMixin {

    // Fields: the constant is replaced by reading the field

    @ModifyConstant.Int(method = "limit", value = 64)
    public static int steamwar$limit = 128;

    @ModifyConstant.Int(method = "perInstance", value = 5)
    public int steamwar$perInstance;

    @Shadow
    @ModifyConstant.Int(method = "fromBase", value = 9)
    private int base;

    @ModifyConstant.Int(method = "sevenA", value = 77)
    @ModifyConstant.Int(method = "sevenB", value = 77)
    public static int steamwar$seven = 70;

    // Repeated, and only some occurrences
    @ModifyConstant.Int(method = "fives", value = 5, ordinal = {0, 2})
    @ModifyConstant.Int(method = "moreFives", value = 5)
    private static int steamwar$five(int original) {
        return 1;
    }

    // Methods: the constant is replaced by the return value

    @ModifyConstant.Int(method = "ticks", value = 20)
    private int steamwar$ticks(int original) {
        return original * 2;
    }

    @ModifyConstant.Int(method = "sum", value = 3, ordinal = 1)
    private static int steamwar$secondThree(int original) {
        return 10;
    }

    @ModifyConstant.Long(method = "big", value = 123456789012L)
    private long steamwar$big(long original) {
        return original + 1;
    }

    @ModifyConstant.Float(method = "scale", value = 1.5f)
    private float steamwar$scale() {
        return 2.5f;
    }

    @ModifyConstant.Double(method = "ratio", value = 0.25)
    private double steamwar$ratio(double original) {
        return original * 2;
    }

    @ModifyConstant.String(method = "text", value = "hello")
    private String steamwar$text(String original) {
        return original + " world";
    }

    @ModifyConstant.Class(method = "type", value = String.class)
    private Class<?> steamwar$type(Class<?> original) {
        return Integer.class;
    }

    @ModifyConstant.Boolean(method = "flag", value = true)
    private boolean steamwar$flag(boolean original) {
        return !original;
    }

    @ModifyConstant.Char(method = "letter", value = 'a')
    private char steamwar$letter(char original) {
        return (char) (original + 1);
    }

    @ModifyConstant.Byte(method = "smallByte", value = 12)
    private byte steamwar$smallByte(byte original) {
        return (byte) (original + 1);
    }

    @ModifyConstant.Short(method = "smallShort", value = 1000)
    private short steamwar$smallShort(short original) {
        return (short) (original + 1);
    }

    @ModifyConstant.Int(method = "overloaded(I)I", value = 100)
    private int steamwar$overloaded(int original) {
        return 1;
    }

    @ModifyConstant.Int(method = "staticValue", value = 42)
    private static int steamwar$staticValue(int original) {
        return original + 1;
    }

    // Before this(...): only a static handler can run there
    @ModifyConstant.Int(method = "<init>()V", value = 7)
    private static int steamwar$base(int original) {
        return original + 1;
    }
}
