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

import de.steamwar.mixin.ServerType;
import de.steamwar.mixin.applier.MixinApplier;
import de.steamwar.mixin.applier.MixinException;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

/**
 * Build step of the mixins Gradle plugin: applies the compiled mixins of a module and of all modules it builds on to
 * its library jars (Minecraft, Paper API), so the main code compiles against what the mixins add, and writes the
 * indexes the agent reads (see {@link MixinLoader}), also the one of the {@link ServerType}s.
 * <p>
 * The mixins of all modules are applied together and in the same order as on the server, so the mixed jars are what
 * the server runs if it has these plugins.
 * <p>
 * Usage: {@code java -jar Mixins.jar [--mixins <classes dir> <index file>]
 * [--upstream <classes dir> <index file>]... [--mixin-sources <dir>]... [--library-sources <library jar> <sources jar>]...
 * [<library jar> <output jar>]...}
 * <ul>
 *     <li>{@code --mixins}: the mixins and server types of the module, their indexes are written</li>
 *     <li>{@code --upstream}: the compiled mixins and the index of a module this one builds on, also transitively.
 *     The level of the module is the number of these.</li>
 *     <li>{@code --mixin-sources}, {@code --library-sources}: the sources of the mixins and of a library jar. Next to
 *     its output jar goes {@code <output>-sources.jar}, the library sources with the changes of the mixins
 *     ({@link MixinSources}), for the IDE.</li>
 *     <li>Without any mixins no mixed jars are written</li>
 * </ul>
 * After the main code is compiled: {@code java -jar Mixins.jar --check-usages <classes dir>... --indexes <index file>...}
 * fails if the main code uses a mixin class (see {@link #checkUsages}).
 */
public final class MixinTool {
    private MixinTool() {
        throw new IllegalStateException("Utility class");
    }

    private static final String USAGE = "Usage: MixinTool [--mixins <classes dir> <index file>] [--upstream <classes dir> <index file>]... [--mixin-sources <dir>]... [--library-sources <library jar> <sources jar>]... [<library jar> <output jar>]...\n"
            + "       MixinTool --check-usages <classes dir>... --indexes <index file>...";

    /** The own mixins of the module, null if only the mixins of upstream modules are applied */
    record Module(Path classes, Path index) {}

    record Upstream(Path classes, Path index) {}

    /** Sources for the IDE: of the mixins (own and upstream), and of the library jars by their path as given */
    record Sources(List<Path> mixinSourceDirs, Map<String, Path> librarySources) {
        static final Sources NONE = new Sources(List.of(), Map.of());
    }

