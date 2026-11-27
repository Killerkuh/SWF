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
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;
import java.util.logging.Logger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Reads the mixins of the plugin jars. The build (MixinTool) writes an index per module to
 * {@code steamwar-mixins/<module>.list}, one mixin class per line, so the agent does not have to scan every class.
 */
public final class MixinLoader {
    private MixinLoader() {
        throw new IllegalStateException("Utility class");
    }

    public static final String INDEX_DIRECTORY = "steamwar-mixins/";

    private static final Logger LOG = Logger.getLogger("MixinAgent");

    /**
     * @return the applier for all mixins, or null if there are none
     */
    public static MixinApplier load(List<Path> jars) {
        Map<String, byte[]> mixins = new TreeMap<>();
        Map<String, Path> origins = new HashMap<>();

        for (Path jar : jars) {
            try (ZipFile zip = new ZipFile(jar.toFile())) {
                Enumeration<? extends ZipEntry> entries = zip.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry entry = entries.nextElement();
                    if (entry.isDirectory() || !entry.getName().startsWith(INDEX_DIRECTORY) || !entry.getName().endsWith(".list")) continue;

                    for (String name : readLines(zip, entry)) {
                        ZipEntry classEntry = zip.getEntry(name + ".class");
                        if (classEntry == null) {
                            throw new MixinException(jar.getFileName() + ": " + entry.getName() + " lists " + name + ", which is not in the jar");
                        }
                        byte[] bytes;
                        try (InputStream in = zip.getInputStream(classEntry)) {
                            bytes = in.readAllBytes();
                        }

                        // A module shaded into several plugins brings the same mixin several times
                        byte[] existing = mixins.putIfAbsent(name, bytes);
                        if (existing != null && !Arrays.equals(existing, bytes)) {
                            throw new MixinException("Different versions of mixin " + name.replace('/', '.') + " in " + origins.get(name).getFileName() + " and " + jar.getFileName());
                        }
                        origins.putIfAbsent(name, jar);
                    }
                }
            } catch (IOException e) {
                LOG.warning("[Mixin] Failed to read mixins from " + jar.toAbsolutePath() + ": " + e.getMessage());
            }
        }

        if (mixins.isEmpty()) return null;

        List<ClassNode> nodes = new ArrayList<>();
        for (byte[] bytes : mixins.values()) {
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, ClassReader.EXPAND_FRAMES);
            nodes.add(node);
        }
        return new MixinApplier(nodes, false, MixinApplier.Fingerprints.ENFORCE);
    }

    private static List<String> readLines(ZipFile zip, ZipEntry entry) throws IOException {
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(zip.getInputStream(entry), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.strip();
                if (!line.isEmpty()) lines.add(line);
            }
        }
        return lines;
    }
}
