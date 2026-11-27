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

package de.steamwar.mixin;

import de.steamwar.mixin.fixture.fingerprint.FingerprintedMixin;
import de.steamwar.mixin.fixture.fingerprint.MissingMixin;
import de.steamwar.mixin.fixture.fingerprint.OutdatedMixin;
import de.steamwar.mixin.fixture.invalid.*;
import de.steamwar.mixin.fixture.target.Constants;
import de.steamwar.mixin.fixture.target.Packet;
import de.steamwar.mixin.fixture.target.Server;
import de.steamwar.mixin.fixture.valid.ConstantsMixin;
import de.steamwar.mixin.fixture.valid.PacketMixin;
import de.steamwar.mixin.fixture.valid.ServerMixin;
import de.steamwar.mixin.fixture.valid.ServerMultiplyMixin;
import org.junit.Test;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

import java.util.List;
import java.util.function.UnaryOperator;

import static de.steamwar.mixin.Fixtures.*;
import static org.junit.Assert.*;

public class MixinApplierTest {

    private static Class<?> server() {
        return patch(Server.class, ServerMixin.class, ServerMultiplyMixin.class);
    }

    @Test
    public void addedConstructorsAssignFinalFields() throws ReflectiveOperationException {
        Class<?> packet = patch(Packet.class, PacketMixin.class);
        Object empty = create(packet);
        assertEquals(0, call(empty, "id"));
        Object filled = create(packet, 7, 2);
        assertEquals(7, call(filled, "id"));
        assertEquals(2, call(filled, "action"));
    }

    @Test
    public void overwrittenConstructor() throws ReflectiveOperationException {
        Object packet = create(patch(Packet.class, PacketMixin.class), new Object(), 3);
        assertEquals(-1, call(packet, "id"));
        assertEquals(3, call(packet, "action"));
    }

    @Test
    public void overwrittenMethod() throws ReflectiveOperationException {
        assertEquals(40, call(create(server()), "tickRate"));
    }

    @Test
    public void surroundsNestInNameOrder() throws ReflectiveOperationException {
        // original 5 * 2, ServerMixin + 1, ServerMultiplyMixin * 2
        assertEquals(22, call(create(server()), "compute", 5));
    }

    @Test
    public void surroundCallsOriginalFromLambda() throws ReflectiveOperationException {
        assertEquals("Hello SteamWar", call(create(server()), "greet", "SteamWar"));
    }

    @Test
    public void addedStaticFieldConnectsPluginCode() throws ReflectiveOperationException {
        Class<?> server = server();
        set(server, "steamwar$greetHook", (UnaryOperator<String>) s -> s + "!");
        assertEquals("Hello SteamWar!", call(create(server), "greet", "SteamWar"));
    }

    @Test
    public void initializerRunsOnceBeforeSurroundedConstructor() throws ReflectiveOperationException {
        Object server = create(server());
        assertEquals(List.of("init", "constructed"), get(server, "steamwar$log"));
        call(server, "tickRate");
        assertEquals(List.of("init", "constructed", "tick"), get(server, "steamwar$log"));
    }

    @Test
    public void shadowedField() throws ReflectiveOperationException {
        assertEquals("vanilla motd", call(create(server()), "steamwar$motd"));
    }

    @Test
    public void staticInitializer() throws ReflectiveOperationException {
        assertEquals("42", get(server(), "STEAMWAR_ID"));
    }

    @Test
    public void classWithoutMixinsIsUntouched() {
        assertNull(new MixinApplier(nodes(ServerMixin.class)).apply(bytes(Packet.class)));
    }

    @Test
    public void modifyConstant() throws ReflectiveOperationException {
        Class<?> constants = patch(Constants.class, ConstantsMixin.class);
        Object instance = create(constants);
        assertEquals(40, call(instance, "ticks"));
        assertEquals(1 + 3 + 10, call(instance, "sum", 1));
        assertEquals(123456789013L, call(instance, "big"));
        assertEquals(2.5f, call(instance, "scale"));
        assertEquals(0.5, call(instance, "ratio"));
        assertEquals("hello world", call(instance, "text"));
        assertEquals(Integer.class, call(instance, "type"));
        assertEquals(false, call(instance, "flag"));
        assertEquals('b', call(instance, "letter"));
        assertEquals((byte) 13, call(instance, "smallByte"));
        assertEquals((short) 1001, call(instance, "smallShort"));
        assertEquals(101, call(instance, "overloaded", 100));
        assertEquals(100, call(instance, "overloaded"));
        assertEquals(43, call(constants, "staticValue"));
        assertEquals(8, call(instance, "base"));
        assertEquals(5, call(create(constants, 5), "base"));
    }

