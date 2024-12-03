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
import de.steamwar.command.OptionEnum;
import de.steamwar.command.annotations.Register;
import de.steamwar.command.impl.ExecutionIdentifier;
import org.junit.Test;

public class OptionEnumTest {

    public static class SingleCommand {

        @Register
        public void genericCommand(String sender, TestEnum value1) {
            throw new ExecutionIdentifier(value1 + "");
        }
    }

    public static class MultiCommand {

        @Register
        public void genericCommand(String sender, TestEnum value1, TestEnum value2) {
            throw new ExecutionIdentifier(value1 + ":" + value2);
        }
    }

    public enum TestEnum implements OptionEnum<TestEnum> {
        MONDAY,
        TUESDAY,
        WEDNESDAY,
        THURSDAY,
        FRIDAY,
        SATURDAY,
        SUNDAY;


        @Override
        public TestEnum[] getRemoved() {
            return new TestEnum[]{
                    MONDAY,
                    TUESDAY
            };
        }
    }

    @Test
    public void testExecuteSingleValid() {
        AssertionUtils.with(new SingleCommand())
                .assertExecute("MONDAY", "-monday")
                .assertExecute("TUESDAY", "-tuesday")
                .assertExecute("WEDNESDAY", "-wednesday")
                .assertExecute("THURSDAY", "-thursday")
                .assertExecute("FRIDAY", "-friday")
                .assertExecute("SATURDAY", "-saturday")
                .assertExecute("SUNDAY", "-sunday");
    }


    @Test
    public void testExecuteSingleInvalid() {
        AssertionUtils.with(new SingleCommand())
                .assertNoExecute("-m")
                .assertNoExecute("-mon")
                .assertNoExecute("-monday2")
                .assertNoExecute("-0Monday");
    }

    @Test
    public void testTabCompletionsSingleValid() {
        AssertionUtils.with(new SingleCommand())
                .assertTabCompletion(new String[]{"-monday", "-tuesday", "-wednesday", "-thursday", "-friday", "-saturday", "-sunday"}, "")
                .assertTabCompletion(new String[]{"-monday", "-tuesday", "-wednesday", "-thursday", "-friday", "-saturday", "-sunday"}, "-")
                .assertTabCompletion(new String[]{"-monday"}, "-m")
                .assertTabCompletion(new String[]{"-tuesday", "-thursday"}, "-t")
                .assertTabCompletion(new String[]{"-tuesday"}, "-tu")
                .assertTabCompletion(new String[]{"-thursday"}, "-th")
                .assertTabCompletion(new String[]{"-wednesday"}, "-w")
                .assertTabCompletion(new String[]{"-friday"}, "-f")
                .assertTabCompletion(new String[]{"-saturday", "-sunday"}, "-s")
                .assertTabCompletion(new String[]{"-saturday"}, "-sa")
                .assertTabCompletion(new String[]{"-sunday"}, "-su");
    }

    @Test
    public void testTabCompletionsSingleInvalid() {
        AssertionUtils.with(new SingleCommand())
                .assertTabCompletion(new String[]{}, "-mu")
                .assertTabCompletion(new String[]{}, "-m0")
                .assertTabCompletion(new String[]{}, "-tuel")
                .assertTabCompletion(new String[]{}, "-tes");
    }

    @Test
    public void testExecuteMultiValid() {
        AssertionUtils.with(new MultiCommand())
                .assertExecute("MONDAY:WEDNESDAY", "-monday", "-wednesday")
                .assertExecute("MONDAY:THURSDAY", "-monday", "-thursday")
                .assertExecute("MONDAY:FRIDAY", "-monday", "-friday")
                .assertExecute("MONDAY:SATURDAY", "-monday", "-saturday")
                .assertExecute("MONDAY:SUNDAY", "-monday", "-sunday")
                .assertExecute("TUESDAY:WEDNESDAY", "-tuesday", "-wednesday")
                .assertExecute("TUESDAY:THURSDAY", "-tuesday", "-thursday")
                .assertExecute("TUESDAY:FRIDAY", "-tuesday", "-friday")
                .assertExecute("TUESDAY:SATURDAY", "-tuesday", "-saturday")
                .assertExecute("TUESDAY:SUNDAY", "-tuesday", "-sunday")
                .assertExecute("WEDNESDAY:THURSDAY", "-wednesday", "-thursday")
                .assertExecute("WEDNESDAY:FRIDAY", "-wednesday", "-friday")
                .assertExecute("WEDNESDAY:SATURDAY", "-wednesday", "-saturday")
                .assertExecute("WEDNESDAY:SUNDAY", "-wednesday", "-sunday")
                .assertExecute("THURSDAY:WEDNESDAY", "-thursday", "-wednesday")
                .assertExecute("THURSDAY:FRIDAY", "-thursday", "-friday")
                .assertExecute("THURSDAY:SATURDAY", "-thursday", "-saturday")
                .assertExecute("THURSDAY:SUNDAY", "-thursday", "-sunday")
                .assertExecute("FRIDAY:WEDNESDAY", "-friday", "-wednesday")
                .assertExecute("FRIDAY:THURSDAY", "-friday", "-thursday")
                .assertExecute("FRIDAY:SATURDAY", "-friday", "-saturday")
                .assertExecute("FRIDAY:SUNDAY", "-friday", "-sunday")
                .assertExecute("SATURDAY:WEDNESDAY", "-saturday", "-wednesday")
                .assertExecute("SATURDAY:THURSDAY", "-saturday", "-thursday")
                .assertExecute("SATURDAY:FRIDAY", "-saturday", "-friday")
                .assertExecute("SATURDAY:SUNDAY", "-saturday", "-sunday")
                .assertExecute("SUNDAY:WEDNESDAY", "-sunday", "-wednesday")
                .assertExecute("SUNDAY:THURSDAY", "-sunday", "-thursday")
                .assertExecute("SUNDAY:FRIDAY", "-sunday", "-friday")
                .assertExecute("SUNDAY:SATURDAY", "-sunday", "-saturday");
    }

