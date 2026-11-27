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

import de.steamwar.mixin.applier.MixinApplier;
import de.steamwar.mixin.applier.MixinException;
import de.steamwar.mixin.fixture.valid.PacketMixin;
import de.steamwar.mixin.fixture.valid.ServerMixin;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static de.steamwar.mixin.Fixtures.bytes;
import static org.junit.Assert.*;

public class MixinLoaderTest {

    private static final String PACKET_MIXIN = PacketMixin.class.getName().replace('.', '/');

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void noIndexNoMixins() throws IOException {
        assertNull(MixinLoader.load(List.of(jar("plain.jar", null, null))));
    }

    @Test
    public void sameMixinInTwoJarsIsLoadedOnce() throws IOException {
        byte[] mixin = bytes(PacketMixin.class);
        MixinApplier applier = MixinLoader.load(List.of(jar("a.jar", PACKET_MIXIN, mixin), jar("b.jar", PACKET_MIXIN, mixin)));
        assertNotNull(applier);
        assertEquals(Set.of(PACKET_MIXIN), applier.mixinNames());
    }

    @Test
    public void differentVersionsOfAMixinFail() throws IOException {
        List<Path> jars = List.of(jar("a.jar", PACKET_MIXIN, bytes(PacketMixin.class)), jar("b.jar", PACKET_MIXIN, bytes(ServerMixin.class)));
        MixinException e = assertThrows(MixinException.class, () -> MixinLoader.load(jars));
        assertTrue(e.getMessage(), e.getMessage().contains("Different versions of mixin"));
    }

    @Test
    public void listedMixinMissingFromJarFails() throws IOException {
        List<Path> jars = List.of(jar("a.jar", PACKET_MIXIN, null));
        MixinException e = assertThrows(MixinException.class, () -> MixinLoader.load(jars));
        assertTrue(e.getMessage(), e.getMessage().contains("which is not in the jar"));
    }

    private Path jar(String name, String mixin, byte[] classBytes) throws IOException {
        Path jar = folder.getRoot().toPath().resolve(name);
        try (OutputStream out = Files.newOutputStream(jar); ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("plugin.yml"));
            zip.write("name: test\n".getBytes(StandardCharsets.UTF_8));
            if (mixin != null) {
                zip.putNextEntry(new ZipEntry(MixinLoader.INDEX_DIRECTORY + "test.list"));
                zip.write((mixin + "\n").getBytes(StandardCharsets.UTF_8));
            }
            if (classBytes != null) {
                zip.putNextEntry(new ZipEntry(mixin + ".class"));
                zip.write(classBytes);
            }
        }
        return jar;
    }
}