    @Test
    public void constantReplacedByStaticField() throws ReflectiveOperationException {
        Class<?> constants = patch(Constants.class, ConstantsMixin.class);
        Object instance = create(constants);
        // The static initializer of the mixin set it
        assertEquals(128, call(instance, "limit"));
        set(constants, "steamwar$limit", 256);
        assertEquals(256, call(instance, "limit"));
    }

    @Test
    public void constantReplacedByInstanceField() throws ReflectiveOperationException {
        Class<?> constants = patch(Constants.class, ConstantsMixin.class);
        Object instance = create(constants);
        assertEquals(0, call(instance, "perInstance"));
        var field = constants.getDeclaredField("steamwar$perInstance");
        field.set(instance, 9);
        assertEquals(9, call(instance, "perInstance"));
    }

    @Test
    public void constantReplacedByShadowedField() throws ReflectiveOperationException {
        // base is 8: Constants() passes 7, which ConstantsMixin raises to 8
        assertEquals(8, call(create(patch(Constants.class, ConstantsMixin.class)), "fromBase"));
    }

    @Test
    public void fingerprintMissing() {
        List<String> problems = fingerprintProblems(Server.class, MissingMixin.class);
        assertEquals(1, problems.size());
        assertTrue(problems.get(0), problems.get(0).endsWith("@Surround compute(I)I: add since = \"f8376852\""));
    }

    @Test
    public void fingerprintMatches() {
        assertEquals(List.of(), fingerprintProblems(Server.class, FingerprintedMixin.class));
    }

    @Test
    public void fingerprintOutdated() {
        List<String> problems = fingerprintProblems(Server.class, OutdatedMixin.class);
        assertEquals(1, problems.size());
        assertTrue(problems.get(0), problems.get(0).endsWith("compute(I)I changed since \"00000000\", review the mixin, then set since = \"f8376852\""));
    }

    @Test
    public void fingerprintsAreCollectedForAllChanges() {
        // ServerMixin: overwrite tickRate, surround the constructor, greet and compute; ServerMultiplyMixin: compute
        assertEquals(5, fingerprintProblems(Server.class, ServerMixin.class, ServerMultiplyMixin.class).size());
    }

    @Test
    public void fingerprintsAreNotCheckedByTheAgent() {
        assertNotNull(new MixinApplier(nodes(MissingMixin.class)).apply(bytes(Server.class)));
    }

    @Test
    public void fingerprintIgnoresLineNumbers() {
        assertEquals(Bytecode.fingerprint(returnOne(false)), Bytecode.fingerprint(returnOne(true)));
    }

    @Test
    public void fingerprintSeesCodeChanges() {
        MethodNode two = returnOne(false);
        two.instructions.set(two.instructions.getFirst(), new InsnNode(Opcodes.ICONST_2));
        assertNotEquals(Bytecode.fingerprint(returnOne(false)), Bytecode.fingerprint(two));
    }

