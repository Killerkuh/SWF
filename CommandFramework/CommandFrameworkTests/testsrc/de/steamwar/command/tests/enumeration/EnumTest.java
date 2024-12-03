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

package de.steamwar.command.tests.enumeration;

import de.steamwar.AssertionUtils;
import de.steamwar.command.annotations.Register;
import de.steamwar.command.impl.ExecutionIdentifier;
import org.junit.Test;

public class EnumTest {

    public static class Command {

        @Register
        public void genericCommand(String sender, TestEnum value) {
            throw new ExecutionIdentifier(value + "");
        }
    }

    public enum TestEnum {
        MONDAY,
        TUESDAY,
        WEDNESDAY,
        THURSDAY,
        FRIDAY,
        SATURDAY,
        SUNDAY
    }

    @Test
    public void testExecuteValid() {
        AssertionUtils.with(new Command())
                .assertExecute("MONDAY", "MONDAY")
                .assertExecute("MONDAY", "monday")
                .assertExecute("TUESDAY", "TUESDAY")
                .assertExecute("TUESDAY", "tUeSdAY")
                .assertExecute("WEDNESDAY", "WEDNESDAY")
                .assertExecute("WEDNESDAY", "wedNesDay")
                .assertExecute("THURSDAY", "THURSDAY")
                .assertExecute("THURSDAY", "THURSDAY")
                .assertExecute("THURSDAY", "THuRSdAY")
                .assertExecute("FRIDAY", "FRIDAY")
                .assertExecute("FRIDAY", "FRidAY")
                .assertExecute("SATURDAY", "SATURDAY")
                .assertExecute("SATURDAY", "SaTuRDaY")
                .assertExecute("SUNDAY", "SUNDAY")
                .assertExecute("SUNDAY", "SUnDAY");
    }

    @Test
    public void testExecuteInvalid() {
        AssertionUtils.with(new Command())
                .assertNoExecute("m")
                .assertNoExecute("mon")
                .assertNoExecute("monday2")
                .assertNoExecute("0Monday");
    }

    @Test
    public void testTabCompletionsValid() {
        AssertionUtils.with(new Command())
                .assertTabCompletion(new String[]{"MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"}, "")
                .assertTabCompletion(new String[]{"MONDAY"}, "m")
                .assertTabCompletion(new String[]{"TUESDAY", "THURSDAY"}, "t")
                .assertTabCompletion(new String[]{"TUESDAY"}, "tu")
                .assertTabCompletion(new String[]{"THURSDAY"}, "th")
                .assertTabCompletion(new String[]{"WEDNESDAY"}, "w")
                .assertTabCompletion(new String[]{"FRIDAY"}, "f")
                .assertTabCompletion(new String[]{"SATURDAY", "SUNDAY"}, "s")
                .assertTabCompletion(new String[]{"SATURDAY"}, "sa")
                .assertTabCompletion(new String[]{"SUNDAY"}, "su");
    }

    @Test
    public void testTabCompletionsInvalid() {
        AssertionUtils.with(new Command())
                .assertTabCompletion(new String[]{}, "mu")
                .assertTabCompletion(new String[]{}, "m0")
                .assertTabCompletion(new String[]{}, "tuel")
                .assertTabCompletion(new String[]{}, "tes");
    }
}
