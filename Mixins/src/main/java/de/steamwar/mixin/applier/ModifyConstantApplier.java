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

import de.steamwar.mixin.ModifyConstant;
import de.steamwar.mixin.Shadow;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

import java.util.*;
import java.util.function.BiConsumer;

import static de.steamwar.mixin.applier.Bytecode.*;
import static de.steamwar.mixin.applier.MixinApplication.describe;
import static de.steamwar.mixin.applier.MixinApplication.makePrivate;

/** {@link ModifyConstant}: replaces constants in target methods with a method call or field read */
final class ModifyConstantApplier implements AnnotationApplier {

    /** Constant annotation -> type of its constant */
    private static final Map<String, Type> CONSTANT_TYPES = Map.of(
            Type.getDescriptor(ModifyConstant.Int.class), Type.INT_TYPE,
            Type.getDescriptor(ModifyConstant.Long.class), Type.LONG_TYPE,
            Type.getDescriptor(ModifyConstant.Float.class), Type.FLOAT_TYPE,
            Type.getDescriptor(ModifyConstant.Double.class), Type.DOUBLE_TYPE,
            Type.getDescriptor(ModifyConstant.Boolean.class), Type.BOOLEAN_TYPE,
            Type.getDescriptor(ModifyConstant.Char.class), Type.CHAR_TYPE,
            Type.getDescriptor(ModifyConstant.Byte.class), Type.BYTE_TYPE,
            Type.getDescriptor(ModifyConstant.Short.class), Type.SHORT_TYPE,
            Type.getDescriptor(ModifyConstant.String.class), Type.getType(String.class),
            Type.getDescriptor(ModifyConstant.Class.class), Type.getType(Class.class)
    );

    /** Container annotation of the repeated constant annotations */
    private static final Set<String> CONSTANT_CONTAINERS = Set.of(
            Type.getDescriptor(ModifyConstant.Ints.class), Type.getDescriptor(ModifyConstant.Longs.class),
            Type.getDescriptor(ModifyConstant.Floats.class), Type.getDescriptor(ModifyConstant.Doubles.class),
            Type.getDescriptor(ModifyConstant.Booleans.class), Type.getDescriptor(ModifyConstant.Chars.class),
            Type.getDescriptor(ModifyConstant.Bytes.class), Type.getDescriptor(ModifyConstant.Shorts.class),
            Type.getDescriptor(ModifyConstant.Strings.class), Type.getDescriptor(ModifyConstant.Classes.class)
    );

    /** All constant annotations of a member, unwrapping repeated ones */
    @SuppressWarnings("unchecked")
    private static List<AnnotationNode> constantAnnotations(List<AnnotationNode> invisible, List<AnnotationNode> visible) {
        List<AnnotationNode> annotations = new ArrayList<>();
        for (List<AnnotationNode> list : Arrays.asList(invisible, visible)) {
            if (list == null) continue;
            for (AnnotationNode annotation : list) {
                if (CONSTANT_TYPES.containsKey(annotation.desc)) annotations.add(annotation);
                if (CONSTANT_CONTAINERS.contains(annotation.desc)) annotations.addAll((List<AnnotationNode>) value(annotation, "value"));
            }
        }
        return annotations;
    }

    /** e.g. "@ModifyConstant.Int" */
    private static String annotationName(AnnotationNode annotation) {
        return "@" + annotation.desc.substring(annotation.desc.lastIndexOf('/') + 1, annotation.desc.length() - 1).replace('$', '.');
    }

    @Override
    public void modifyCode(MixinApplication app) {
        ClassNode target = app.target;
        for (int i = 0; i < app.mixin.methods.size(); i++) {
            MethodNode source = app.mixin.methods.get(i);
            List<AnnotationNode> annotations = constantAnnotations(source.invisibleAnnotations, source.visibleAnnotations);
            if (annotations.isEmpty()) continue;
            MethodNode handler = app.remapped.methods.get(i);
            boolean isStatic = isStatic(handler.access);
            Type[] parameters = Type.getArgumentTypes(handler.desc);
            boolean takesOriginal = parameters.length == 1;
            handler.access = makePrivate(handler.access);

            for (AnnotationNode annotation : annotations) {
                Type type = CONSTANT_TYPES.get(annotation.desc);
                String where = annotationName(annotation) + " " + describe(handler);
                if (handler.name.startsWith("<") || parameters.length > 1 || (takesOriginal && !parameters[0].equals(type)) || !Type.getReturnType(handler.desc).equals(type)) {
                    String name = type.getClassName();
                    throw app.error(where + ": has to be " + name + " name(" + name + " original) or " + name + " name(), or a field of type " + name);
                }
                replaceConstant(app, where, annotation, isStatic, handler.name + "()", (method, match) -> {
                    MethodInsnNode call = new MethodInsnNode(isStatic ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, target.name, handler.name, handler.desc, false);
                    if (!isStatic) method.instructions.insertBefore(match, new VarInsnNode(Opcodes.ALOAD, 0));
                    if (takesOriginal) {
                        method.instructions.insert(match, call);
                    } else {
                        method.instructions.set(match, call);
                    }
                });
            }
            app.add(handler);
            app.mark(handler, annotationName(annotations.get(0)));
        }

        // Fields are added (or shadowed) in mergeField()
        for (int i = 0; i < app.mixin.fields.size(); i++) {
            FieldNode source = app.mixin.fields.get(i);
            FieldNode field = app.remapped.fields.get(i);
            boolean isStatic = isStatic(field.access);
            for (AnnotationNode annotation : constantAnnotations(source.invisibleAnnotations, source.visibleAnnotations)) {
                Type type = CONSTANT_TYPES.get(annotation.desc);
                String where = annotationName(annotation) + " field " + field.name;
                if (!Type.getType(field.desc).equals(type)) {
                    throw app.error(where + ": has to be of type " + type.getClassName());
                }
                replaceConstant(app, where, annotation, isStatic, field.name, (method, match) -> {
                    InsnList read = new InsnList();
                    if (!isStatic) read.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    read.add(new FieldInsnNode(isStatic ? Opcodes.GETSTATIC : Opcodes.GETFIELD, target.name, field.name, field.desc));
                    method.instructions.insertBefore(match, read);
                    method.instructions.remove(match);
                });
            }
        }
    }

