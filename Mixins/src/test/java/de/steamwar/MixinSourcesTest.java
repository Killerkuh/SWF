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
import de.steamwar.mixin.fixture.itf.NamedMixin;
import de.steamwar.mixin.fixture.target.*;
import de.steamwar.mixin.fixture.valid.*;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static de.steamwar.mixin.Fixtures.nodes;
import static org.junit.Assert.*;

public class MixinSourcesTest {

    private static String patch(Class<?> target, List<String> fields, Class<?>... mixins) throws IOException {
        return patch(target, List.of(target.getName().replace('.', '/')), fields, mixins);
    }

    private static String patch(Class<?> file, List<String> names, List<String> fields, Class<?>... mixins) throws IOException {
        String name = names.get(0);
        MixinApplier applier = new MixinApplier(nodes(mixins));
        MixinSources sources = new MixinSources(List.of(Path.of("src/test/java")), applier.mixinNames(), applier::targetsOfMixin);
        String text = Files.readString(Path.of("src/test/java", MixinSources.sourceFile(name)));
        return sources.patch(text, names, applier::mixinsOf, t -> fields);
    }

    private static void assertContains(String text, String... expected) {
        for (String part : expected) assertTrue("Missing:\n" + part + "\n--- in:\n" + text, text.contains(part));
    }

    private static final String BY = "by de.steamwar.mixin.fixture.valid.";

    @Test
    public void addedMembersAreCopiedWithImports() throws IOException {
        String text = patch(Server.class, List.of("motd", "steamwar$log"), ServerMixin.class);
        assertContains(text,
                "package de.steamwar.mixin.fixture.target;\n\nimport java.util.ArrayList;\nimport java.util.List;\nimport java.util.function.Supplier;\nimport java.util.function.UnaryOperator;\n",
                "    // @Add " + BY + "ServerMixin\n    public static UnaryOperator<String> steamwar$greetHook;\n",
                "    // @Add " + BY + "ServerMixin\n    public String steamwar$motd() {\n        return motd;\n    }\n}");
        assertFalse(text, text.contains("de.steamwar.mixin.*"));
        assertFalse(text, text.contains("@Add\n"));
    }

    @Test
    public void initializersAreAddedPrivate() throws IOException {
        assertContains(patch(Server.class, List.of(), ServerMixin.class),
                "    // @Initializer " + BY + "ServerMixin: runs right after super(...) in every constructor\n    private void steamwar$init() {\n        steamwar$log = new ArrayList<>();");
    }

    @Test
    public void overwritesReplaceTheBody() throws IOException {
        assertContains(patch(Server.class, List.of(), ServerMixin.class),
                "    // @Overwrite " + BY + "ServerMixin\n    public int tickRate() {\n        steamwar$log.add(\"tick\");\n        return 40;\n    }");
    }

    @Test
    public void surroundsTakeThePlaceOfTheRenamedOriginal() throws IOException {
        assertContains(patch(Server.class, List.of(), ServerMixin.class),
                "    // @Surround " + BY + "ServerMixin\n    public String greet(String name) {\n        Supplier<String> base = () -> greet$original$ServerMixin(name);",
                "    // original of @Surround " + BY + "ServerMixin\n    private String greet$original$ServerMixin(String name) {\n        return \"Hello \" + name;",
                "    // @Surround " + BY + "ServerMixin\n    public Server() {\n        super();\n        steamwar$log.add(\"constructed\");\n    }",
                "    private Server(Void steamwar$original) {\n        this.motd = \"vanilla motd\";");
    }

