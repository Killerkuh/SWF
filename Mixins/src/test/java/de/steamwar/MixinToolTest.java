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
import de.steamwar.mixin.fixture.servertype.*;
import de.steamwar.mixin.fixture.valid.ServerMixin;
import org.junit.Test;
import org.objectweb.asm.tree.ClassNode;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static de.steamwar.mixin.Fixtures.node;
import static de.steamwar.mixin.Fixtures.nodes;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class MixinToolTest {

    @Test
    public void helperClassesAreRejected() {
        MixinException e = assertThrows(MixinException.class, () -> MixinTool.checkReferences(nodes(HelperReferenceMixin.class), List.of(), Set.of("de/steamwar/mixin/fixture/invalid/Helper")));
        assertTrue(e.getMessage(), e.getMessage().contains("uses de.steamwar.mixin.fixture.invalid.Helper"));
    }

    @Test
    public void mixinsWithoutHelpersPass() {
        MixinTool.checkReferences(nodes(ServerMixin.class), List.of(), Set.of("de/steamwar/mixin/fixture/invalid/Helper"));
    }

    @Test
    public void mixinsMayUseServerTypes() {
        MixinTool.checkReferences(nodes(ListenerMixin.class), nodes(PushListener.class, PushListener.Result.class), Set.of());
    }

    @Test
    public void serverTypesCannotUsePlainClasses() {
        String helper = "de/steamwar/mixin/fixture/servertype/PlainHelper";
        MixinException e = assertThrows(MixinException.class, () -> MixinTool.checkReferences(List.of(), nodes(HelperUsingType.class), Set.of(helper)));
        assertTrue(e.getMessage(), e.getMessage().contains("@ServerType " + HelperUsingType.class.getName() + " uses de.steamwar.mixin.fixture.servertype.PlainHelper, which is not a @ServerType"));
    }

    @Test
    public void serverTypesCannotUseMixins() {
        MixinException e = assertThrows(MixinException.class, () -> MixinTool.checkReferences(nodes(ListenerMixin.class), nodes(MixinUsingType.class), Set.of()));
        assertTrue(e.getMessage(), e.getMessage().contains("uses the mixin " + ListenerMixin.class.getName()));
    }

    @Test
    public void nestedTypesOfServerTypesAreServerTypes() {
        Map<String, ClassNode> classes = Map.of(
                PushListener.class.getName().replace('.', '/'), node(PushListener.class),
                PushListener.Result.class.getName().replace('.', '/'), node(PushListener.Result.class),
                ListenerMixin.class.getName().replace('.', '/'), node(ListenerMixin.class));
        assertTrue(MixinTool.isServerType(node(PushListener.Result.class), classes));
        assertFalse(MixinTool.isServerType(node(ListenerMixin.class), classes));
    }
}