    /** Handler methods were added in modifyCode() */
    @Override
    public boolean mergeMethod(MixinApplication app, MethodNode source, MethodNode method) {
        return !constantAnnotations(source.invisibleAnnotations, source.visibleAnnotations).isEmpty();
    }

    /** A replacement field is added, unless it shadows an existing field of the target */
    @Override
    public boolean mergeField(MixinApplication app, FieldNode source, FieldNode field) {
        if (annotation(source, Shadow.class) != null) return false;
        List<AnnotationNode> constants = constantAnnotations(source.invisibleAnnotations, source.visibleAnnotations);
        if (constants.isEmpty()) return false;
        app.addField(field, annotationName(constants.get(0)));
        return true;
    }

    /**
     * Replaces the occurrences of the annotated constant in its target method.
     *
     * @param isStatic false if the replacement needs {@code this}
     */
    private void replaceConstant(MixinApplication app, String where, AnnotationNode annotation, boolean isStatic, String replacement, BiConsumer<MethodNode, AbstractInsnNode> replace) {
        MethodNode method = app.codeTarget(where, (String) value(annotation, "method"));
        if (app.mixinTarget.overwritten.contains(method.name + method.desc)) {
            throw app.error(where + ": " + describe(method) + " is overwritten, change the constant in the overwrite");
        }
        app.checkFingerprint(where, method, annotation);
        if (!isStatic && isStatic(method.access)) {
            throw app.error(where + ": " + describe(method) + " is static, so the replacement has to be static");
        }

        Object constant = value(annotation, "value");
        // boolean, char, byte and short constants are ints in bytecode
        Object bytecodeConstant = switch (constant) {
            case Boolean b -> b ? 1 : 0;
            case Character c -> (int) c;
            case Byte b -> (int) b;
            case Short sh -> (int) sh;
            default -> constant;
        };
        AbstractInsnNode initCall = method.name.equals("<init>") ? findInitCall(method) : null;
        boolean beforeInitCall = initCall != null;

        List<AbstractInsnNode> matches = new ArrayList<>();
        for (AbstractInsnNode insn : method.instructions) {
            if (insn == initCall) beforeInitCall = false;
            if (!matches(insn, bytecodeConstant)) continue;
            if (!isStatic && beforeInitCall) throw app.error(where + ": the constant is used before super(...), the replacement has to be static");
            matches.add(insn);
        }
        if (matches.isEmpty()) throw app.error(where + ": constant " + describeConstant(constant) + " not found in " + describe(method));

        for (AbstractInsnNode match : app.select(where, annotation, method, matches, describeConstant(constant))) {
            replace.accept(method, match);
        }
        app.mark(method, annotationName(annotation) + " " + describeConstant(constant) + " -> " + replacement);
    }

    private static boolean matches(AbstractInsnNode insn, Object constant) {
        int opcode = insn.getOpcode();
        if (constant instanceof Integer value) {
            if (opcode >= Opcodes.ICONST_M1 && opcode <= Opcodes.ICONST_5) return value == opcode - Opcodes.ICONST_0;
            if (opcode == Opcodes.BIPUSH || opcode == Opcodes.SIPUSH) return value == ((IntInsnNode) insn).operand;
        } else if (constant instanceof Long value) {
            if (opcode == Opcodes.LCONST_0 || opcode == Opcodes.LCONST_1) return value == opcode - Opcodes.LCONST_0;
        } else if (constant instanceof Float value) {
            if (opcode >= Opcodes.FCONST_0 && opcode <= Opcodes.FCONST_2) return Float.compare(value, opcode - Opcodes.FCONST_0) == 0;
        } else if (constant instanceof Double value) {
            if (opcode == Opcodes.DCONST_0 || opcode == Opcodes.DCONST_1) return Double.compare(value, opcode - Opcodes.DCONST_0) == 0;
        }
        // Equals compares floats and doubles bitwise, as the constant pool does
        return insn instanceof LdcInsnNode ldc && ldc.cst.equals(constant);
    }

    private static String describeConstant(Object constant) {
        if (constant instanceof String string) return '"' + string + '"';
        if (constant instanceof Character character) return "'" + character + "'";
        if (constant instanceof Type type) return type.getClassName() + ".class";
        if (constant instanceof Long) return constant + "L";
        if (constant instanceof Float) return constant + "F";
        return String.valueOf(constant);
    }
}
