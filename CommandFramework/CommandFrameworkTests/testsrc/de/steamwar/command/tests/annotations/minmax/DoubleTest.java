/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 18.8f23  SteamWar.de-Serverteam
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

package de.steamwar.command.tests.annotations.minmax;

import de.steamwar.AssertionUtils;
import de.steamwar.command.annotations.Max;
import de.steamwar.command.annotations.Min;
import de.steamwar.command.annotations.Register;
import de.steamwar.command.impl.ExecutionIdentifier;
import org.junit.Test;

public class DoubleTest {

    public static class BaseCommand {

        @Register
        public void test(String sender, @Min(doubleValue = 10.2) @Max(doubleValue = 18.8) double i) {
            throw new ExecutionIdentifier(i + "");
        }
    }

    public static class NonInclusiveAndInclusiveCommand {

        @Register
        public void test(String sender, @Min(doubleValue = 10.2, inclusive = false) @Max(doubleValue = 18.8) double i) {
            throw new ExecutionIdentifier(i + "");
        }
    }

    public static class InclusiveAndNonInclusiveCommand {

        @Register
        public void test(String sender, @Min(doubleValue = 10.2) @Max(doubleValue = 18.8, inclusive = false) double i) {
            throw new ExecutionIdentifier(i + "");
        }
    }

    public static class NonInclusiveAndNonInclusiveCommand {

        @Register
        public void test(String sender, @Min(doubleValue = 10.2, inclusive = false) @Max(doubleValue = 18.8, inclusive = false) double i) {
            throw new ExecutionIdentifier(i + "");
        }
    }

    public static class ErrorMessageCommand {

        @Register
        public void test(String sender, @Min(doubleValue = 10.2, error = "Smaller than Min") @Max(doubleValue = 18.8, error = "Bigger than Max") double i) {
            throw new ExecutionIdentifier(i + "");
        }
    }

    public static class SameCommand {

        @Register
        public void test(String sender, @Min(doubleValue = 10) @Max(doubleValue = 10) double i) {
            throw new ExecutionIdentifier(i + "");
        }
    }

    public static class SameNonInclusive1Command {

        @Register
        public void test(String sender, @Min(doubleValue = 10, inclusive = false) @Max(doubleValue = 10) double i) {
            throw new ExecutionIdentifier(i + "");
        }
    }

    public static class SameNonInclusive2Command {

        @Register
        public void test(String sender, @Min(doubleValue = 10) @Max(doubleValue = 10, inclusive = false) double i) {
            throw new ExecutionIdentifier(i + "");
        }
    }

    public static class SameNonInclusive3Command {

        @Register
        public void test(String sender, @Min(doubleValue = 10, inclusive = false) @Max(doubleValue = 10, inclusive = false) double i) {
            throw new ExecutionIdentifier(i + "");
        }
    }

    @Test
    public void testBaseValueValidExecute() {
        AssertionUtils.with(new BaseCommand())
                .assertExecute("10.2", "10.2")
                .assertExecute("18.8", "18.8");
    }

    @Test
    public void testBaseValueNoExecute() {
        AssertionUtils.with(new BaseCommand())
                .assertNoExecute("9")
                .assertNoExecute("21")
                .assertNoExecute("25")
                .assertNoExecute("19")
                .assertNoExecute("-1");
    }

    @Test
    public void testBaseValueTabComplete() {
        AssertionUtils.with(new BaseCommand())
                .assertTabCompletion(new String[]{"10.2", "18.8"}, "");
    }

    @Test
    public void testNonInclusiveAndInclusiveValueValidExecute() {
        AssertionUtils.with(new NonInclusiveAndInclusiveCommand())
                .assertExecute("11.0", "11")
                .assertExecute("18.8", "18.8");
    }

    @Test
    public void testNonInclusiveAndInclusiveValueNoExecute() {
        AssertionUtils.with(new NonInclusiveAndInclusiveCommand())
                .assertNoExecute("10.2")
                .assertNoExecute("9")
                .assertNoExecute("19")
                .assertNoExecute("-1")
                .assertNoExecute("21");
    }

    @Test
    public void testNonInclusiveAndInclusiveValueTabComplete() {
        AssertionUtils.with(new NonInclusiveAndInclusiveCommand())
                .assertTabCompletion(new String[]{"18.8"}, "");
    }

    @Test
    public void testInclusiveAndNonInclusiveValueValidExecute() {
        AssertionUtils.with(new InclusiveAndNonInclusiveCommand())
                .assertExecute("10.2", "10.2")
                .assertExecute("15.2", "15.2");
    }

    @Test
    public void testInclusiveAndNonInclusiveValueNoExecute() {
        AssertionUtils.with(new InclusiveAndNonInclusiveCommand())
                .assertNoExecute("9")
                .assertNoExecute("-1")
                .assertNoExecute("19")
                .assertNoExecute("18.8");
    }

    @Test
    public void testInclusiveAndNonInclusiveValueTabComplete() {
        AssertionUtils.with(new InclusiveAndNonInclusiveCommand())
                .assertTabCompletion(new String[]{"10.2"}, "");
    }

    @Test
    public void testNonInclusiveAndNonInclusiveValueValidExecute() {
        AssertionUtils.with(new NonInclusiveAndNonInclusiveCommand())
                .assertExecute("11.0", "11")
                .assertExecute("15.0", "15");
    }

    @Test
    public void testNonInclusiveAndNonInclusiveValueNoExecute() {
        AssertionUtils.with(new NonInclusiveAndNonInclusiveCommand())
                .assertNoExecute("10.2")
                .assertNoExecute("-1")
                .assertNoExecute("19")
                .assertNoExecute("18.8");
    }

    @Test
    public void testNonInclusiveAndNonInclusiveValueTabComplete() {
        AssertionUtils.with(new NonInclusiveAndNonInclusiveCommand())
                .assertTabCompletion(new String[]{}, "");
    }

    @Test
    public void testErrorMessageValueValidExecute() {
        AssertionUtils.with(new ErrorMessageCommand())
                .assertExecute("10.2", "10.2")
                .assertExecute("11.0", "11")
                .assertExecute("18.8", "18.8");
    }

    @Test
    public void testErrorMessageValueNoExecute() {
        AssertionUtils.with(new ErrorMessageCommand())
                .assertExecute("Smaller than Min", "9")
                .assertExecute("Smaller than Min", "-1")
                .assertExecute("Bigger than Max", "19")
                .assertExecute("Bigger than Max", "21")
                .assertExecute("Bigger than Max", "50");
    }

    @Test
    public void testErrorMessageValueTabComplete() {
        AssertionUtils.with(new ErrorMessageCommand())
                .assertTabCompletion(new String[]{"10.2", "18.8"}, "");
    }

    @Test
    public void testSameValidExecute() {
        AssertionUtils.with(new SameCommand())
                .assertExecute("10.0", "10");
    }

    @Test
    public void testSameValidNoExecute() {
        AssertionUtils.with(new SameCommand())
                .assertNoExecute("9")
                .assertNoExecute("11");
    }

    @Test
    public void testSameNonInclusive1() {
        AssertionUtils.with(new SameNonInclusive1Command())
                .assertNoInitialize("Min and Max cannot be equal if not both are inclusive");
    }

    @Test
    public void testSameNonInclusive2() {
        AssertionUtils.with(new SameNonInclusive2Command())
                .assertNoInitialize("Min and Max cannot be equal if not both are inclusive");
    }

    @Test
    public void testSameNonInclusive3() {
        AssertionUtils.with(new SameNonInclusive3Command())
                .assertNoInitialize("Min and Max cannot be equal if not both are inclusive");
    }
}