    @Test
    public void modifiersChange() throws IOException {
        assertContains(patch(Server.class, List.of(), MutableMixin.class),
                "    // @Mutable " + BY + "MutableMixin\n    private String motd;");
        String secret = patch(Secret.class, List.of("de/steamwar/mixin/fixture/target/Secret", "de/steamwar/mixin/fixture/target/Secret$Hidden"), List.of(), SecretMixin.class, HiddenMixin.class);
        assertContains(secret,
                "    // @Accessible " + BY + "SecretMixin\n    public int hidden = 1;",
                // Private instance methods also become final
                "    // @Accessible " + BY + "SecretMixin\n    public final int compute() {",
                "    // @Accessible " + BY + "HiddenMixin\n    public static class Hidden {",
                "        // @Accessible " + BY + "HiddenMixin\n        public Hidden(int value) {");
        String sealed = patch(Sealed.class, List.of("de/steamwar/mixin/fixture/target/Sealed", "de/steamwar/mixin/fixture/target/Sealed$Inner"), List.of(), SealedMixin.class, SealedInnerMixin.class);
        assertContains(sealed, "// @Extendable " + BY + "SealedMixin\npublic class Sealed {", "    // @Accessible @Extendable " + BY + "SealedMixin\n    public int secret() {");
        assertFalse(sealed, sealed.contains("import de.steamwar.mixin.fixture.target.Sealed;"));
    }

    @Test
    public void redirectsAreCommented() throws IOException {
        assertContains(patch(Calls.class, List.of(), CallsMixin.class, SelfMixin.class),
                "    // @Redirect " + BY + "CallsMixin: calls of String.length(...) (occurrences 0, 2) go to steamwar$some(...)\n    public int three(String s) {",
                "    // @Redirect " + BY + "CallsMixin: accesses of Calls.counter go to steamwar$readCounter(...)\n",
                // Once, although it redirects in two methods
                "    // @Redirect handler " + BY + "CallsMixin\n    private static int steamwar$some(String s) {",
                // Javadoc first, @Self and the mixin type replaced
                "    /** Of the mixin type, reads a shadowed field */\n    // @Redirect handler " + BY + "SelfMixin\n    private static int steamwar$scaledLength(String s, Calls self) {");
    }

    @Test
    public void constantsAreCommented() throws IOException {
        String text = patch(Constants.class, List.of(), ConstantsMixin.class);
        assertContains(text,
                "    // @ModifyConstant.String " + BY + "ConstantsMixin: the constant \"hello\" is replaced by steamwar$text(...)\n    public String text() {",
                "    // @ModifyConstant.Int " + BY + "ConstantsMixin: the constant 64 is replaced by the field steamwar$limit\n",
                "    // @ModifyConstant.Int " + BY + "ConstantsMixin\n    public static int steamwar$limit = 128;",
                "    // @ModifyConstant.Int handler " + BY + "ConstantsMixin\n    private int steamwar$ticks(int original) {");
        assertEquals(1, text.split("private static int steamwar\\$five", -1).length - 1);
    }

    @Test
    public void copyConstructorsCopyTheFields() throws IOException {
        assertContains(patch(Copyable.class, List.of("name", "count", "steamwar$tag"), CopyableMixin.class),
                "    public Copyable(Copyable original) {\n        this.name = original.name;\n        this.count = original.count;\n        this.steamwar$tag = original.steamwar$tag;\n    }");
    }

    @Test
    public void interfacesAreAdded() throws IOException {
        assertContains(patch(Packet.class, List.of(), InterfaceMixin.class),
                "public class Packet implements IntSupplier /* by de.steamwar.mixin.fixture.valid.InterfaceMixin */ {",
                "    // @Add " + BY + "InterfaceMixin\n    @Override\n    public int getAsInt() {");
    }

    @Test
    public void interfaceMixinsAddTheirMethods() throws IOException {
        String text = patch(Named.class, List.of(), NamedMixin.class);
        assertContains(text,
                "    // @Add by de.steamwar.mixin.fixture.itf.NamedMixin\n    default String steamwar$joined(Named other) {",
                "    // @Add by de.steamwar.mixin.fixture.itf.NamedMixin\n    private String steamwar$prefix() {");
        // Extending the target adds nothing
        assertTrue(text, text.contains("public interface Named {"));
    }

    @Test
    public void missingMembersKeepTheSource() throws IOException {
        // The mixin shadows motd, which this version of the source does not have
        MixinApplier applier = new MixinApplier(nodes(MutableMixin.class));
        MixinSources sources = new MixinSources(List.of(Path.of("src/test/java")), applier.mixinNames(), applier::targetsOfMixin);
        String text = "package de.steamwar.mixin.fixture.target;\n\npublic class Server {\n}\n";
        assertEquals(text, sources.patch(text, List.of("de/steamwar/mixin/fixture/target/Server"), applier::mixinsOf, t -> List.of()));
    }
}
