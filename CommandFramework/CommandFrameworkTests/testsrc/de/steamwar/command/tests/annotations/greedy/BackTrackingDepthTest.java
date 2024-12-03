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

package de.steamwar.command.tests.annotations.greedy;

import de.steamwar.AssertionUtils;
import de.steamwar.command.annotations.ArrayLength;
import de.steamwar.command.annotations.Greedy;
import de.steamwar.command.annotations.Register;
import de.steamwar.command.impl.ExecutionIdentifier;
import org.junit.Test;

import java.util.Arrays;

public class BackTrackingDepthTest {

    public static class CommandDepth1 {

        @Register
        public void genericCommand(String sender, @Greedy(backTrackingDepth = 1) int[] args_1, @ArrayLength(min = 2) int[] args_2) {
            throw new ExecutionIdentifier(Arrays.toString(args_1) + " " + Arrays.toString(args_2));
        }
    }

    public static class CommandDepth2 {

        @Register
        public void genericCommand(String sender, @Greedy(backTrackingDepth = 2) int[] args_1, @ArrayLength(min = 2) int[] args_2) {
            throw new ExecutionIdentifier(Arrays.toString(args_1) + " " + Arrays.toString(args_2));
        }
    }

    @Test
    public void testDepth1NoExecute() {
        AssertionUtils.with(new CommandDepth1())
                .assertNoExecute("0")
                .assertNoExecute()
                .assertNoExecute("0", "1", "2");
    }

    @Test
    public void testDepth2Execute() {
        AssertionUtils.with(new CommandDepth2())
                .assertExecute("[0, 1] [2, 3]", "0", "1", "2", "3")
                .assertExecute("[0, 1, 2] [3, 4]", "0", "1", "2", "3", "4")
                .assertExecute("[] [0, 1]", "0", "1");
    }

    @Test
    public void testDepth2NoExecute() {
        AssertionUtils.with(new CommandDepth2())
                .assertNoExecute("0")
                .assertNoExecute();
    }
}
