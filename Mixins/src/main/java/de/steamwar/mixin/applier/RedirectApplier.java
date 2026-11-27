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

import de.steamwar.mixin.Redirect;
import de.steamwar.mixin.Self;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

import java.util.*;

import static de.steamwar.mixin.applier.Bytecode.*;
import static de.steamwar.mixin.applier.MixinApplication.describe;
import static de.steamwar.mixin.applier.MixinApplication.makePrivate;

/** {@link Redirect}: replaces method calls and field accesses in target methods with a call of a static handler */
final class RedirectApplier implements AnnotationApplier {

    private static boolean isRedirect(MethodNode method) {
        return annotation(method, Redirect.Call.class) != null || annotation(method, Redirect.Calls.class) != null
                || annotation(method, Redirect.Field.class) != null || annotation(method, Redirect.Fields.class) != null;
    }

    @Override
    public void modifyCode(MixinApplication app) {
        for (int i = 0; i < app.mixin.methods.size(); i++) {
            MethodNode source = app.mixin.methods.get(i);
            List<AnnotationNode> calls = repeated(source, Redirect.Call.class, Redirect.Calls.class);
            List<AnnotationNode> fields = repeated(source, Redirect.Field.class, Redirect.Fields.class);
            if (calls.isEmpty() && fields.isEmpty()) continue;
            MethodNode handler = app.remapped.methods.get(i);
            if (!isStatic(handler.access) || handler.name.startsWith("<")) {
                throw app.error("@Redirect " + describe(handler) + ": redirect handlers have to be static methods");
            }
            handler.access = makePrivate(handler.access);
            boolean self = selfParameter(app, source, handler);
            for (AnnotationNode call : calls) redirectCall(app, handler, call, self);
            for (AnnotationNode field : fields) redirectField(app, handler, field, self);
            app.add(handler);
            app.mark(handler, "@Redirect");
        }
    }

    /** Handlers were added in modifyCode() */
    @Override
    public boolean mergeMethod(MixinApplication app, MethodNode source, MethodNode method) {
        return isRedirect(source);
    }

    /**
     * @return whether the last parameter of the redirect handler is annotated with {@link Self}, checks that no
     * other parameter is and that its type is the mixin or the target
     */
    private static boolean selfParameter(MixinApplication app, MethodNode source, MethodNode handler) {
        List<AnnotationNode>[] annotations = source.invisibleParameterAnnotations;
        if (annotations == null) return false;
        Type[] parameters = Type.getArgumentTypes(handler.desc);
        String selfDesc = Type.getDescriptor(Self.class);
        boolean self = false;
        for (int i = 0; i < annotations.length; i++) {
            if (annotations[i] == null || annotations[i].stream().noneMatch(a -> a.desc.equals(selfDesc))) continue;
            if (i != parameters.length - 1) throw app.error("@Redirect " + describe(handler) + ": the @Self parameter has to be the last one");
            self = true;
        }
        if (self && !parameters[parameters.length - 1].getInternalName().equals(app.target.name)) {
            throw app.error("@Redirect " + describe(handler) + ": the @Self parameter has to be of the mixin type or " + app.target.name.replace('/', '.'));
        }
        return self;
    }

    /** Parameters of the redirect handler without the {@link Self} parameter */
    private static Type[] redirectedParameters(MethodNode handler, boolean self) {
        Type[] parameters = Type.getArgumentTypes(handler.desc);
        return self ? Arrays.copyOf(parameters, parameters.length - 1) : parameters;
    }

    private void redirectCall(MixinApplication app, MethodNode handler, AnnotationNode annotation, boolean self) {
        String where = "@Redirect.Call " + describe(handler);
        String owner = ((Type) value(annotation, "owner")).getInternalName();
        String name = (String) value(annotation, "name");
        Type[] parameters = redirectedParameters(handler, self);
        Type returnType = Type.getReturnType(handler.desc);
        String staticDesc = Type.getMethodDescriptor(returnType, parameters);
        // A virtual call passes its receiver as first parameter
        String virtualDesc = parameters.length > 0 && parameters[0].getSort() >= Type.ARRAY
                ? Type.getMethodDescriptor(returnType, Arrays.copyOfRange(parameters, 1, parameters.length)) : null;

        MethodNode method = app.codeTarget(where, (String) value(annotation, "method"));
        List<AbstractInsnNode> matches = new ArrayList<>();
        Set<String> sameName = new TreeSet<>();
        for (AbstractInsnNode insn : method.instructions) {
            if (!(insn instanceof MethodInsnNode call) || !call.name.equals(name)) continue;
            boolean isStaticCall = call.getOpcode() == Opcodes.INVOKESTATIC;
            sameName.add(call.owner.replace('/', '.') + "." + call.name + call.desc + (isStaticCall ? " (static)" : ""));
            if (call.owner.equals(owner) && call.desc.equals(isStaticCall ? staticDesc : virtualDesc)) matches.add(call);
        }
        String calls = sameName.isEmpty() ? "no calls named " + name : "calls named " + name + ": " + sameName;
        redirect(app, where, annotation, method, matches, "call " + owner.replace('/', '.') + "." + name + " matching " + describe(handler) + " (" + calls + ")",
                "@Redirect.Call " + owner.replace('/', '.') + "." + name, handler, self);
    }

