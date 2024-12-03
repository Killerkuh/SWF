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

package de.steamwar.command.tests.annotations.unique;

import de.steamwar.AssertionUtils;
import de.steamwar.command.annotations.Greedy;
import de.steamwar.command.annotations.Register;
import de.steamwar.command.annotations.Unique;
import de.steamwar.command.impl.ExecutionIdentifier;
import org.junit.Test;

import java.util.Arrays;

public class GreedyUniqueTest {

    public static class Command {

        @Register
        public void genericCommand(String sender, @Greedy @Unique int[] args) {
            throw new ExecutionIdentifier(Arrays.toString(args));
        }
    }

    @Test
    public void testExecute() {
        AssertionUtils.with(new Command())
                .assertExecute("[0, 1, 2]", "0", "1", "2")
                .assertExecute("[0, 1]", "0", "1")
                .assertExecute("[0]", "0")
                .assertExecute("[]");
    }

    @Test
    public void testNoExecute() {
        AssertionUtils.with(new Command())
                .assertNoExecute("0", "1", "2", "2")
                .assertNoExecute("0", "1", "1", "2")
                .assertNoExecute("0", "0", "1", "2");
    }

    @Test
    public void testTabCompletion() {
        AssertionUtils.with(new Command())
                .assertTabCompletion(new String[]{"0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "-"}, "")
                .assertTabCompletion(new String[]{"1", "2", "3", "4", "5", "6", "7", "8", "9", "-"}, "0", "")
                .assertTabCompletion(new String[]{"2", "3", "4", "5", "6", "7", "8", "9", "-"}, "0", "1", "")
                .assertTabCompletion(new String[]{"3", "4", "5", "6", "7", "8", "9", "-"}, "0", "1", "2", "")
                .assertTabCompletion(new String[]{"4", "5", "6", "7", "8", "9", "-"}, "0", "1", "2", "3", "")
                .assertTabCompletion(new String[]{"5", "6", "7", "8", "9", "-"}, "0", "1", "2", "3", "4", "")
                .assertTabCompletion(new String[]{"6", "7", "8", "9", "-"}, "0", "1", "2", "3", "4", "5", "")
                .assertTabCompletion(new String[]{"7", "8", "9", "-"}, "0", "1", "2", "3", "4", "5", "6", "")
                .assertTabCompletion(new String[]{"8", "9", "-"}, "0", "1", "2", "3", "4", "5", "6", "7", "")
                .assertTabCompletion(new String[]{"9", "-"}, "0", "1", "2", "3", "4", "5", "6", "7", "8", "")
                .assertTabCompletion(new String[]{"-"}, "0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "");
    }
}
