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

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.SimpleRemapper;
import org.objectweb.asm.tree.*;

import java.util.*;

import static de.steamwar.mixin.Bytecode.*;

/**
 * Applies mixins (see {@link Mixin}) to their target classes. Used by the agent at class load and by the build
 * (MixinTool) on the widened jars, so both see the same result.
 * <p>
 * Mixin code is copied with its stack map frames, every operation keeps the stack layout of the copied code, so no
 * frames have to be computed (which would need the class hierarchy).
 */
public final class MixinApplier {

    private static final String VOID_DESC = "Ljava/lang/Void;";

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

    private static AnnotationNode constantAnnotation(List<AnnotationNode> invisible, List<AnnotationNode> visible) {
        for (List<AnnotationNode> list : Arrays.asList(invisible, visible)) {
            if (list == null) continue;
            for (AnnotationNode annotation : list) {
                if (CONSTANT_TYPES.containsKey(annotation.desc)) return annotation;
            }
        }
        return null;
    }

    /** e.g. "@ModifyConstant.Int" */
    private static String annotationName(AnnotationNode annotation) {
        return "@" + annotation.desc.substring(annotation.desc.lastIndexOf('/') + 1, annotation.desc.length() - 1).replace('$', '.');
    }

    /** Sorted by name, so mixins on the same target are always applied in the same order */
    private final Map<String, ClassNode> mixins = new TreeMap<>();
    /** mixin -> target */
    private final Map<String, String> targetOf = new HashMap<>();
    private final Map<String, List<ClassNode>> byTarget = new HashMap<>();
    /** Put {@link Patched} on everything that changes, for the mixed jars of the build */
    private final boolean markChanges;
    /** Check the since fingerprints of the target methods, in the build */
    private final boolean checkFingerprints;
    private final List<String> fingerprintProblems = new ArrayList<>();

    /** For the agent: no markers, no fingerprint checks */
    public MixinApplier(Collection<ClassNode> mixinNodes) {
        this(mixinNodes, false, false);
    }

    public MixinApplier(Collection<ClassNode> mixinNodes, boolean markChanges, boolean checkFingerprints) {
        this.markChanges = markChanges;
        this.checkFingerprints = checkFingerprints;
        for (ClassNode node : mixinNodes) {
            String target = targetOf(node);
            if (target == null) throw new MixinException(node.name.replace('/', '.') + " is not annotated with @Mixin");
            if (mixins.put(node.name, node) != null) throw new MixinException("Mixin " + node.name.replace('/', '.') + " exists twice");
            targetOf.put(node.name, target);
        }
        for (ClassNode node : mixins.values()) {
            byTarget.computeIfAbsent(targetOf.get(node.name), t -> new ArrayList<>()).add(node);
        }
    }

    public static boolean isMixin(ClassNode node) {
        return annotation(node.invisibleAnnotations, node.visibleAnnotations, Mixin.class) != null;
    }

    /**
     * @return internal name of the target, or null if the class is not a mixin
     */
    public static String targetOf(ClassNode node) {
        AnnotationNode mixin = annotation(node.invisibleAnnotations, node.visibleAnnotations, Mixin.class);
        if (mixin == null) return null;

        if (value(mixin, "target") instanceof String target && !target.isEmpty()) return target.replace('.', '/');
        if (value(mixin, "value") instanceof Type type && type.getSort() == Type.OBJECT) return type.getInternalName();
        throw new MixinException(node.name.replace('/', '.') + ": @Mixin needs a target class");
    }

    /** Internal names of all classes that have mixins */
    public Set<String> targets() {
        return Collections.unmodifiableSet(byTarget.keySet());
    }

    /** Internal names of all mixins */
    public Set<String> mixinNames() {
        return Collections.unmodifiableSet(mixins.keySet());
    }

    /**
     * Missing or outdated since fingerprints of all classes applied so far. They are collected instead of thrown,
     * so the build can report all of them at once.
     */
    public List<String> fingerprintProblems() {
        return Collections.unmodifiableList(fingerprintProblems);
    }