    private void redirectField(MixinApplication app, MethodNode handler, AnnotationNode annotation, boolean self) {
        String where = "@Redirect.Field " + describe(handler);
        String owner = ((Type) value(annotation, "owner")).getInternalName();
        String name = (String) value(annotation, "name");
        Type[] parameters = redirectedParameters(handler, self);
        Type returnType = Type.getReturnType(handler.desc);

        boolean write = returnType.getSort() == Type.VOID;
        int opcode;
        Type fieldType;
        if (!write && parameters.length == 0) {
            opcode = Opcodes.GETSTATIC;
            fieldType = returnType;
        } else if (!write && parameters.length == 1) {
            opcode = Opcodes.GETFIELD;
            fieldType = returnType;
        } else if (write && parameters.length == 1) {
            opcode = Opcodes.PUTSTATIC;
            fieldType = parameters[0];
        } else if (write && parameters.length == 2) {
            opcode = Opcodes.PUTFIELD;
            fieldType = parameters[1];
        } else {
            throw app.error(where + ": has to be T name(), T name(Owner receiver), void name(T value) or void name(Owner receiver, T value), optionally with a last @Self parameter");
        }

        MethodNode method = app.codeTarget(where, (String) value(annotation, "method"));
        AbstractInsnNode initCall = method.name.equals("<init>") ? findInitCall(method) : null;
        boolean beforeInitCall = initCall != null;
        List<AbstractInsnNode> matches = new ArrayList<>();
        for (AbstractInsnNode insn : method.instructions) {
            if (insn == initCall) beforeInitCall = false;
            if (!(insn instanceof FieldInsnNode field) || field.getOpcode() != opcode || !field.owner.equals(owner) || !field.name.equals(name) || !field.desc.equals(fieldType.getDescriptor())) continue;
            // javac assigns e.g. this$0 before super(...), the uninitialized this cannot be passed to a method
            if (opcode == Opcodes.PUTFIELD && beforeInitCall) throw app.error(where + ": the field is written before super(...), that cannot be redirected");
            matches.add(field);
        }
        String access = switch (opcode) {
            case Opcodes.GETSTATIC -> "read of static field ";
            case Opcodes.GETFIELD -> "read of field ";
            case Opcodes.PUTSTATIC -> "write of static field ";
            default -> "write of field ";
        };
        redirect(app, where, annotation, method, matches, access + owner.replace('/', '.') + "." + name + " " + fieldType.getClassName(),
                "@Redirect.Field " + owner.replace('/', '.') + "." + name, handler, self);
    }

    private void redirect(MixinApplication app, String where, AnnotationNode annotation, MethodNode method, List<AbstractInsnNode> matches, String description, String marker, MethodNode handler, boolean self) {
        if (app.mixinTarget.overwritten.contains(method.name + method.desc)) {
            throw app.error(where + ": " + describe(method) + " is overwritten, change it in the overwrite");
        }
        if (self && isStatic(method.access)) throw app.error(where + ": " + describe(method) + " is static, it has no instance for @Self");
        app.checkFingerprint(where, method, annotation);
        if (matches.isEmpty()) throw app.error(where + ": no " + description + " in " + describe(method));

        List<AbstractInsnNode> selected = app.select(where, annotation, method, matches, marker.substring(marker.indexOf(' ') + 1));
        if (self && method.name.equals("<init>")) {
            // The uninitialized this cannot be passed to a method
            AbstractInsnNode initCall = findInitCall(method);
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null && insn != initCall; insn = insn.getNext()) {
                if (selected.contains(insn)) throw app.error(where + ": redirected before super(...), where this cannot be passed as @Self");
            }
        }
        for (AbstractInsnNode match : selected) {
            if (self) method.instructions.insertBefore(match, new VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.set(match, new MethodInsnNode(Opcodes.INVOKESTATIC, app.target.name, handler.name, handler.desc, false));
        }
        app.mark(method, marker + " -> " + handler.name + "()");
    }
}
