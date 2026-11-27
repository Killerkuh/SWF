/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2026 SteamWar.de-Serverteam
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

package de.steamwar;

import de.steamwar.mixin.applier.MixinException;
import de.steamwar.mixin.fixture.invalid.HelperReferenceMixin;
import de.steamwar.mixin.fixture.valid.ServerMixin;
import org.junit.Test;

import java.util.Set;

import static de.steamwar.mixin.Fixtures.nodes;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class MixinToolTest {

    @Test
    public void helperClassesAreRejected() {
        MixinException e = assertThrows(MixinException.class, () -> MixinTool.checkReferences(nodes(HelperReferenceMixin.class), Set.of("de/steamwar/mixin/fixture/invalid/Helper")));
        assertTrue(e.getMessage(), e.getMessage().contains("uses de.steamwar.mixin.fixture.invalid.Helper"));
    }

    @Test
    public void mixinsWithoutHelpersPass() {
        MixinTool.checkReferences(nodes(ServerMixin.class), Set.of("de/steamwar/mixin/fixture/invalid/Helper"));
    }
}
