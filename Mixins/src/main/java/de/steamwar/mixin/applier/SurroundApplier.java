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

package de.steamwar.mixin.applier;

import de.steamwar.mixin.Original;
import de.steamwar.mixin.Surround;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

import java.util.*;

import static de.steamwar.mixin.applier.Bytecode.*;
import static de.steamwar.mixin.applier.MixinApplication.describe;

/**
 * {@link Surround} and its {@link Original}: the surround takes the place of the target method, the original gets
 * renamed to the name of the original stub, so the surround calls it with a plain invoke.
 */
final class SurroundApplier implements AnnotationApplier {

    private static final String VOID_DESC = "Ljava/lang/Void;";

    /** Per mixin: the original stubs and the methods it surrounded (name + desc + static-ness) */
    private static final class State {
        final List<MethodNode> originalStubs = new ArrayList<>();
        final Set<String> surrounded = new HashSet<>();
    }

    private static String originalName(MixinApplication app, String method) {
        return method + "$original$" + app.tag;
    }

    /** Calls of the original stub become calls of the renamed original */
    @Override
    public void remap(MixinApplication app, Map<String, String> mapping) {
        for (MethodNode method : app.mixin.methods) {
            AnnotationNode original = annotation(method, Original.class);
            if (original == null) continue;
            String name = originalName(app, (String) value(original, "value"));
            app.renamedOriginals.add(name);
            mapping.put(app.mixin.name + "." + method.name + method.desc, name);
        }
    }

    @Override
    public boolean mergeMethod(MixinApplication app, MethodNode source, MethodNode method) {
        State state = app.data(this, State::new);
        if (annotation(source, Original.class) != null) {
            state.originalStubs.add(source);
            return true;
        }
        AnnotationNode surround = annotation(source, Surround.class);
        if (surround == null) return false;
        if (method.name.equals("<init>")) {
            surroundConstructor(app, method, surround);
        } else {
            surround(app, state, method, surround);
        }
        return true;
    }

    @Override
    public void afterMerge(MixinApplication app) {
        State state = app.data(this, State::new);
        for (MethodNode stub : state.originalStubs) {
            String surroundedMethod = (String) value(annotation(stub, Original.class), "value");
            if (!state.surrounded.contains(surroundedMethod + stub.desc + isStatic(stub.access))) {
                throw app.error("@Original(\"" + surroundedMethod + "\") " + describe(stub) + ": this mixin has no @Surround " + surroundedMethod + stub.desc);
            }
        }
    }

    private void surround(MixinApplication app, State state, MethodNode method, AnnotationNode surround) {
        MethodNode original = app.targetMethod(method, "@Surround");
        app.checkFingerprint("@Surround " + describe(method), original, surround);
        String originalName = originalName(app, method.name);
        if (findMethod(app.target, originalName, method.desc) != null) {
            throw app.error("@Surround " + describe(method) + ": surrounded twice by mixins named " + app.tag);
        }

        app.prepare(method);
        takeOver(original, method);
        original.name = originalName;
        app.target.methods.add(method);
        app.mark(method, "@Surround");
        app.mark(original, "original of @Surround");
        state.surrounded.add(method.name + method.desc + isStatic(method.access));
    }

    private void surroundConstructor(MixinApplication app, MethodNode constructor, AnnotationNode surround) {
        ClassNode target = app.target;
        MethodNode original = app.targetMethod(constructor, "@Surround");
        app.checkFingerprint("@Surround " + describe(constructor), original, surround);
        MethodInsnNode call = findInitCall(constructor);
        if (call == null || !call.owner.equals(target.superName)) {
            throw app.error("@Surround " + describe(constructor) + ": has to call super(...), the mixin has to extend " + target.superName.replace('/', '.'));
        }

        // The original stays a constructor (only constructors may initialize this), with unique extra parameters
        String originalDesc = constructor.desc;
        int extraParameters = 0;
        do {
            originalDesc = withExtraParameter(originalDesc, VOID_DESC);
            extraParameters++;
        } while (findMethod(target, "<init>", originalDesc) != null);

        app.prepare(constructor);
        InsnList callOriginal = popArguments(call.desc);
        callOriginal.add(loadParameters(constructor.desc, false));
        for (int i = 0; i < extraParameters; i++) {
            callOriginal.add(new InsnNode(Opcodes.ACONST_NULL));
        }
        callOriginal.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, target.name, "<init>", originalDesc, false));
        constructor.instructions.insert(call, callOriginal);
        constructor.instructions.remove(call);

        takeOver(original, constructor);
        original.desc = originalDesc;
        target.methods.add(constructor);
        app.mark(constructor, "@Surround");
        app.mark(original, "original of @Surround");
    }

    /** The replacement takes over access, signature and annotations, the original becomes private and synthetic. */
    private static void takeOver(MethodNode original, MethodNode replacement) {
        replacement.access = original.access;
        replacement.signature = original.signature;
        replacement.exceptions = original.exceptions;
        replacement.parameters = original.parameters;
        replacement.visibleAnnotations = original.visibleAnnotations;
        replacement.invisibleAnnotations = original.invisibleAnnotations;
        replacement.visibleTypeAnnotations = original.visibleTypeAnnotations;
        replacement.invisibleTypeAnnotations = original.invisibleTypeAnnotations;
        replacement.visibleParameterAnnotations = original.visibleParameterAnnotations;
        replacement.invisibleParameterAnnotations = original.invisibleParameterAnnotations;
        replacement.visibleAnnotableParameterCount = original.visibleAnnotableParameterCount;
        replacement.invisibleAnnotableParameterCount = original.invisibleAnnotableParameterCount;
        replacement.annotationDefault = original.annotationDefault;

        original.access = (original.access & ~(Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED | Opcodes.ACC_VARARGS)) | Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC;
        original.signature = null;
        original.parameters = null;
        original.visibleAnnotations = null;
        original.invisibleAnnotations = null;
        original.visibleTypeAnnotations = null;
        original.invisibleTypeAnnotations = null;
        original.visibleParameterAnnotations = null;
        original.invisibleParameterAnnotations = null;
        original.visibleAnnotableParameterCount = 0;
        original.invisibleAnnotableParameterCount = 0;
    }
}
