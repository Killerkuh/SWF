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
import de.steamwar.mixin.fixture.target.Server;
import de.steamwar.mixin.fixture.upstream.DownstreamMixin;
import de.steamwar.mixin.fixture.upstream.UpstreamMixin;
import de.steamwar.mixin.fixture.valid.ServerMixin;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static de.steamwar.mixin.Fixtures.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class MixinToolTest {

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void upstreamMixinsAreAppliedWithTheOwnOnes() throws IOException, ReflectiveOperationException {
        Path root = folder.getRoot().toPath();
        MixinTool.Upstream upstream = upstream(root);
        Path library = library(root);

        Path index = root.resolve("index/steamwar-mixins/downstream.list");
        MixinTool.Module module = new MixinTool.Module(classes(root.resolve("downstream"), DownstreamMixin.class), index, root.resolve("mixed/server-types.jar"));
        Path mixed = root.resolve("mixed/server-mixed.jar");
        MixinTool.run(module, List.of(upstream), List.of(library.toString(), mixed.toString()));

        // UpstreamMixin first, although DownstreamMixin sorts before it by name
        assertEquals(11, call(define(Server.class, serverClass(mixed)), "steamwar$next"));
        // The index only lists the own mixins, upstream ones come with their own plugin
        assertEquals(List.of(name(DownstreamMixin.class)), Files.readAllLines(index));
        assertEquals("1", Files.readString(MixinLoader.levelIndex(index)).strip());
        assertFalse(Files.exists(root.resolve("mixed/server-types.jar")));
    }

    @Test
    public void onlyUpstreamMixinsWriteNoIndex() throws IOException, ReflectiveOperationException {
        Path root = folder.getRoot().toPath();
        Path mixed = root.resolve("upstream-mixed/server-mixed.jar");
        MixinTool.run(null, List.of(upstream(root)), List.of(library(root).toString(), mixed.toString()));
        assertEquals(10, get(define(Server.class, serverClass(mixed)), "steamwar$counter"));
    }

    @Test
    public void withoutMixinsNoMixedJarsAreWritten() throws IOException {
        Path root = folder.getRoot().toPath();
        Path mixed = root.resolve("mixed/server-mixed.jar");
        Files.createDirectories(mixed.getParent());
        Files.writeString(mixed, "stale");
        MixinTool.run(null, List.of(), List.of(library(root).toString(), mixed.toString()));
        assertFalse(Files.exists(mixed));
    }

    private static MixinTool.Upstream upstream(Path root) throws IOException {
        Path index = root.resolve("upstream-index/steamwar-mixins/upstream.list");
        Files.createDirectories(index.getParent());
        Files.writeString(index, name(UpstreamMixin.class) + "\n");
        return new MixinTool.Upstream(classes(root.resolve("upstream"), UpstreamMixin.class), index);
    }

    private static Path classes(Path dir, Class<?> type) throws IOException {
        Path file = dir.resolve(name(type) + ".class");
        Files.createDirectories(file.getParent());
        Files.write(file, bytes(type));
        return dir;
    }

    private static Path library(Path root) throws IOException {
        Path jar = root.resolve("server.jar");
        try (OutputStream out = Files.newOutputStream(jar); ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry(name(Server.class) + ".class"));
            zip.write(bytes(Server.class));
        }
        return jar;
    }

    private static byte[] serverClass(Path jar) throws IOException {
        try (FileSystem fs = FileSystems.newFileSystem(jar)) {
            return Files.readAllBytes(fs.getPath(name(Server.class) + ".class"));
        }
    }

    private static String name(Class<?> type) {
        return type.getName().replace('.', '/');
    }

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