    private static MethodNode returnOne(boolean lineNumbers) {
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "one", "()I", null, null);
        if (lineNumbers) {
            LabelNode label = new LabelNode(new Label());
            method.instructions.add(label);
            method.instructions.add(new LineNumberNode(42, label));
        }
        method.instructions.add(new InsnNode(Opcodes.ICONST_1));
        method.instructions.add(new InsnNode(Opcodes.IRETURN));
        return method;
    }

    @Test
    public void markersOnlyWhenRequested() {
        ClassNode marked = patchNode(true, Server.class, ServerMixin.class, ServerMultiplyMixin.class);
        assertEquals(List.of("@Surround by " + ServerMixin.class.getName(), "@Surround by " + ServerMultiplyMixin.class.getName()), marker(method(marked, "compute", "(I)I").invisibleAnnotations));
        assertEquals(List.of("@Overwrite by " + ServerMixin.class.getName()), marker(method(marked, "tickRate", "()I").invisibleAnnotations));
        assertTrue(marker(marked.invisibleAnnotations).contains("by " + ServerMixin.class.getName()));

        ClassNode unmarked = patchNode(false, Server.class, ServerMixin.class, ServerMultiplyMixin.class);
        assertNull(marker(method(unmarked, "compute", "(I)I").invisibleAnnotations));
        assertNull(marker(unmarked.invisibleAnnotations));
    }

    @Test
    public void constantMarker() {
        ClassNode marked = patchNode(true, Constants.class, ConstantsMixin.class);
        assertEquals(List.of("@ModifyConstant.Int 20 -> steamwar$ticks() by " + ConstantsMixin.class.getName()), marker(method(marked, "ticks", "()I").invisibleAnnotations));
        assertEquals(List.of("@ModifyConstant.Int 64 -> steamwar$limit by " + ConstantsMixin.class.getName()), marker(method(marked, "limit", "()I").invisibleAnnotations));
    }

    @Test
    public void unannotatedMember() {
        assertMessage("needs @Add, @Shadow", Server.class, UnannotatedMethodMixin.class);
    }

    @Test
    public void fieldInitializer() {
        assertMessage("use @Initializer to initialize added fields", Server.class, FieldInitializerMixin.class);
    }

    @Test
    public void missingTargetMethod() {
        assertMessage("@Overwrite tickRate(I)I: no such method in target", Server.class, MissingMethodMixin.class);
    }

    @Test
    public void wrongSuperclass() {
        assertMessage("the mixin has to extend java.lang.Object", Server.class, WrongSuperclassMixin.class);
    }

    @Test
    public void addedMemberClash() {
        assertMessage("tickRate()I: target already has this method", Server.class, AddClashMixin.class);
    }

    @Test
    public void overwrittenTwice() {
        assertMessage("overwritten by more than one mixin", Server.class, FirstOverwriteMixin.class, SecondOverwriteMixin.class);
    }

    @Test
    public void originalWithoutSurround() {
        assertMessage("this mixin has no @Surround greet", Server.class, OrphanOriginalMixin.class);
    }

    @Test
    public void initializerSignature() {
        assertMessage("has to be an instance method void steamwar$init()", Server.class, InitializerWithParameterMixin.class);
    }

    @Test
    public void constantNotFound() {
        assertMessage("constant 21 not found in ticks()I", Constants.class, MissingConstantMixin.class);
    }

    @Test
    public void constantHandlerType() {
        assertMessage("has to be int name(int original) or int name(), or a field of type int", Constants.class, WrongHandlerTypeMixin.class);
    }

    @Test
    public void constantTypesAreStrict() {
        assertMessage("has to be char name(char original) or char name()", Constants.class, CharAsIntHandlerMixin.class);
    }

    @Test
    public void constantFieldType() {
        assertMessage("@ModifyConstant.Int field steamwar$ticks: has to be of type int", Constants.class, WrongFieldTypeMixin.class);
    }

    @Test
    public void constantTargetOverloaded() {
        assertMessage("overloaded is overloaded, add the descriptor", Constants.class, OverloadedTargetMixin.class);
    }

    @Test
    public void constantBeforeSuperNeedsStaticHandler() {
        assertMessage("used before super(...), the replacement has to be static", Constants.class, InstanceBeforeSuperMixin.class);
    }

    @Test
    public void constantOrdinalTooHigh() {
        assertMessage("ordinal 2, but sum(I)I has only 2 occurrences of 3", Constants.class, OrdinalTooHighMixin.class);
    }

    @Test
    public void notAMixin() {
        MixinException e = assertThrows(MixinException.class, () -> new MixinApplier(nodes(Server.class)));
        assertTrue(e.getMessage(), e.getMessage().contains("is not annotated with @Mixin"));
    }

    private static void assertMessage(String expected, Class<?> target, Class<?>... mixins) {
        String message = fails(target, mixins).getMessage();
        assertTrue("Expected \"" + expected + "\" in: " + message, message.contains(expected));
    }

    private static MethodNode method(ClassNode node, String name, String desc) {
        return node.methods.stream().filter(m -> m.name.equals(name) && m.desc.equals(desc)).findFirst().orElseThrow();
    }

    @SuppressWarnings("unchecked")
    private static List<String> marker(List<AnnotationNode> annotations) {
        if (annotations == null) return null;
        for (AnnotationNode annotation : annotations) {
            if (annotation.desc.equals(Type.getDescriptor(Patched.class))) return (List<String>) annotation.values.get(1);
        }
        return null;
    }
}
