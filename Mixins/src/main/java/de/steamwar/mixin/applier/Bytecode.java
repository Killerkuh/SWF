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

import de.steamwar.mixin.Patched;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/**
 * Bytecode helpers for {@link MixinApplier}.
 */
final class Bytecode {
    private Bytecode() {
        throw new IllegalStateException("Utility class");
    }

    static final String ANNOTATION_PACKAGE = "Lde/steamwar/mixin/";

    static AnnotationNode annotation(List<AnnotationNode> invisible, List<AnnotationNode> visible, Class<?> type) {
        String desc = Type.getDescriptor(type);
        for (List<AnnotationNode> list : List.of(invisible == null ? List.<AnnotationNode>of() : invisible, visible == null ? List.<AnnotationNode>of() : visible)) {
            for (AnnotationNode node : list) {
                if (node.desc.equals(desc)) return node;
            }
        }
        return null;
    }

    static AnnotationNode annotation(MethodNode method, Class<?> type) {
        return annotation(method.invisibleAnnotations, method.visibleAnnotations, type);
    }

    static AnnotationNode annotation(FieldNode field, Class<?> type) {
        return annotation(field.invisibleAnnotations, field.visibleAnnotations, type);
    }

    /** A repeatable annotation, given once or in its container */
    @SuppressWarnings("unchecked")
    static List<AnnotationNode> repeated(MethodNode method, Class<?> single, Class<?> container) {
        List<AnnotationNode> annotations = new ArrayList<>();
        AnnotationNode one = annotation(method, single);
        if (one != null) annotations.add(one);
        AnnotationNode many = annotation(method, container);
        if (many != null) annotations.addAll((List<AnnotationNode>) value(many, "value"));
        return annotations;
    }

    static Object value(AnnotationNode node, String name) {
        if (node == null || node.values == null) return null;
        for (int i = 0; i < node.values.size(); i += 2) {
            if (node.values.get(i).equals(name)) return node.values.get(i + 1);
        }
        return null;
    }

    static final String PATCHED = Type.getDescriptor(Patched.class);

    /** Removes the mixin annotations of this package, they have no meaning in the target. */
    static List<AnnotationNode> strip(List<AnnotationNode> annotations) {
        if (annotations != null) annotations.removeIf(a -> a.desc.startsWith(ANNOTATION_PACKAGE) && !a.desc.equals(PATCHED));
        return annotations;
    }