    /**
     * @return the transformed class, or null if the class has no mixins
     */
    public byte[] apply(byte[] classBytes) {
        ClassNode node = new ClassNode();
        new ClassReader(classBytes).accept(node, ClassReader.EXPAND_FRAMES);
        if (!apply(node)) return null;

        // Frames are copied, only max stack/locals are recomputed (needs no class hierarchy)
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    /**
     * Applies all mixins of the class. The node has to be read with {@link ClassReader#EXPAND_FRAMES}.
     *
     * @return false if the class has no mixins
     */
    public boolean apply(ClassNode target) {
        List<ClassNode> classMixins = byTarget.get(target.name);
        if (classMixins == null) return false;
        if ((target.access & Opcodes.ACC_INTERFACE) != 0) {
            throw new MixinException(target.name.replace('/', '.') + ": mixins into interfaces are not supported");
        }

        Context context = new Context(target);
        List<Application> applications = new ArrayList<>();
        for (ClassNode mixin : classMixins) {
            applications.add(new Application(context, mixin));
            if (markChanges) target.invisibleAnnotations = mark(target.invisibleAnnotations, "by " + mixin.name.replace('/', '.'));
        }

        applications.forEach(Application::overwrite);
        applications.forEach(Application::modifyConstants);
        applications.forEach(Application::merge);
        context.injectInitializers();
        applications.forEach(Application::mergeStaticInitializer);
        return true;
    }

    /** State shared by all mixins of one target */
    private final class Context {
        final ClassNode target;
        /** name + desc -> fingerprint of the methods before any mixin changed them */
        final Map<String, String> fingerprints = new HashMap<>();
        final Set<String> overwritten = new HashSet<>();
        /** {@code void name()} methods to call after the super call of every constructor: method name, mixin name */
        final List<String[]> initializers = new ArrayList<>();

        Context(ClassNode target) {
            this.target = target;
            if (checkFingerprints) {
                for (MethodNode method : target.methods) {
                    fingerprints.put(method.name + method.desc, fingerprint(method));
                }
            }
        }

        void injectInitializers() {
            if (initializers.isEmpty()) return;

            for (MethodNode method : target.methods) {
                if (!method.name.equals("<init>")) continue;
                MethodInsnNode call = findInitCall(method);
                if (call == null) {
                    throw new MixinException(target.name.replace('/', '.') + ".<init>" + method.desc + ": no super(...) call found");
                }
                // Constructors delegating with this(...) get initialized by the constructor they call
                if (!call.owner.equals(target.superName)) continue;

                InsnList calls = new InsnList();
                for (String[] initializer : initializers) {
                    calls.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    calls.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, target.name, initializer[0], "()V", false));
                    if (markChanges) method.invisibleAnnotations = mark(method.invisibleAnnotations, "calls @Initializer " + initializer[0] + " by " + initializer[1]);
                }
                method.instructions.insert(call, calls);
            }
        }
    }

    /** One mixin applied to one target */
    private final class Application {
        private final Context context;
        private final ClassNode target;
        private final ClassNode mixin;
        /** Copy of the mixin with all mixin types replaced by their targets, members in the same order */
        private final ClassNode remapped;
        private final String tag;
        /** Names the originals of methods surrounded by this mixin get */
        private final Set<String> originalNames = new HashSet<>();
        /** name + desc + static-ness of the methods surrounded by this mixin */
        private final Set<String> surrounded = new HashSet<>();
        private final Set<String> addedFinalFields = new HashSet<>();
        private final List<MethodNode> initializers = new ArrayList<>();
        private MethodNode staticInitializer;

        Application(Context context, ClassNode mixin) {
            this.context = context;
            this.target = context.target;
            this.mixin = mixin;
            this.tag = mixin.name.substring(Math.max(mixin.name.lastIndexOf('/'), mixin.name.lastIndexOf('$')) + 1);

            if ((mixin.version & 0xFFFF) > (target.version & 0xFFFF)) {
                throw error("compiled for a newer class file version (" + (mixin.version & 0xFFFF) + ") than the target (" + (target.version & 0xFFFF) + ")");
            }
            this.remapped = remap();
        }

        private ClassNode remap() {
            Map<String, String> mapping = new HashMap<>(targetOf);
            for (MethodNode method : mixin.methods) {
                String key = mixin.name + "." + method.name + method.desc;
                AnnotationNode original = annotation(method, Original.class);
                if (original != null) {
                    String name = originalName((String) value(original, "value"));
                    originalNames.add(name);
                    mapping.put(key, name);
                } else if ((method.access & Opcodes.ACC_SYNTHETIC) != 0 && method.name.startsWith("lambda$")) {
                    // javac names lambdas lambda$method$0, keep them apart from the target's own lambdas
                    mapping.put(key, "lambda$" + tag + "$" + method.name.substring("lambda$".length()));
                }
            }

            ClassNode node = new ClassNode();
            mixin.accept(new ClassRemapper(node, new SimpleRemapper(mapping)));
            return node;
        }

        private String originalName(String method) {
            return method + "$original$" + tag;
        }

        void overwrite() {
            for (int i = 0; i < mixin.methods.size(); i++) {
                AnnotationNode overwrite = annotation(mixin.methods.get(i), Overwrite.class);
                if (overwrite == null) continue;
                MethodNode method = remapped.methods.get(i);

                MethodNode original = targetMethod(method, "@Overwrite");
                checkFingerprint("@Overwrite " + describe(method), original, overwrite);
                if (!context.overwritten.add(method.name + method.desc)) {
                    throw error("@Overwrite " + describe(method) + ": overwritten by more than one mixin");
                }
                if (method.name.equals("<init>")) checkConstructorCall(method, "@Overwrite");

                prepare(method);
                original.instructions = method.instructions;
                original.tryCatchBlocks = method.tryCatchBlocks;
                original.localVariables = method.localVariables;
                original.visibleLocalVariableAnnotations = null;
                original.invisibleLocalVariableAnnotations = null;
                original.maxStack = method.maxStack;
                original.maxLocals = method.maxLocals;
                mark(original, "@Overwrite");
            }
        }

        /** Runs on the original method bodies, before surrounds rename them */
        void modifyConstants() {
            for (int i = 0; i < mixin.methods.size(); i++) {
                MethodNode source = mixin.methods.get(i);
                AnnotationNode annotation = constantAnnotation(source.invisibleAnnotations, source.visibleAnnotations);
                if (annotation == null) continue;
                MethodNode handler = remapped.methods.get(i);
                Type type = CONSTANT_TYPES.get(annotation.desc);
                String where = annotationName(annotation) + " " + describe(handler);

                Type[] parameters = Type.getArgumentTypes(handler.desc);
                boolean takesOriginal = parameters.length == 1;
                if (handler.name.startsWith("<") || parameters.length > 1 || (takesOriginal && !sameStackType(parameters[0], type)) || !sameStackType(Type.getReturnType(handler.desc), type)) {
                    String name = type.getClassName();
                    throw error(where + ": has to be " + name + " name(" + name + " original) or " + name + " name(), or a field of type " + name);
                }

                boolean isStatic = isStatic(handler.access);
                handler.access = (handler.access & ~(Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PRIVATE;
                replaceConstant(where, annotation, isStatic, handler.name + "()", (method, match) -> {
                    MethodInsnNode call = new MethodInsnNode(isStatic ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, target.name, handler.name, handler.desc, false);
                    if (!isStatic) method.instructions.insertBefore(match, new VarInsnNode(Opcodes.ALOAD, 0));
                    if (takesOriginal) {
                        method.instructions.insert(match, call);
                    } else {
                        method.instructions.set(match, call);
                    }
                });
                add(handler);
                mark(handler, annotationName(annotation));
            }

            // Fields are added (or shadowed) in merge()
            for (int i = 0; i < mixin.fields.size(); i++) {
                FieldNode source = mixin.fields.get(i);
                AnnotationNode annotation = constantAnnotation(source.invisibleAnnotations, source.visibleAnnotations);
                if (annotation == null) continue;
                FieldNode field = remapped.fields.get(i);
                Type type = CONSTANT_TYPES.get(annotation.desc);
                String where = annotationName(annotation) + " field " + field.name;
                if (!sameStackType(Type.getType(field.desc), type)) {
                    throw error(where + ": has to be of type " + type.getClassName());
                }

                boolean isStatic = isStatic(field.access);
                replaceConstant(where, annotation, isStatic, field.name, (method, match) -> {
                    InsnList read = new InsnList();
                    if (!isStatic) read.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    read.add(new FieldInsnNode(isStatic ? Opcodes.GETSTATIC : Opcodes.GETFIELD, target.name, field.name, field.desc));
                    method.instructions.insertBefore(match, read);
                    method.instructions.remove(match);
                });
            }
        }

        /**
         * Replaces the occurrences of the annotated constant in its target method.
         *
         * @param isStatic false if the replacement needs {@code this}
         */
        private void replaceConstant(String where, AnnotationNode annotation, boolean isStatic, String replacement, java.util.function.BiConsumer<MethodNode, AbstractInsnNode> replace) {
            MethodNode method = constantTarget(where, (String) value(annotation, "method"));
            if (context.overwritten.contains(method.name + method.desc)) {
                throw error(where + ": " + describe(method) + " is overwritten, change the constant in the overwrite");
            }
            checkFingerprint(where, method, annotation);
            if (!isStatic && isStatic(method.access)) {
                throw error(where + ": " + describe(method) + " is static, so the replacement has to be static");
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
            Object ordinalValue = value(annotation, "ordinal");
            int ordinal = ordinalValue == null ? -1 : (Integer) ordinalValue;
            AbstractInsnNode initCall = method.name.equals("<init>") ? findInitCall(method) : null;
            boolean beforeInitCall = initCall != null;

            List<AbstractInsnNode> matches = new ArrayList<>();
            for (AbstractInsnNode insn : method.instructions) {
                if (insn == initCall) beforeInitCall = false;
                if (!matches(insn, bytecodeConstant)) continue;
                if (!isStatic && beforeInitCall) throw error(where + ": the constant is used before super(...), the replacement has to be static");
                matches.add(insn);
            }
            if (matches.isEmpty()) throw error(where + ": constant " + describeConstant(constant) + " not found in " + describe(method));
            if (ordinal >= matches.size()) throw error(where + ": ordinal " + ordinal + ", but " + describe(method) + " has only " + matches.size() + " occurrences of " + describeConstant(constant));
            if (ordinal >= 0) matches = List.of(matches.get(ordinal));

            for (AbstractInsnNode match : matches) {
                replace.accept(method, match);
            }
            mark(method, annotationName(annotation) + " " + describeConstant(constant) + " -> " + replacement);
        }

        private void checkFingerprint(String where, MethodNode method, AnnotationNode annotation) {
            if (!checkFingerprints) return;
            String actual = context.fingerprints.get(method.name + method.desc);
            Object since = value(annotation, "since");
            String prefix = mixinName() + " -> " + target.name.replace('/', '.') + ": " + where + ": ";
            if (since == null || ((String) since).isEmpty()) {
                fingerprintProblems.add(prefix + "add since = \"" + actual + "\"");
            } else if (!since.equals(actual)) {
                fingerprintProblems.add(prefix + describe(method) + " changed since \"" + since + "\", review the mixin, then set since = \"" + actual + "\"");
            }
        }

        private MethodNode constantTarget(String where, String spec) {
            int descStart = spec.indexOf('(');
            String name = descStart < 0 ? spec : spec.substring(0, descStart);
            String desc = descStart < 0 ? null : spec.substring(descStart);

            List<MethodNode> candidates = new ArrayList<>();
            for (MethodNode method : target.methods) {
                if (method.name.equals(name) && (desc == null || method.desc.equals(desc))) candidates.add(method);
            }
            if (candidates.isEmpty()) throw error(where + ": no method " + spec + " in target");
            if (candidates.size() > 1) {
                throw error(where + ": " + name + " is overloaded, add the descriptor: " + candidates.stream().map(m -> name + m.desc).toList());
            }
            MethodNode method = candidates.get(0);
            if ((method.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0) throw error(where + ": " + describe(method) + " has no body");
            return method;
        }

        /** Every constant annotation takes exactly its own type */
        private boolean sameStackType(Type type, Type constantType) {
            return type.equals(constantType);
        }

        private boolean matches(AbstractInsnNode insn, Object constant) {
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

        private String describeConstant(Object constant) {
            if (constant instanceof String string) return '"' + string + '"';
            if (constant instanceof Character character) return "'" + character + "'";
            if (constant instanceof Type type) return type.getClassName() + ".class";
            if (constant instanceof Long) return constant + "L";
            if (constant instanceof Float) return constant + "F";
            return String.valueOf(constant);
        }

        void merge() {
            for (String itf : remapped.interfaces) {
                if (target.interfaces.contains(itf)) continue;
                target.interfaces.add(itf);
                if (markChanges) target.invisibleAnnotations = Bytecode.mark(target.invisibleAnnotations, "implements " + itf.replace('/', '.') + " by " + mixinName());
            }

            for (int i = 0; i < mixin.fields.size(); i++) {
                mergeField(mixin.fields.get(i), remapped.fields.get(i));
            }

            List<MethodNode> originalStubs = new ArrayList<>();
            for (int i = 0; i < mixin.methods.size(); i++) {
                MethodNode source = mixin.methods.get(i);
                MethodNode method = remapped.methods.get(i);

                if (method.name.equals("<clinit>")) {
                    staticInitializer = method;
                } else if (annotation(source, Overwrite.class) != null || constantAnnotation(source.invisibleAnnotations, source.visibleAnnotations) != null) {
                    // applied in overwrite() and modifyConstants()
                } else if (method.name.equals("<init>")) {
                    mergeConstructor(source, method);
                } else if (annotation(source, Shadow.class) != null) {
                    targetMethod(method, "@Shadow");
                } else if (annotation(source, Original.class) != null) {
                    originalStubs.add(source);
                } else if (annotation(source, Surround.class) != null) {
                    surround(method, annotation(source, Surround.class));
                } else if (annotation(source, Initializer.class) != null) {
                    if (isStatic(method.access) || !method.desc.equals("()V")) {
                        throw error("@Initializer " + describe(method) + ": has to be an instance method void " + method.name + "()");
                    }
                    method.access = (method.access & ~(Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PRIVATE;
                    add(method);
                    mark(method, "@Initializer");
                    initializers.add(method);
                    context.initializers.add(new String[]{method.name, mixinName()});
                } else if (annotation(source, Add.class) != null || (source.access & Opcodes.ACC_SYNTHETIC) != 0) {
                    // Synthetic methods are lambdas and bridges javac generated for the mixin code
                    if ((method.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0) {
                        throw error("@Add " + describe(method) + ": needs a body, use @Shadow or @Original for declarations");
                    }
                    add(method);
                    if ((source.access & Opcodes.ACC_SYNTHETIC) == 0) mark(method, "@Add");
                } else {
                    throw error(describe(method) + ": needs @Add, @Shadow, @Overwrite, @Surround, @Original, @Initializer or a @ModifyConstant");
                }
            }

            for (MethodNode stub : originalStubs) {
                String surroundedMethod = (String) value(annotation(stub, Original.class), "value");
                if (!surrounded.contains(surroundedMethod + stub.desc + isStatic(stub.access))) {
                    throw error("@Original(\"" + surroundedMethod + "\") " + describe(stub) + ": this mixin has no @Surround " + surroundedMethod + stub.desc);
                }
            }

            for (MethodNode initializer : initializers) {
                for (AbstractInsnNode insn : initializer.instructions) {
                    if (insn instanceof FieldInsnNode field && insn.getOpcode() == Opcodes.PUTFIELD && field.owner.equals(target.name) && addedFinalFields.contains(field.name)) {
                        throw error("@Initializer " + describe(initializer) + ": assigns final field " + field.name + ", remove final");
                    }
                }
            }

            for (InnerClassNode inner : remapped.innerClasses) {
                if (inner.name.equals(target.name) || inner.name.startsWith(mixin.name + "$")) continue;
                if (target.innerClasses.stream().noneMatch(existing -> existing.name.equals(inner.name))) {
                    target.innerClasses.add(inner);
                }
            }
        }

        private void mergeField(FieldNode source, FieldNode field) {
            FieldNode existing = findField(target, field.name);

            if (annotation(source, Shadow.class) != null) {
                if (existing == null || !existing.desc.equals(field.desc)) {
                    throw error("@Shadow field " + field.name + " " + field.desc + ": no such field in target");
                }
                if (isStatic(existing.access) != isStatic(field.access)) {
                    throw error("@Shadow field " + field.name + ": static-ness differs from target");
                }
                return;
            }

            AnnotationNode constant = constantAnnotation(source.invisibleAnnotations, source.visibleAnnotations);
            if (annotation(source, Add.class) == null && constant == null && (field.access & Opcodes.ACC_SYNTHETIC) == 0) {
                throw error("field " + field.name + ": needs @Add, @Shadow or a @ModifyConstant");
            }
            if (existing != null) {
                // e.g. $assertionsDisabled, both sides initialize it the same way
                if ((field.access & Opcodes.ACC_SYNTHETIC) != 0 && existing.desc.equals(field.desc)) return;
                throw error("field " + field.name + ": target already has a field with this name");
            }
            strip(field.visibleAnnotations);
            strip(field.invisibleAnnotations);
            target.fields.add(field);
            if ((field.access & Opcodes.ACC_SYNTHETIC) == 0 && markChanges) {
                field.invisibleAnnotations = Bytecode.mark(field.invisibleAnnotations, (constant == null ? "@Add" : annotationName(constant)) + " by " + mixinName());
            }
            if (!isStatic(field.access) && (field.access & Opcodes.ACC_FINAL) != 0) addedFinalFields.add(field.name);
        }

        private void mergeConstructor(MethodNode source, MethodNode constructor) {
            if (annotation(source, Add.class) != null) {
                if (findMethod(target, "<init>", constructor.desc) != null) {
                    throw error("@Add " + describe(constructor) + ": target already has this constructor");
                }
                checkConstructorCall(constructor, "@Add");
                add(constructor);
                mark(constructor, "@Add");
            } else if (annotation(source, Surround.class) != null) {
                surroundConstructor(constructor, annotation(source, Surround.class));
            } else {
                // Constructor that only exists so the mixin compiles, e.g. javac's default constructor
                MethodInsnNode call = findInitCall(constructor);
                if (call == null || !onlyReturnAfter(call)) {
                    throw error(describe(constructor) + ": constructors without annotation must be empty (use @Initializer to initialize added fields), or annotate it with @Add, @Overwrite or @Surround");
                }
            }
        }

        private void surround(MethodNode method, AnnotationNode surround) {
            MethodNode original = targetMethod(method, "@Surround");
            checkFingerprint("@Surround " + describe(method), original, surround);
            String originalName = originalName(method.name);
            if (findMethod(target, originalName, method.desc) != null) {
                throw error("@Surround " + describe(method) + ": surrounded twice by mixins named " + tag);
            }

            prepare(method);
            takeOver(original, method);
            original.name = originalName;
            target.methods.add(method);
            mark(method, "@Surround");
            mark(original, "original of @Surround");
            surrounded.add(method.name + method.desc + isStatic(method.access));
        }

        private void surroundConstructor(MethodNode constructor, AnnotationNode surround) {
            MethodNode original = targetMethod(constructor, "@Surround");
            checkFingerprint("@Surround " + describe(constructor), original, surround);
            MethodInsnNode call = findInitCall(constructor);
            if (call == null || !call.owner.equals(target.superName)) {
                throw error("@Surround " + describe(constructor) + ": has to call super(...), the mixin has to extend " + target.superName.replace('/', '.'));
            }

            // The original stays a constructor (only constructors may initialize this), with unique extra parameters
            String originalDesc = constructor.desc;
            int extraParameters = 0;
            do {
                originalDesc = withExtraParameter(originalDesc, VOID_DESC);
                extraParameters++;
            } while (findMethod(target, "<init>", originalDesc) != null);

            prepare(constructor);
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
            mark(constructor, "@Surround");
            mark(original, "original of @Surround");
        }

        /** The replacement takes over access, signature and annotations, the original becomes private and synthetic. */
        private void takeOver(MethodNode original, MethodNode replacement) {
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

        void mergeStaticInitializer() {
            if (staticInitializer == null) return;
            prepare(staticInitializer);

            int returns = 0;
            for (AbstractInsnNode insn : staticInitializer.instructions) {
                if (insn.getOpcode() == Opcodes.RETURN) returns++;
            }
            if (returns != 1 || !onlyReturnAfter(lastBefore(staticInitializer))) {
                throw error("static initializer has to end with its only return");
            }

            if (markChanges) target.invisibleAnnotations = Bytecode.mark(target.invisibleAnnotations, "static initializer extended by " + mixinName());
            MethodNode targetInitializer = findMethod(target, "<clinit>", "()V");
            if (targetInitializer == null) {
                target.methods.add(staticInitializer);
                return;
            }

            // Run after the static initializer of the target, i.e. before each of its returns
            List<AbstractInsnNode> targetReturns = new ArrayList<>();
            for (AbstractInsnNode insn : targetInitializer.instructions) {
                if (insn.getOpcode() == Opcodes.RETURN) targetReturns.add(insn);
            }
            for (AbstractInsnNode targetReturn : targetReturns) {
                InsnList code = copy(staticInitializer, targetInitializer);
                for (AbstractInsnNode insn : code.toArray()) {
                    if (insn.getOpcode() == Opcodes.RETURN) code.remove(insn);
                }
                targetInitializer.instructions.insertBefore(targetReturn, code);
            }
        }

        /** The instruction before the last real instruction, so onlyReturnAfter checks that the method ends with return. */
        private AbstractInsnNode lastBefore(MethodNode method) {
            AbstractInsnNode last = method.instructions.getLast();
            while (last != null && last.getOpcode() != Opcodes.RETURN) last = last.getPrevious();
            return last == null ? method.instructions.getFirst() : last.getPrevious();
        }

        private void add(MethodNode method) {
            if (findMethod(target, method.name, method.desc) != null) {
                throw error(describe(method) + ": target already has this method");
            }
            prepare(method);
            target.methods.add(method);
        }

        private MethodNode targetMethod(MethodNode method, String annotation) {
            MethodNode original = findMethod(target, method.name, method.desc);
            if (original == null) throw error(annotation + " " + describe(method) + ": no such method in target");
            if (isStatic(original.access) != isStatic(method.access)) {
                throw error(annotation + " " + describe(method) + ": static-ness differs from target");
            }
            if (!annotation.equals("@Shadow") && (original.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0) {
                throw error(annotation + " " + describe(method) + ": target method has no body");
            }
            return original;
        }

        private void checkConstructorCall(MethodNode constructor, String annotation) {
            MethodInsnNode call = findInitCall(constructor);
            if (call == null) throw error(annotation + " " + describe(constructor) + ": no super(...) call found");
            if (!call.owner.equals(target.superName) && !call.owner.equals(target.name)) {
                throw error(annotation + " " + describe(constructor) + ": calls a constructor of " + call.owner.replace('/', '.') + ", the mixin has to extend " + target.superName.replace('/', '.'));
            }
        }

        /** Last fixes on mixin code before it is moved into the target. */
        private void prepare(MethodNode method) {
            strip(method.visibleAnnotations);
            strip(method.invisibleAnnotations);

            for (AbstractInsnNode insn : method.instructions) {
                if (!(insn instanceof MethodInsnNode call)) continue;

                // Renamed originals are private
                if (call.owner.equals(target.name) && originalNames.contains(call.name) && call.getOpcode() != Opcodes.INVOKESTATIC) {
                    call.setOpcode(Opcodes.INVOKESPECIAL);
                    call.itf = false;
                }
                // super.foo() only means the same in the target if both have the same superclass
                if (call.getOpcode() == Opcodes.INVOKESPECIAL && !call.name.equals("<init>") && call.owner.equals(remapped.superName) && !remapped.superName.equals(target.superName)) {
                    throw error(describe(method) + ": calls super." + call.name + ", the mixin has to extend " + target.superName.replace('/', '.'));
                }
            }
        }

        private void mark(MethodNode method, String change) {
            if (markChanges) method.invisibleAnnotations = Bytecode.mark(method.invisibleAnnotations, change + " by " + mixinName());
        }

        private String mixinName() {
            return mixin.name.replace('/', '.');
        }

        private String describe(MethodNode method) {
            return method.name + method.desc;
        }

        private MixinException error(String message) {
            return new MixinException(mixin.name.replace('/', '.') + " -> " + target.name.replace('/', '.') + ": " + message);
        }
    }
}
