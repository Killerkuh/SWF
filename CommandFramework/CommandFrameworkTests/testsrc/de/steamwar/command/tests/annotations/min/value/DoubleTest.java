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

package de.steamwar.command.tests.annotations.min.value;

import de.steamwar.AssertionUtils;
import de.steamwar.command.annotations.Min;
import de.steamwar.command.annotations.Register;
import de.steamwar.command.impl.ExecutionIdentifier;
import org.junit.Test;

public class DoubleTest {

    public static class BaseCommand {

        @Register
        public void test(String sender, @Min(doubleValue = 10.2) double i) {
            throw new ExecutionIdentifier(i + "");
        }
    }

    public static class NonInclusiveCommand {

        @Register
        public void test(String sender, @Min(doubleValue = 10.2, inclusive = false) double i) {
            throw new ExecutionIdentifier(i + "");
        }
    }

    public static class ErrorMessageCommand {

        @Register
        public void test(String sender, @Min(doubleValue = 10.2, error = "Smaller than Min") double i) {
            throw new ExecutionIdentifier(i + "");
        }
    }

    @Test
    public void testBaseValueValidExecute() {
        AssertionUtils.with(new BaseCommand())
                .assertExecute("10.2", "10.2")
                .assertExecute("19.0", "19");
    }

    @Test
    public void testBaseValueNoExecute() {
        AssertionUtils.with(new BaseCommand())
                .assertNoExecute("9")
                .assertNoExecute("-1");
    }

    @Test
    public void testBaseValueTabComplete() {
        AssertionUtils.with(new BaseCommand())
                .assertTabCompletion(new String[]{"10.2"}, "");
    }

    @Test
    public void testNonInclusiveValueValidExecute() {
        AssertionUtils.with(new NonInclusiveCommand())
                .assertExecute("11.0", "11")
                .assertExecute("19.0", "19");
    }

    @Test
    public void testNonInclusiveValueNoExecute() {
        AssertionUtils.with(new NonInclusiveCommand())
                .assertNoExecute("10")
                .assertNoExecute("9")
                .assertNoExecute("-1");
    }

    @Test
    public void testNonInclusiveValueTabComplete() {
        AssertionUtils.with(new NonInclusiveCommand())
                .assertTabCompletion(new String[]{}, "");
    }

    @Test
    public void testErrorMessageValueValidExecute() {
        AssertionUtils.with(new ErrorMessageCommand())
                .assertExecute("10.2", "10.2")
                .assertExecute("11.0", "11")
                .assertExecute("19.0", "19");
    }

    @Test
    public void testErrorMessageValueNoExecute() {
        AssertionUtils.with(new ErrorMessageCommand())
                .assertExecute("Smaller than Min", "9")
                .assertExecute("Smaller than Min", "-1");
    }

    @Test
    public void testErrorMessageValueTabComplete() {
        AssertionUtils.with(new ErrorMessageCommand())
                .assertTabCompletion(new String[]{"10.2"}, "");
    }
}
