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

package de.steamwar.command.tests.annotations.tabfilter;

import de.steamwar.AssertionUtils;
import de.steamwar.command.annotations.Register;
import de.steamwar.command.annotations.TabFilter;
import de.steamwar.command.annotations.TabFilterType;
import de.steamwar.command.impl.ExecutionIdentifier;
import org.junit.Test;

public class TabFilterNoneTest {

    public static class Command {

        @Register
        public void test(String sender, @TabFilter(TabFilterType.NONE) int i) {
            throw new ExecutionIdentifier(i + "");
        }
    }

    @Test
    public void testExecuteValid() {
        AssertionUtils.with(new Command())
                .assertExecute("0", "0")
                .assertExecute("1", "1")
                .assertExecute("-1", "-1")
                .assertExecute(Integer.MIN_VALUE + "", Integer.MIN_VALUE + "")
                .assertExecute(Integer.MAX_VALUE + "", Integer.MAX_VALUE + "");
    }

    @Test
    public void testExecuteInvalid() {
        AssertionUtils.with(new Command())
                .assertNoExecute("invalid")
                .assertNoExecute("-")
                .assertNoExecute("0.0")
                .assertNoExecute("-0.0")
                .assertNoExecute(Integer.MIN_VALUE + "0")
                .assertNoExecute(Integer.MAX_VALUE + "0");
    }

    @Test
    public void testTabCompletionValid() {
        AssertionUtils.with(new Command())
                .assertTabCompletion(new String[]{"0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "-"}, "")
                .assertTabCompletion(new String[]{"0", "1", "2", "3", "4", "5", "6", "7", "8", "9"}, "0")
                .assertTabCompletion(new String[]{"1", "10", "11", "12", "13", "14", "15", "16", "17", "18", "19"}, "1")
                .assertTabCompletion(new String[]{"0", "-1", "-2", "-3", "-4", "-5", "-6", "-7", "-8", "-9"}, "-")
                .assertTabCompletion(new String[]{"-1", "-10", "-11", "-12", "-13", "-14", "-15", "-16", "-17", "-18", "-19"}, "-1")
                .assertTabCompletion(new String[]{"0", "-1", "-2", "-3", "-4", "-5", "-6", "-7", "-8", "-9"}, "-0")
                .assertTabCompletion(new String[]{"1", "10", "11", "12", "13", "14", "15", "16", "17", "18", "19"}, "01");
    }

    @Test
    public void testTabCompletionInvalid() {
        AssertionUtils.with(new Command())
                .assertTabCompletion(new String[]{}, "NaN")
                .assertTabCompletion(new String[]{}, "a")
                .assertTabCompletion(new String[]{}, "Hello");
    }
}
