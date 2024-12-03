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

package de.steamwar.command.tests.annotations.register;

import de.steamwar.AssertionUtils;
import de.steamwar.command.annotations.Register;
import org.junit.Test;

public class NoTabCompleteTest {

    public static class SubCommand {

        @Register(value = "test", noTabComplete = true)
        public void genericCommand(String s) {
        }
    }

    public static class ArgumentCommand {

        @Register(noTabComplete = true)
        public void genericCommand(String sender, boolean b) {
        }
    }

    @Test
    public void testTabCompletionSub() {
        AssertionUtils.with(new SubCommand())
                .assertTabCompletion(new String[]{}, "t");
    }

    @Test
    public void testTabCompletionArgument() {
        AssertionUtils.with(new ArgumentCommand())
                .assertTabCompletion(new String[]{}, "");
    }
}
