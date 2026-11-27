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
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

/**
 * Build step of the mixins Gradle plugin: applies the compiled mixins of a module to its library jars (Minecraft,
 * Paper API), so the main code compiles against what the mixins add, and writes the index the agent reads
 * (see {@link MixinLoader}).
 * <p>
 * Usage: {@code java -jar Mixins.jar <mixin classes dir> <index file> [<library jar> <output jar>]...}
 */
public final class MixinTool {
    private MixinTool() {
        throw new IllegalStateException("Utility class");
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 2 || args.length % 2 != 0) {
            System.err.println("Usage: MixinTool <mixin classes dir> <index file> [<library jar> <output jar>]...");
            System.exit(1);
        }

        try {
            run(Path.of(args[0]), Path.of(args[1]), Arrays.asList(args).subList(2, args.length));
        } catch (MixinException e) {
            System.err.println("Mixin error: " + e.getMessage());
            System.exit(1);
        }
    }

    private static void run(Path mixinDirectory, Path index, List<String> jars) throws IOException {
        List<ClassNode> mixins = new ArrayList<>();
        Set<String> otherClasses = new TreeSet<>();
        if (Files.isDirectory(mixinDirectory)) {
            try (Stream<Path> files = Files.walk(mixinDirectory)) {
                for (Path file : files.filter(f -> f.toString().endsWith(".class")).toList()) {
                    String fileName = file.getFileName().toString();
                    if (fileName.equals("module-info.class") || fileName.equals("package-info.class")) continue;

                    ClassNode node = new ClassNode();
                    new ClassReader(Files.readAllBytes(file)).accept(node, ClassReader.EXPAND_FRAMES);
                    if (MixinApplier.isMixin(node)) {
                        mixins.add(node);
                    } else {
                        otherClasses.add(node.name);
                    }
                }
            }
        }
        checkReferences(mixins, otherClasses);

        MixinApplier applier = mixins.isEmpty() ? null : new MixinApplier(mixins, true, true);
        Set<String> applied = new HashSet<>();
        for (int i = 0; i < jars.size(); i += 2) {
            Path input = Path.of(jars.get(i));
            Path output = Path.of(jars.get(i + 1));
            Files.createDirectories(output.getParent());
            Files.copy(input, output, StandardCopyOption.REPLACE_EXISTING);
            if (applier == null) continue;

            try (FileSystem fs = FileSystems.newFileSystem(output)) {
                for (String target : applier.targets()) {
                    Path classFile = fs.getPath(target + ".class");
                    if (!Files.exists(classFile)) continue;
                    Files.write(classFile, applier.apply(Files.readAllBytes(classFile)));
                    applied.add(target);
                    System.out.println("  Mixed: " + target);
                }
            }
        }

        Files.deleteIfExists(index);
        if (applier == null) return;

        Set<String> missing = new TreeSet<>(applier.targets());
        missing.removeAll(applied);
        if (!missing.isEmpty()) {
            throw new MixinException("Mixin targets not found in the library jars: " + String.join(", ", missing));
        }
        if (!applier.fingerprintProblems().isEmpty()) {
            throw new MixinException("since fingerprints of " + applier.fingerprintProblems().size() + " mixin changes need an update:\n  " + String.join("\n  ", applier.fingerprintProblems()));
        }

        Files.createDirectories(index.getParent());
        Files.write(index, (String.join("\n", applier.mixinNames()) + "\n").getBytes(StandardCharsets.UTF_8));
        System.out.println("Applied " + applier.mixinNames().size() + " mixins to " + applied.size() + " classes.");
    }

    /**
     * Mixin code runs in the target's class loader, which cannot see plugin classes. Classes of the main source set
     * are not on the mixin classpath anyway, so only the other classes of the mixin source set have to be checked.
     */
    static void checkReferences(List<ClassNode> mixins, Set<String> otherClasses) {
        List<String> errors = new ArrayList<>();
        for (ClassNode mixin : mixins) {
            Set<String> referenced = new TreeSet<>();
            mixin.accept(new ClassRemapper(new ClassNode(), new Remapper() {
                @Override
                public String map(String internalName) {
                    referenced.add(internalName);
                    return internalName;
                }
            }));
            referenced.retainAll(otherClasses);
            for (String name : referenced) {
                errors.add(mixin.name.replace('/', '.') + " uses " + name.replace('/', '.') + ", but only mixins of the mixin source set end up in the target (no inner, anonymous or helper classes)");
            }
        }
        if (!errors.isEmpty()) throw new MixinException(String.join("\n", errors));
    }
}
