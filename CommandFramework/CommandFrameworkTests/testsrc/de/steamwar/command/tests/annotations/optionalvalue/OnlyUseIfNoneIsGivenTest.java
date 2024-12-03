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

package de.steamwar.command.tests.annotations.optionalvalue;

import de.steamwar.AssertionUtils;
import de.steamwar.command.annotations.OptionalValue;
import de.steamwar.command.annotations.Register;
import de.steamwar.command.impl.ExecutionIdentifier;
import org.junit.Test;

public class OnlyUseIfNoneIsGivenTest {

    public static class Command {

        @Register
        public void genericCommand(String sender, @OptionalValue(value = "0", onlyUINIG = true) int i, @OptionalValue(value = "true") boolean b) {
            throw new ExecutionIdentifier(i + " " + b);
        }
    }

    @Test
    public void testExecute() {
        AssertionUtils.with(new Command())
                .assertExecute("1 false", "1", "false")
                .assertExecute("0 true")
                .assertExecute("10 false", "10", "false")
                .assertExecute("10 true", "10")
                .assertExecute("10 true", "10", "true");
    }

    @Test
    public void testNoExecute() {
        AssertionUtils.with(new Command())
                .assertNoExecute("true");
    }

    @Test
    public void testTabComplete() {
        AssertionUtils.with(new Command())
                .assertTabCompletion(new String[]{"0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "-"}, "")
                .assertTabCompletion(new String[]{"true", "false"}, "0", "");
    }
}