    /** Adds an entry to the {@link Patched} marker of a member, creating the marker if needed. */
    @SuppressWarnings("unchecked")
    static List<AnnotationNode> mark(List<AnnotationNode> annotations, String entry) {
        if (annotations == null) annotations = new ArrayList<>();
        for (AnnotationNode annotation : annotations) {
            if (annotation.desc.equals(PATCHED)) {
                ((List<String>) value(annotation, "value")).add(entry);
                return annotations;
            }
        }
        AnnotationNode marker = new AnnotationNode(PATCHED);
        marker.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(entry))));
        annotations.add(marker);
        return annotations;
    }

    static int makePublic(int access) {
        return (access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC;
    }

    static boolean isStatic(int access) {
        return (access & Opcodes.ACC_STATIC) != 0;
    }

    static FieldNode findField(ClassNode node, String name) {
        for (FieldNode field : node.fields) {
            if (field.name.equals(name)) return field;
        }
        return null;
    }

    static MethodNode findMethod(ClassNode node, String name, String desc) {
        for (MethodNode method : node.methods) {
            if (method.name.equals(name) && method.desc.equals(desc)) return method;
        }
        return null;
    }

    /**
     * The {@code super(...)} or {@code this(...)} call of a constructor: the first {@code invokespecial <init>} that
     * does not belong to a {@code new} (javac always emits {@code new} before the arguments of the call).
     */
    static MethodInsnNode findInitCall(MethodNode constructor) {
        int pendingNews = 0;
        for (AbstractInsnNode insn : constructor.instructions) {
            if (insn.getOpcode() == Opcodes.NEW) {
                pendingNews++;
            } else if (insn.getOpcode() == Opcodes.INVOKESPECIAL && ((MethodInsnNode) insn).name.equals("<init>")) {
                if (pendingNews == 0) return (MethodInsnNode) insn;
                pendingNews--;
            }
        }
        return null;
    }

    /** True if only a return follows the instruction, ignoring labels, line numbers and frames. */
    static boolean onlyReturnAfter(AbstractInsnNode insn) {
        boolean returned = false;
        for (AbstractInsnNode next = insn.getNext(); next != null; next = next.getNext()) {
            if (next.getOpcode() < 0) continue;
            if (returned || next.getOpcode() != Opcodes.RETURN) return false;
            returned = true;
        }
        return returned;
    }

    /** Copies the instructions with fresh labels, for code inserted more than once. */
    static InsnList copy(MethodNode source, MethodNode into) {
        Map<LabelNode, LabelNode> labels = new HashMap<>();
        for (AbstractInsnNode insn : source.instructions) {
            if (insn instanceof LabelNode label) labels.put(label, new LabelNode());
        }

        InsnList copy = new InsnList();
        for (AbstractInsnNode insn : source.instructions) {
            copy.add(insn.clone(labels));
        }
        if (source.tryCatchBlocks != null) {
            for (TryCatchBlockNode block : source.tryCatchBlocks) {
                into.tryCatchBlocks.add(new TryCatchBlockNode(labels.get(block.start), labels.get(block.end), labels.get(block.handler), block.type));
            }
        }
        return copy;
    }

    /** Loads all parameters of a method onto the stack (after {@code this} for instance methods). */
    static InsnList loadParameters(String desc, boolean isStatic) {
        InsnList list = new InsnList();
        int slot = isStatic ? 0 : 1;
        for (Type type : Type.getArgumentTypes(desc)) {
            list.add(new VarInsnNode(type.getOpcode(Opcodes.ILOAD), slot));
            slot += type.getSize();
        }
        return list;
    }

    /** Pops the arguments of a method call off the stack. */
    static InsnList popArguments(String desc) {
        InsnList list = new InsnList();
        Type[] types = Type.getArgumentTypes(desc);
        for (int i = types.length - 1; i >= 0; i--) {
            list.add(new InsnNode(types[i].getSize() == 2 ? Opcodes.POP2 : Opcodes.POP));
        }
        return list;
    }

    /**
     * Short hash of the code of a method, see {@link Overwrite#since()}. Only instructions and exception handlers
     * count, jump targets as instruction index, so line numbers, labels and frames do not change it.
     */
    static String fingerprint(MethodNode method) {
        List<AbstractInsnNode> instructions = new ArrayList<>();
        Map<LabelNode, Integer> labels = new HashMap<>();
        List<LabelNode> pending = new ArrayList<>();
        for (AbstractInsnNode insn : method.instructions) {
            if (insn instanceof LabelNode label) {
                pending.add(label);
            } else if (insn.getOpcode() >= 0) {
                for (LabelNode label : pending) labels.put(label, instructions.size());
                pending.clear();
                instructions.add(insn);
            }
        }
        for (LabelNode label : pending) labels.put(label, instructions.size());

        StringBuilder code = new StringBuilder();
        for (AbstractInsnNode insn : instructions) {
            code.append(insn.getOpcode());
            switch (insn) {
                case IntInsnNode i -> code.append(' ').append(i.operand);
                case VarInsnNode v -> code.append(' ').append(v.var);
                case TypeInsnNode t -> code.append(' ').append(t.desc);
                case FieldInsnNode f -> code.append(' ').append(f.owner).append('.').append(f.name).append(' ').append(f.desc);
                case MethodInsnNode m -> code.append(' ').append(m.owner).append('.').append(m.name).append(m.desc).append(m.itf ? " itf" : "");
                case InvokeDynamicInsnNode d -> code.append(' ').append(d.name).append(d.desc).append(' ').append(d.bsm).append(' ').append(Arrays.toString(d.bsmArgs));
                case JumpInsnNode j -> code.append(' ').append(labels.get(j.label));
                case LdcInsnNode l -> code.append(' ').append(l.cst.getClass().getSimpleName()).append(' ').append(l.cst);
                case IincInsnNode i -> code.append(' ').append(i.var).append(' ').append(i.incr);
                case TableSwitchInsnNode t -> {
                    code.append(' ').append(t.min).append(' ').append(t.max).append(' ').append(labels.get(t.dflt));
                    for (LabelNode label : t.labels) code.append(' ').append(labels.get(label));
                }
                case LookupSwitchInsnNode l -> {
                    code.append(' ').append(labels.get(l.dflt)).append(' ').append(l.keys);
                    for (LabelNode label : l.labels) code.append(' ').append(labels.get(label));
                }
                case MultiANewArrayInsnNode m -> code.append(' ').append(m.desc).append(' ').append(m.dims);
                default -> {
                }
            }
            code.append('\n');
        }
        if (method.tryCatchBlocks != null) {
            for (TryCatchBlockNode block : method.tryCatchBlocks) {
                code.append("try ").append(labels.get(block.start)).append(' ').append(labels.get(block.end)).append(' ')
                        .append(labels.get(block.handler)).append(' ').append(block.type).append('\n');
            }
        }

        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(code.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash, 0, 4);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    static String withExtraParameter(String desc, String parameterDesc) {
        int end = desc.indexOf(')');
        return desc.substring(0, end) + parameterDesc + desc.substring(end);
    }
}
