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

package de.steamwar.command.tests.annotations.staticvalue;

import de.steamwar.AssertionUtils;
import de.steamwar.command.annotations.Register;
import de.steamwar.command.annotations.StaticValue;
import de.steamwar.command.impl.ExecutionIdentifier;
import org.junit.Test;

@Deprecated
public class BooleanTest {

    public static class PrimitiveCommand {

        @Register
        public void genericCommand(String sender, @StaticValue({"a", "b", "c"}) boolean value) {
            throw new ExecutionIdentifier(value + "");
        }
    }

    public static class ObjectCommand {

        @Register
        public void genericCommand(String sender, @StaticValue({"a", "b", "c"}) Boolean value) {
            throw new ExecutionIdentifier(value + "");
        }
    }

    public static class CustomFalsePrimitiveCommand {

        @Register
        public void genericCommand(String sender, @StaticValue(value = {"a", "b", "c"}, falseValues = {1, 2}) boolean value) {
            throw new ExecutionIdentifier(value + "");
        }
    }

    public static class CustomFalseObjectCommand {

        @Register
        public void genericCommand(String sender, @StaticValue(value = {"a", "b", "c"}, falseValues = {1, 2}) Boolean value) {
            throw new ExecutionIdentifier(value + "");
        }
    }

    @Test
    public void testExecutePrimitive() {
        AssertionUtils.with(new PrimitiveCommand())
                .assertExecute("false", "a")
                .assertExecute("true", "b")
                .assertExecute("true", "c");
    }

    @Test
    public void testNoExecutePrimitive() {
        AssertionUtils.with(new PrimitiveCommand())
                .assertNoExecute("ab")
                .assertNoExecute("d");
    }

    @Test
    public void testTabCompletePrimitive() {
        AssertionUtils.with(new PrimitiveCommand())
                .assertTabCompletion(new String[]{"a", "b", "c"}, "");
    }

    @Test
    public void testExecuteObject() {
        AssertionUtils.with(new ObjectCommand())
                .assertExecute("false", "a")
                .assertExecute("true", "b")
                .assertExecute("true", "c");
    }

    @Test
    public void testNoExecuteObject() {
        AssertionUtils.with(new ObjectCommand())
                .assertNoExecute("ab")
                .assertNoExecute("d");
    }

    @Test
    public void testTabCompleteObject() {
        AssertionUtils.with(new ObjectCommand())
                .assertTabCompletion(new String[]{"a", "b", "c"}, "");
    }

    @Test
    public void testExecutePrimitiveCustomFalse() {
        AssertionUtils.with(new CustomFalsePrimitiveCommand())
                .assertExecute("true", "a")
                .assertExecute("false", "b")
                .assertExecute("false", "c");
    }

    @Test
    public void testExecuteObjectCustomFalse() {
        AssertionUtils.with(new CustomFalseObjectCommand())
                .assertExecute("true", "a")
                .assertExecute("false", "b")
                .assertExecute("false", "c");
    }
}