    @Test
    public void testExecuteMultiInvalid() {
        AssertionUtils.with(new MultiCommand())
                .assertNoExecute("-monday", "-monday")
                .assertNoExecute("-monday", "-tuesday")
                .assertNoExecute("-tuesday", "-monday")
                .assertNoExecute("-tuesday", "-tuesday")
                .assertNoExecute("-wednesday", "-monday")
                .assertNoExecute("-wednesday", "-tuesday")
                .assertNoExecute("-wednesday", "-wednesday")
                .assertNoExecute("-thursday", "-monday")
                .assertNoExecute("-thursday", "-tuesday")
                .assertNoExecute("-thursday", "-thursday")
                .assertNoExecute("-friday", "-monday")
                .assertNoExecute("-friday", "-tuesday")
                .assertNoExecute("-friday", "-friday")
                .assertNoExecute("-saturday", "-monday")
                .assertNoExecute("-saturday", "-tuesday")
                .assertNoExecute("-saturday", "-saturday")
                .assertNoExecute("-sunday", "-monday")
                .assertNoExecute("-sunday", "-tuesday")
                .assertNoExecute("-sunday", "-sunday");
    }

    @Test
    public void testTabCompletionsMultiValid() {
        AssertionUtils.with(new MultiCommand())
                .assertTabCompletion(new String[]{"-wednesday", "-thursday", "-friday", "-saturday", "-sunday"}, "-monday", "")
                .assertTabCompletion(new String[]{"-wednesday", "-thursday", "-friday", "-saturday", "-sunday"}, "-monday", "-")
                .assertTabCompletion(new String[]{"-wednesday", "-friday", "-saturday", "-sunday"}, "-thursday", "")
                .assertTabCompletion(new String[]{"-wednesday", "-friday", "-saturday", "-sunday"}, "-thursday", "-")
                .assertTabCompletion(new String[]{"-wednesday"}, "-thursday", "-w")
                .assertTabCompletion(new String[]{"-friday"}, "-thursday", "-f")
                .assertTabCompletion(new String[]{"-saturday", "-sunday"}, "-thursday", "-s")
                .assertTabCompletion(new String[]{"-saturday"}, "-thursday", "-sa")
                .assertTabCompletion(new String[]{"-sunday"}, "-thursday", "-su");
    }

    @Test
    public void testTabCompletionsMultiInvalid() {
        AssertionUtils.with(new MultiCommand())
                .assertTabCompletion(new String[]{}, "-monday", "-m")
                .assertTabCompletion(new String[]{}, "-monday", "-tu")
                .assertTabCompletion(new String[]{}, "-tuesday", "-m")
                .assertTabCompletion(new String[]{}, "-tuesday", "-tu")
                .assertTabCompletion(new String[]{}, "-wednesday", "-m")
                .assertTabCompletion(new String[]{}, "-wednesday", "-tu")
                .assertTabCompletion(new String[]{}, "-wednesday", "-w")
                .assertTabCompletion(new String[]{}, "-thursday", "-m")
                .assertTabCompletion(new String[]{}, "-thursday", "-tu")
                .assertTabCompletion(new String[]{}, "-thursday", "-th")
                .assertTabCompletion(new String[]{}, "-friday", "-m")
                .assertTabCompletion(new String[]{}, "-friday", "-tu")
                .assertTabCompletion(new String[]{}, "-friday", "-f")
                .assertTabCompletion(new String[]{}, "-saturday", "-m")
                .assertTabCompletion(new String[]{}, "-saturday", "-tu")
                .assertTabCompletion(new String[]{}, "-saturday", "-sa")
                .assertTabCompletion(new String[]{}, "-sunday", "-m")
                .assertTabCompletion(new String[]{}, "-sunday", "-tu")
                .assertTabCompletion(new String[]{}, "-sunday", "-su");
    }
}
