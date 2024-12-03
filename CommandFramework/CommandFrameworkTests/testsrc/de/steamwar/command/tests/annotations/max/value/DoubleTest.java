/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2024  SteamWar.de-Serverteam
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

package de.steamwar.command.tests.annotations.max.value;

import de.steamwar.AssertionUtils;
import de.steamwar.command.annotations.Max;
import de.steamwar.command.annotations.Register;
import de.steamwar.command.impl.ExecutionIdentifier;
import org.junit.Test;

public class DoubleTest {

    public static class BaseCommand {

        @Register
        public void test(String sender, @Max(doubleValue = 10.2) double i) {
            throw new ExecutionIdentifier(i + "");
        }
    }

    public static class NonInclusiveCommand {

        @Register
        public void test(String sender, @Max(doubleValue = 10.2, inclusive = false) double i) {
            throw new ExecutionIdentifier(i + "");
        }
    }

    public static class ErrorMessageCommand {

        @Register
        public void test(String sender, @Max(doubleValue = 10.2, error = "Bigger than Max") double i) {
            throw new ExecutionIdentifier(i + "");
        }
    }

    @Test
    public void testBaseValueValidExecute() {
        AssertionUtils.with(new BaseCommand())
                .assertExecute("10.0", "10")
                .assertExecute("10.2", "10.2")
                .assertExecute("9.0", "9");
    }

    @Test
    public void testBaseValueNoExecute() {
        AssertionUtils.with(new BaseCommand())
                .assertNoExecute("19")
                .assertNoExecute("10.3")
                .assertNoExecute("100");
    }

    @Test
    public void testBaseValueTabComplete() {
        AssertionUtils.with(new BaseCommand())
                .assertTabCompletion(new String[]{"0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "-"}, "");
    }

    @Test
    public void testNonInclusiveValueValidExecute() {
        AssertionUtils.with(new NonInclusiveCommand())
                .assertExecute("9.0", "9")
                .assertExecute("10.1", "10.1")
                .assertExecute("-1.0", "-1");
    }

    @Test
    public void testNonInclusiveValueNoExecute() {
        AssertionUtils.with(new NonInclusiveCommand())
                .assertNoExecute("10.2")
                .assertNoExecute("11");
    }

    @Test
    public void testNonInclusiveValueTabComplete() {
        AssertionUtils.with(new NonInclusiveCommand())
                .assertTabCompletion(new String[]{"0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "-"}, "");
    }

    @Test
    public void testErrorMessageValueValidExecute() {
        AssertionUtils.with(new ErrorMessageCommand())
                .assertExecute("10.2", "10.2")
                .assertExecute("10.0", "10")
                .assertExecute("9.0", "9")
                .assertExecute("-1.0", "-1");
    }

    @Test
    public void testErrorMessageValueNoExecute() {
        AssertionUtils.with(new ErrorMessageCommand())
                .assertExecute("Bigger than Max", "10.3")
                .assertExecute("Bigger than Max", "11")
                .assertExecute("Bigger than Max", "19");
    }

    @Test
    public void testErrorMessageValueTabComplete() {
        AssertionUtils.with(new ErrorMessageCommand())
                .assertTabCompletion(new String[]{"0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "-"}, "");
    }
}
