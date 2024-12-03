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

package de.steamwar.command.tests.primitive;

import de.steamwar.AssertionUtils;
import de.steamwar.command.annotations.Register;
import de.steamwar.command.impl.ExecutionIdentifier;
import org.junit.Test;

public class DoubleTest {

    public static class PrimitiveCommand {

        @Register
        public void genericCommand(String sender, double value) {
            throw new ExecutionIdentifier(value + "");
        }
    }

    public static class ObjectCommand {

        @Register
        public void genericCommand(String sender, Double value) {
            throw new ExecutionIdentifier(value + "");
        }
    }

    @Test
    public void testPrimitiveExecuteValid() {
        AssertionUtils.with(new PrimitiveCommand())
                .assertExecute("0.0", "0")
                .assertExecute("0.5", "0.5")
                .assertExecute("1.0", "1")
                .assertExecute("1.5", "1.5")
                .assertExecute("-1.0", "-1")
                .assertExecute("-1.5", "-1.5")
                .assertExecute(Double.MIN_VALUE + "", Double.MIN_VALUE + "")
                .assertExecute(Double.MIN_NORMAL + "", Double.MIN_NORMAL + "")
                .assertExecute(Double.MAX_VALUE + "", Double.MAX_VALUE + "");
    }

    @Test
    public void testPrimitiveExecuteInvalid() {
        AssertionUtils.with(new PrimitiveCommand())
                .assertNoExecute("invalid");
    }

    @Test
    public void testPrimitiveTabCompletionValid() {
        AssertionUtils.with(new PrimitiveCommand())
                .assertTabCompletion(new String[]{"0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "-"}, "")
                .assertTabCompletion(new String[]{"0", "0."}, "0")
                .assertTabCompletion(new String[]{"1", "1.", "10", "11", "12", "13", "14", "15", "16", "17", "18", "19"}, "1")
                .assertTabCompletion(new String[]{"-1", "-2", "-3", "-4", "-5", "-6", "-7", "-8", "-9"}, "-")
                .assertTabCompletion(new String[]{"-1", "-1.", "-10", "-11", "-12", "-13", "-14", "-15", "-16", "-17", "-18", "-19"}, "-1")
                .assertTabCompletion(new String[]{"-0."}, "-0");
    }

    @Test
    public void testPrimitiveTabCompletionInvalid() {
        AssertionUtils.with(new PrimitiveCommand())
                .assertTabCompletion(new String[]{}, "01")
                .assertTabCompletion(new String[]{}, "NaN")
                .assertTabCompletion(new String[]{}, "a")
                .assertTabCompletion(new String[]{}, "Hello");
    }

    @Test
    public void testObjectExecuteValid() {
        AssertionUtils.with(new ObjectCommand())
                .assertExecute("0.0", "0")
                .assertExecute("0.5", "0.5")
                .assertExecute("1.0", "1")
                .assertExecute("1.5", "1.5")
                .assertExecute("-1.0", "-1")
                .assertExecute("-1.5", "-1.5")
                .assertExecute(Double.MIN_VALUE + "", Double.MIN_VALUE + "")
                .assertExecute(Double.MIN_NORMAL + "", Double.MIN_NORMAL + "")
                .assertExecute(Double.MAX_VALUE + "", Double.MAX_VALUE + "");
    }

    @Test
    public void testObjectExecuteInvalid() {
        AssertionUtils.with(new ObjectCommand())
                .assertNoExecute("invalid");
    }

    @Test
    public void testObjectTabCompletionValid() {
        AssertionUtils.with(new ObjectCommand())
                .assertTabCompletion(new String[]{"0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "-"}, "")
                .assertTabCompletion(new String[]{"0", "0."}, "0")
                .assertTabCompletion(new String[]{"1", "1.", "10", "11", "12", "13", "14", "15", "16", "17", "18", "19"}, "1")
                .assertTabCompletion(new String[]{"-1", "-2", "-3", "-4", "-5", "-6", "-7", "-8", "-9"}, "-")
                .assertTabCompletion(new String[]{"-1", "-1.", "-10", "-11", "-12", "-13", "-14", "-15", "-16", "-17", "-18", "-19"}, "-1")
                .assertTabCompletion(new String[]{"-0."}, "-0");
    }

    @Test
    public void testObjectTabCompletionInvalid() {
        AssertionUtils.with(new ObjectCommand())
                .assertTabCompletion(new String[]{}, "01")
                .assertTabCompletion(new String[]{}, "NaN")
                .assertTabCompletion(new String[]{}, "a")
                .assertTabCompletion(new String[]{}, "Hello");
    }
}
