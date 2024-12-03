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

package de.steamwar.command.tests.annotations.arraylength.number;

import de.steamwar.AssertionUtils;
import de.steamwar.command.annotations.ArrayLength;
import de.steamwar.command.annotations.Register;
import de.steamwar.command.impl.ExecutionIdentifier;
import org.junit.Test;

import java.util.Arrays;

public class NonGreedyMinMaxTest {

    public static final class CommandWithoutError {

        @Register
        public void genericCommand(String sender, @ArrayLength(min = 1, max = 3) int[] args) {
            throw new ExecutionIdentifier(Arrays.toString(args));
        }
    }

    public static final class CommandWithError {

        @Register
        public void genericCommand(String sender, @ArrayLength(min = 1, max = 3, error = "Specify at least 1 argument") int[] args) {
            throw new ExecutionIdentifier(Arrays.toString(args));
        }
    }

    @Test
    public void testExecuteWithoutError() {
        AssertionUtils.with(new CommandWithoutError())
                .assertExecute("[0]", "0")
                .assertExecute("[0, 1]", "0", "1")
                .assertExecute("[0, 1, 2]", "0", "1", "2");
    }

    @Test
    public void testNoExecuteWithoutError() {
        AssertionUtils.with(new CommandWithoutError())
                .assertNoExecute()
                .assertNoExecute("0", "a")
                .assertNoExecute("0", "1", "2", "3")
                .assertNoExecute("0", "1", "2", "a");
    }

    @Test
    public void testTabCompleteWithoutError() {
        AssertionUtils.with(new CommandWithoutError())
                .assertTabCompletion(new String[]{})
                .assertTabCompletion(new String[]{"0"}, "0")
                .assertTabCompletion(new String[]{"1", "10", "11", "12", "13", "14", "15", "16", "17", "18", "19"}, "0", "1")
                .assertTabCompletion(new String[]{"2", "20", "21", "22", "23", "24", "25", "26", "27", "28", "29"}, "0", "1", "2");
    }

    @Test
    public void testNoTabCompleteWithoutError() {
        AssertionUtils.with(new CommandWithoutError())
                .assertTabCompletion(new String[]{}, "0", "1", "2", "3")
                .assertTabCompletion(new String[]{}, "0", "1", "2", "d");
    }

    @Test
    public void testExecuteWithError() {
        AssertionUtils.with(new CommandWithError())
                .assertExecute("[0]", "0")
                .assertExecute("[0, 1]", "0", "1")
                .assertExecute("[0, 1, 2]", "0", "1", "2");
    }

    @Test
    public void testNoExecuteWithError() {
        AssertionUtils.with(new CommandWithError())
                .assertExecute("Specify at least 1 argument")
                .assertNoExecute("0", "b")
                .assertNoExecute("0", "1", "2", "3")
                .assertNoExecute("0", "1", "2", "d");
    }

    @Test
    public void testTabCompleteWithError() {
        AssertionUtils.with(new CommandWithError())
                .assertTabCompletion(new String[]{})
                .assertTabCompletion(new String[]{"0"}, "0")
                .assertTabCompletion(new String[]{"1", "10", "11", "12", "13", "14", "15", "16", "17", "18", "19"}, "0", "1")
                .assertTabCompletion(new String[]{"2", "20", "21", "22", "23", "24", "25", "26", "27", "28", "29"}, "0", "1", "2");
    }

    @Test
    public void testNoTabCompleteWithError() {
        AssertionUtils.with(new CommandWithError())
                .assertTabCompletion(new String[]{}, "0", "1", "2", "3")
                .assertTabCompletion(new String[]{}, "0", "1", "2", "b");
    }
}