    public static void main(String[] args) throws IOException {
        if (args.length > 0 && args[0].equals("--check-usages")) {
            int indexes = Arrays.asList(args).indexOf("--indexes");
            if (indexes < 0) {
                System.err.println(USAGE);
                System.exit(1);
            }
            List<Path> classDirs = Arrays.stream(args, 1, indexes).map(Path::of).toList();
            List<Path> indexFiles = Arrays.stream(args, indexes + 1, args.length).map(Path::of).toList();
            try {
                checkUsages(classDirs, indexFiles);
            } catch (MixinException e) {
                System.err.println("Mixin error: " + e.getMessage());
                System.exit(1);
            }
            return;
        }

        Module module = null;
        List<Upstream> upstreams = new ArrayList<>();
        List<String> jars = new ArrayList<>();
        List<Path> mixinSourceDirs = new ArrayList<>();
        Map<String, Path> librarySources = new HashMap<>();
        try {
            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "--mixins" -> {
                        if (module != null) throw new IllegalArgumentException("--mixins given twice");
                        module = new Module(Path.of(args[++i]), Path.of(args[++i]));
                    }
                    case "--upstream" -> upstreams.add(new Upstream(Path.of(args[++i]), Path.of(args[++i])));
                    case "--mixin-sources" -> mixinSourceDirs.add(Path.of(args[++i]));
                    case "--library-sources" -> librarySources.put(args[++i], Path.of(args[++i]));
                    default -> jars.add(args[i]);
                }
            }
            if (jars.size() % 2 != 0) throw new IllegalArgumentException("library jars need an output jar each");
        } catch (IndexOutOfBoundsException | IllegalArgumentException e) {
            System.err.println(USAGE);
            System.exit(1);
        }

        try {
            run(module, upstreams, jars, new Sources(mixinSourceDirs, librarySources));
        } catch (MixinException e) {
            System.err.println("Mixin error: " + e.getMessage());
            System.exit(1);
        }
    }

    static void run(Module module, List<Upstream> upstreams, List<String> jars) throws IOException {
        run(module, upstreams, jars, Sources.NONE);
    }

    static void run(Module module, List<Upstream> upstreams, List<String> jars, Sources sources) throws IOException {
        List<ClassNode> mixins = new ArrayList<>();
        Map<String, Integer> levels = new HashMap<>();
        int level = upstreams.size();

        if (module != null) {
            Map<String, ClassNode> classes = new TreeMap<>();
            if (Files.isDirectory(module.classes())) {
                try (Stream<Path> files = Files.walk(module.classes())) {
                    for (Path file : files.filter(f -> f.toString().endsWith(".class")).toList()) {
                        String fileName = file.getFileName().toString();
                        if (fileName.equals("module-info.class") || fileName.equals("package-info.class")) continue;

                        byte[] classBytes = Files.readAllBytes(file);
                        ClassNode node = readClass(classBytes);
                        classes.put(node.name, node);
                    }
                }
            }

            List<ClassNode> serverTypes = new ArrayList<>();
            Set<String> otherClasses = new TreeSet<>();
            for (ClassNode node : classes.values()) {
                boolean serverType = isServerType(node, classes);
                if (MixinApplier.isMixin(node)) {
                    if (serverType) throw new MixinException(node.name.replace('/', '.') + ": a mixin cannot be a @ServerType");
                    mixins.add(node);
                    levels.put(node.name, level);
                } else if (serverType) {
                    serverTypes.add(node);
                } else {
                    otherClasses.add(node.name);
                }
            }
            checkReferences(mixins, serverTypes, otherClasses);
            writeServerTypes(serverTypes, MixinLoader.serverTypesIndex(module.index()));
        }
        List<String> ownMixins = mixins.stream().map(mixin -> mixin.name).sorted().toList();

        for (Upstream upstream : upstreams) {
            if (!Files.exists(upstream.index())) continue;
            Path levelFile = MixinLoader.levelIndex(upstream.index());
            int upstreamLevel = Files.exists(levelFile) ? MixinLoader.parseLevel(Files.readString(levelFile)) : 0;
            for (String name : Files.readAllLines(upstream.index())) {
                name = name.strip();
                if (name.isEmpty()) continue;
                Path classFile = upstream.classes().resolve(name + ".class");
                if (!Files.exists(classFile)) throw new MixinException(upstream.index() + " lists " + name + ", which is not in " + upstream.classes());
                mixins.add(readClass(Files.readAllBytes(classFile)));
                levels.put(name, upstreamLevel);
            }
        }

        MixinApplier applier = mixins.isEmpty() ? null : new MixinApplier(mixins, true, MixinApplier.Fingerprints.COLLECT, levels);
        Set<String> applied = new HashSet<>();
        for (int i = 0; i < jars.size(); i += 2) {
            Path input = Path.of(jars.get(i));
            Path output = Path.of(jars.get(i + 1));
            Files.deleteIfExists(output);
            Files.deleteIfExists(sourcesJar(output));
            // Without mixins the main code compiles against the library jars themselves
            if (applier == null) continue;

            Files.createDirectories(output.getParent());
            Files.copy(input, output);
            List<String> appliedHere = new ArrayList<>();
            try (FileSystem fs = FileSystems.newFileSystem(output)) {
                for (String target : applier.targets()) {
                    Path classFile = fs.getPath(target + ".class");
                    if (!Files.exists(classFile)) continue;
                    Files.write(classFile, applier.apply(Files.readAllBytes(classFile)));
                    applied.add(target);
                    appliedHere.add(target);
                    System.out.println("  Mixed: " + target);
                }
            }
            Path librarySources = sources.librarySources().get(jars.get(i));
            if (librarySources != null && Files.exists(librarySources)) writeSources(applier, sources.mixinSourceDirs(), librarySources, output, appliedHere);
        }

        if (module != null) {
            Files.deleteIfExists(module.index());
            Files.deleteIfExists(MixinLoader.levelIndex(module.index()));
        }
        if (applier == null) return;

        Set<String> missing = new TreeSet<>(applier.targets());
        missing.removeAll(applied);
        if (!missing.isEmpty()) {
            throw new MixinException("Mixin targets not found in the library jars: " + String.join(", ", missing));
        }
        if (!applier.fingerprintProblems().isEmpty()) {
            throw new MixinException("since fingerprints of " + applier.fingerprintProblems().size() + " mixin changes need an update:\n  " + String.join("\n  ", applier.fingerprintProblems()));
        }

        if (module != null && !ownMixins.isEmpty()) {
            Files.createDirectories(module.index().getParent());
            Files.write(module.index(), (String.join("\n", ownMixins) + "\n").getBytes(StandardCharsets.UTF_8));
            if (level > 0) Files.writeString(MixinLoader.levelIndex(module.index()), level + "\n");
        }
        System.out.println("Applied " + ownMixins.size() + " mixins and " + (applier.mixinNames().size() - ownMixins.size()) + " upstream mixins to " + applied.size() + " classes.");
    }

    /** The sources jar of a mixed jar for the IDE: foo-mixed.jar -> foo-mixed-sources.jar */
    static Path sourcesJar(Path jar) {
        String name = jar.getFileName().toString();
        return jar.resolveSibling((name.endsWith(".jar") ? name.substring(0, name.length() - 4) : name) + "-sources.jar");
    }

    /** The library sources with what the mixins change in the targets, see {@link MixinSources} */
    private static void writeSources(MixinApplier applier, List<Path> mixinSourceDirs, Path librarySources, Path mixedJar, List<String> targets) throws IOException {
        Path output = sourcesJar(mixedJar);
        Files.copy(librarySources, output);
        Map<String, List<String>> byFile = new TreeMap<>();
        for (String target : targets) {
            if (!applier.mixinsOf(target).isEmpty()) byFile.computeIfAbsent(MixinSources.sourceFile(target), file -> new ArrayList<>()).add(target);
        }

        MixinSources patcher = new MixinSources(mixinSourceDirs, applier.mixinNames(), applier::targetsOfMixin);
        int patched = 0;
        try (FileSystem mixed = FileSystems.newFileSystem(mixedJar); FileSystem fs = FileSystems.newFileSystem(output)) {
            for (Map.Entry<String, List<String>> file : byFile.entrySet()) {
                Path source = fs.getPath(file.getKey());
                if (!Files.exists(source)) continue;
                String text = Files.readString(source);
                String result = patcher.patch(text, file.getValue(), applier::mixinsOf, target -> instanceFields(mixed, target));
                if (result.equals(text)) continue;
                Files.writeString(source, result);
                patched++;
            }
        }
        System.out.println("  Sources: " + patched + " files with mixin changes in " + output.getFileName());
    }

    private static List<String> instanceFields(FileSystem jar, String className) {
        try {
            ClassNode node = readClass(Files.readAllBytes(jar.getPath(className + ".class")));
            return node.fields.stream().filter(field -> (field.access & org.objectweb.asm.Opcodes.ACC_STATIC) == 0).map(field -> field.name).toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    private static ClassNode readClass(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, ClassReader.EXPAND_FRAMES);
        return node;
    }

    /** Annotated with {@link ServerType}, or nested in such a type (also anonymous and local classes) */
    static boolean isServerType(ClassNode node, Map<String, ClassNode> classes) {
        if (hasServerTypeAnnotation(node)) return true;
        ClassNode host = node.nestHostClass == null ? null : classes.get(node.nestHostClass);
        return host != null && hasServerTypeAnnotation(host);
    }

    private static boolean hasServerTypeAnnotation(ClassNode node) {
        String desc = Type.getDescriptor(ServerType.class);
        for (List<AnnotationNode> annotations : Arrays.asList(node.invisibleAnnotations, node.visibleAnnotations)) {
            if (annotations != null && annotations.stream().anyMatch(a -> a.desc.equals(desc))) return true;
        }
        return false;
    }

    /** The index the agent reads */
    private static void writeServerTypes(List<ClassNode> serverTypes, Path index) throws IOException {
        Files.deleteIfExists(index);
        if (serverTypes.isEmpty()) return;

        Files.createDirectories(index.getParent());
        try (OutputStream out = Files.newOutputStream(index)) {
            for (ClassNode type : serverTypes) out.write((type.name + "\n").getBytes(StandardCharsets.UTF_8));
        }
        System.out.println("Server types: " + serverTypes.size());
    }

    /**
     * Mixin code runs in the target's class loader, which cannot see plugin classes, only server types. Classes of the
     * main source set are not on the mixin classpath anyway, so only the classes of the mixin source set have to be
     * checked.
     */
    static void checkReferences(List<ClassNode> mixins, List<ClassNode> serverTypes, Set<String> otherClasses) {
        Set<String> mixinNames = new HashSet<>();
        for (ClassNode mixin : mixins) mixinNames.add(mixin.name);

        List<String> errors = new ArrayList<>();
        for (ClassNode mixin : mixins) {
            Set<String> referenced = references(mixin);
            referenced.retainAll(otherClasses);
            for (String name : referenced) {
                errors.add(mixin.name.replace('/', '.') + " uses " + name.replace('/', '.') + ", but only mixins and @ServerTypes of the mixin source set end up in the server class loader (no other inner, anonymous or helper classes)");
            }
        }
        for (ClassNode type : serverTypes) {
            for (String name : references(type)) {
                if (otherClasses.contains(name)) {
                    errors.add("@ServerType " + type.name.replace('/', '.') + " uses " + name.replace('/', '.') + ", which is not a @ServerType and not in the server class loader");
                } else if (mixinNames.contains(name)) {
                    errors.add("@ServerType " + type.name.replace('/', '.') + " uses the mixin " + name.replace('/', '.') + ", mixins only exist in their targets");
                }
            }
        }
        if (!errors.isEmpty()) throw new MixinException(String.join("\n", errors));
    }

    /**
     * The main code compiles against the mixin source sets (so the IDE links server types to their source), which also
     * puts the mixin classes on its classpath. They only exist in their targets: the plugin class loader would load the
     * never applied mixin class instead, so main code has to use the target, e.g. {@code Player} instead of
     * {@code PlayerMixin}.
     *
     * @param indexes the mixin indexes of the module and of all modules it builds on, missing ones are skipped
     */
    static void checkUsages(List<Path> classDirs, List<Path> indexes) throws IOException {
        Set<String> mixins = new HashSet<>();
        for (Path index : indexes) {
            if (!Files.exists(index)) continue;
            for (String name : Files.readAllLines(index)) {
                if (!name.isBlank()) mixins.add(name.strip());
            }
        }
        if (mixins.isEmpty()) return;

        List<String> errors = new ArrayList<>();
        for (Path dir : classDirs) {
            if (!Files.isDirectory(dir)) continue;
            try (Stream<Path> files = Files.walk(dir)) {
                for (Path file : files.filter(f -> f.toString().endsWith(".class")).sorted().toList()) {
                    ClassNode node = readClass(Files.readAllBytes(file));
                    Set<String> used = references(node);
                    used.retainAll(mixins);
                    for (String mixin : used) {
                        errors.add(node.name.replace('/', '.') + " uses the mixin " + mixin.replace('/', '.') + ", mixins only exist in their targets: use the target class");
                    }
                }
            }
        }
        if (!errors.isEmpty()) throw new MixinException(String.join("\n", errors));
    }

    private static Set<String> references(ClassNode node) {
        Set<String> referenced = new TreeSet<>();
        node.accept(new ClassRemapper(new ClassNode(), new Remapper() {
            @Override
            public String map(String internalName) {
                referenced.add(internalName);
                return internalName;
            }
        }));
        return referenced;
    }
}
