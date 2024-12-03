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

package de.steamwar.command.tests.annotations.errormessage;

import de.steamwar.AssertionUtils;
import de.steamwar.command.annotations.ErrorMessage;
import de.steamwar.command.annotations.Register;
import de.steamwar.command.impl.ExecutionIdentifier;
import org.junit.Test;

import java.util.Arrays;

@Deprecated
public class AllowEASTest {

    public static class GreedyCommand {

        @Register
        public void genericCommand(String sender, @ErrorMessage(value = "Empty array", allowEAs = false) String... args) {
            throw new ExecutionIdentifier(Arrays.toString(args));
        }
    }

    public static class NonGreedyCommand {

        @Register
        public void genericCommand(String sender, @ErrorMessage(value = "Empty array", allowEAs = false) String[] args) {
            throw new ExecutionIdentifier(Arrays.toString(args));
        }
    }

    @Test
    public void testExecuteGreedy() {
        AssertionUtils.with(new GreedyCommand())
                .assertExecute("[0]", "0")
                .assertExecute("[0, 1]", "0", "1")
                .assertExecute("Empty array");
    }

    @Test
    public void testExecuteNonGreedy() {
        AssertionUtils.with(new NonGreedyCommand())
                .assertExecute("[0]", "0")
                .assertExecute("[0, 1]", "0", "1")
                .assertExecute("Empty array");
    }
}
