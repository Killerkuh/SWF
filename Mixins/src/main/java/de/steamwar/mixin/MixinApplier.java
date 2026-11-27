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
 * (MixinTool) on the library jars, so both see the same result.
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

    private static boolean isRedirect(MethodNode method) {
        return annotation(method, Redirect.Call.class) != null || annotation(method, Redirect.Calls.class) != null
                || annotation(method, Redirect.Field.class) != null || annotation(method, Redirect.Fields.class) != null;
    }

    /** A repeatable annotation, given once or in its container */
    @SuppressWarnings("unchecked")
    private static List<AnnotationNode> repeated(MethodNode method, Class<?> single, Class<?> container) {
        List<AnnotationNode> annotations = new ArrayList<>();
        AnnotationNode one = annotation(method, single);
        if (one != null) annotations.add(one);
        AnnotationNode many = annotation(method, container);
        if (many != null) annotations.addAll((List<AnnotationNode>) value(many, "value"));
        return annotations;
    }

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

    /** Sorted by name, so mixins on the same target are always applied in the same order */
    private final Map<String, ClassNode> mixins = new TreeMap<>();
    /** mixin -> targets */
    private final Map<String, List<String>> targetsOf = new HashMap<>();
    private final Map<String, List<ClassNode>> byTarget = new HashMap<>();
    /** Classes made public with @Accessible on the mixin class */
    private final Set<String> accessibleClasses = new HashSet<>();
    /** Classes made non-final with @Extendable on the mixin class */
    private final Set<String> extendableClasses = new HashSet<>();
    /** All classes to transform: mixin targets and the outer classes of accessible nested classes */
    private final Set<String> targets = new HashSet<>();
    /** Put {@link Patched} on everything that changes, for the mixed jars of the build */
    private final boolean markChanges;
    private final Fingerprints fingerprintCheck;
    private final List<String> fingerprintProblems = new ArrayList<>();

    /** How the since fingerprints of the target methods are checked */
    public enum Fingerprints {
        /** Not checked */
        IGNORE,
        /** Missing and outdated ones are collected in {@link #fingerprintProblems()}, for the build */
        COLLECT,
        /**
         * The first missing or outdated one throws, for the agent: the server runs a different jar than the build
         * compiled the mixins against
         */
        ENFORCE
    }

    /** No markers, no fingerprint checks */
    public MixinApplier(Collection<ClassNode> mixinNodes) {
        this(mixinNodes, false, Fingerprints.IGNORE);
    }

    public MixinApplier(Collection<ClassNode> mixinNodes, boolean markChanges, boolean checkFingerprints) {
        this(mixinNodes, markChanges, checkFingerprints ? Fingerprints.COLLECT : Fingerprints.IGNORE);
    }

    public MixinApplier(Collection<ClassNode> mixinNodes, boolean markChanges, Fingerprints fingerprintCheck) {
        this.markChanges = markChanges;
        this.fingerprintCheck = fingerprintCheck;
        for (ClassNode node : mixinNodes) {
            List<String> targets = targetsOf(node);
            if (targets == null) throw new MixinException(node.name.replace('/', '.') + " is not annotated with @Mixin");
            if (mixins.put(node.name, node) != null) throw new MixinException("Mixin " + node.name.replace('/', '.') + " exists twice");
            targetsOf.put(node.name, targets);
        }
        for (ClassNode node : mixins.values()) {
            boolean accessible = annotation(node.invisibleAnnotations, node.visibleAnnotations, Accessible.class) != null;
            boolean extendable = annotation(node.invisibleAnnotations, node.visibleAnnotations, Extendable.class) != null;
            for (String target : targetsOf.get(node.name)) {
                byTarget.computeIfAbsent(target, t -> new ArrayList<>()).add(node);
                targets.add(target);
                if (accessible) accessibleClasses.add(target);
                if (extendable) extendableClasses.add(target);
                // javac also reads the access of a nested class from the InnerClasses entry of its outer class
                if ((accessible || extendable) && target.contains("$")) targets.add(target.substring(0, target.lastIndexOf('$')));
            }
        }
        // Ascending priority, the list is in name order already and the sort is stable
        for (List<ClassNode> classMixins : byTarget.values()) {
            classMixins.sort(Comparator.comparingInt(MixinApplier::priorityOf));
        }
    }

    public static boolean isMixin(ClassNode node) {
        return annotation(node.invisibleAnnotations, node.visibleAnnotations, Mixin.class) != null;
    }

    /**
     * @return internal names of the targets, or null if the class is not a mixin
     */
    public static List<String> targetsOf(ClassNode node) {
        AnnotationNode mixin = annotation(node.invisibleAnnotations, node.visibleAnnotations, Mixin.class);
        if (mixin == null) return null;

        Set<String> targets = new LinkedHashSet<>();
        if (value(mixin, "value") instanceof List<?> types) {
            for (Object type : types) targets.add(((Type) type).getInternalName());
        }
        if (value(mixin, "target") instanceof List<?> names) {
            for (Object name : names) targets.add(((String) name).replace('.', '/'));
        }
        if (targets.isEmpty()) throw new MixinException(node.name.replace('/', '.') + ": @Mixin needs a target class");
        return List.copyOf(targets);
    }

    /** Internal names of all classes that have mixins, or that are outer classes of classes made accessible */
    public Set<String> targets() {
        return Collections.unmodifiableSet(targets);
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
        boolean innerClassesChanged = patchInnerClasses(target);
        List<ClassNode> classMixins = byTarget.get(target.name);
        if (classMixins == null) return innerClassesChanged;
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
        context.fillCopyConstructors();
        context.injectInitializers();
        applications.forEach(Application::mergeStaticInitializer);
        return true;
    }

    private static int priorityOf(ClassNode mixin) {
        Object priority = value(annotation(mixin.invisibleAnnotations, mixin.visibleAnnotations, Priority.class), "value");
        return priority == null ? Priority.DEFAULT : (Integer) priority;
    }

    /** InnerClasses entries of classes made accessible or extendable, in any class that lists them */
    private boolean patchInnerClasses(ClassNode node) {
        boolean changed = false;
        for (InnerClassNode inner : node.innerClasses) {
            if (accessibleClasses.contains(inner.name)) {
                inner.access = makePublic(inner.access);
                changed = true;
            }
            if (extendableClasses.contains(inner.name)) {
                inner.access &= ~Opcodes.ACC_FINAL;
                changed = true;
            }
        }
        if (changed && markChanges) node.invisibleAnnotations = mark(node.invisibleAnnotations, "nested classes made @Accessible or @Extendable");
        return changed;
    }

    /** State shared by all mixins of one target */
    private final class Context {
        final ClassNode target;
        /** name + desc -> fingerprint of the methods before any mixin changed them */
        final Map<String, String> fingerprints = new HashMap<>();
        final Set<String> overwritten = new HashSet<>();
        /** {@code void name()} methods to call after the super call of every constructor: method name, mixin name */
        final List<String[]> initializers = new ArrayList<>();
        /** Generated copy constructors, filled once all mixins added their fields */
        final List<MethodNode> copyConstructors = new ArrayList<>();

        Context(ClassNode target) {
            this.target = target;
            if (fingerprintCheck != Fingerprints.IGNORE) {
                for (MethodNode method : target.methods) {
                    fingerprints.put(method.name + method.desc, fingerprint(method));
                }
            }
        }

        /** super(), then this.field = original.field for every instance field of the target */
        void fillCopyConstructors() {
            for (MethodNode copy : copyConstructors) {
                copy.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                copy.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, target.superName, "<init>", "()V", false));
                for (FieldNode field : target.fields) {
                    if (isStatic(field.access)) continue;
                    copy.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    copy.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    copy.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, target.name, field.name, field.desc));
                    copy.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, target.name, field.name, field.desc));
                }
                copy.instructions.add(new InsnNode(Opcodes.RETURN));
                copy.maxLocals = 2;
                copy.maxStack = 3;
            }
        }

        void injectInitializers() {
            if (initializers.isEmpty()) return;

            for (MethodNode method : target.methods) {
                if (!method.name.equals("<init>")) continue;
                // A copy takes the initialized fields of its original
                if (copyConstructors.contains(method)) continue;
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
            // Types of other mixins are only known for mixins with one target
            Map<String, String> mapping = new HashMap<>();
            targetsOf.forEach((name, targets) -> {
                if (targets.size() == 1) mapping.put(name, targets.get(0));
            });
            mapping.put(mixin.name, target.name);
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
                List<AnnotationNode> annotations = constantAnnotations(source.invisibleAnnotations, source.visibleAnnotations);
                if (annotations.isEmpty()) continue;
                MethodNode handler = remapped.methods.get(i);
                boolean isStatic = isStatic(handler.access);
                Type[] parameters = Type.getArgumentTypes(handler.desc);
                boolean takesOriginal = parameters.length == 1;
                handler.access = (handler.access & ~(Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PRIVATE;

                for (AnnotationNode annotation : annotations) {
                    Type type = CONSTANT_TYPES.get(annotation.desc);
                    String where = annotationName(annotation) + " " + describe(handler);
                    if (handler.name.startsWith("<") || parameters.length > 1 || (takesOriginal && !sameStackType(parameters[0], type)) || !sameStackType(Type.getReturnType(handler.desc), type)) {
                        String name = type.getClassName();
                        throw error(where + ": has to be " + name + " name(" + name + " original) or " + name + " name(), or a field of type " + name);
                    }
                    replaceConstant(where, annotation, isStatic, handler.name + "()", (method, match) -> {
                        MethodInsnNode call = new MethodInsnNode(isStatic ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, target.name, handler.name, handler.desc, false);
                        if (!isStatic) method.instructions.insertBefore(match, new VarInsnNode(Opcodes.ALOAD, 0));
                        if (takesOriginal) {
                            method.instructions.insert(match, call);
                        } else {
                            method.instructions.set(match, call);
                        }
                    });
                }
                add(handler);
                mark(handler, annotationName(annotations.get(0)));
            }

            for (int i = 0; i < mixin.methods.size(); i++) {
                MethodNode source = mixin.methods.get(i);
                List<AnnotationNode> calls = repeated(source, Redirect.Call.class, Redirect.Calls.class);
                List<AnnotationNode> fields = repeated(source, Redirect.Field.class, Redirect.Fields.class);
                if (calls.isEmpty() && fields.isEmpty()) continue;
                MethodNode handler = remapped.methods.get(i);
                if (!isStatic(handler.access) || handler.name.startsWith("<")) {
                    throw error("@Redirect " + describe(handler) + ": redirect handlers have to be static methods");
                }
                handler.access = (handler.access & ~(Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PRIVATE;
                boolean self = selfParameter(source, handler);
                for (AnnotationNode call : calls) redirectCall(handler, call, self);
                for (AnnotationNode field : fields) redirectField(handler, field, self);
                add(handler);
                mark(handler, "@Redirect");
            }

            // Fields are added (or shadowed) in merge()
            for (int i = 0; i < mixin.fields.size(); i++) {
                FieldNode source = mixin.fields.get(i);
                FieldNode field = remapped.fields.get(i);
                boolean isStatic = isStatic(field.access);
                for (AnnotationNode annotation : constantAnnotations(source.invisibleAnnotations, source.visibleAnnotations)) {
                    Type type = CONSTANT_TYPES.get(annotation.desc);
                    String where = annotationName(annotation) + " field " + field.name;
                    if (!sameStackType(Type.getType(field.desc), type)) {
                        throw error(where + ": has to be of type " + type.getClassName());
                    }
                    replaceConstant(where, annotation, isStatic, field.name, (method, match) -> {
                        InsnList read = new InsnList();
                        if (!isStatic) read.add(new VarInsnNode(Opcodes.ALOAD, 0));
                        read.add(new FieldInsnNode(isStatic ? Opcodes.GETSTATIC : Opcodes.GETFIELD, target.name, field.name, field.desc));
                        method.instructions.insertBefore(match, read);
                        method.instructions.remove(match);
                    });
                }
            }
        }

        /**
         * @return whether the last parameter of the redirect handler is annotated with {@link Self}, checks that no
         * other parameter is and that its type is the mixin or the target
         */
        private boolean selfParameter(MethodNode source, MethodNode handler) {
            List<AnnotationNode>[] annotations = source.invisibleParameterAnnotations;
            if (annotations == null) return false;
            Type[] parameters = Type.getArgumentTypes(handler.desc);
            String selfDesc = Type.getDescriptor(Self.class);
            boolean self = false;
            for (int i = 0; i < annotations.length; i++) {
                if (annotations[i] == null || annotations[i].stream().noneMatch(a -> a.desc.equals(selfDesc))) continue;
                if (i != parameters.length - 1) throw error("@Redirect " + describe(handler) + ": the @Self parameter has to be the last one");
                self = true;
            }
            if (self && !parameters[parameters.length - 1].getInternalName().equals(target.name)) {
                throw error("@Redirect " + describe(handler) + ": the @Self parameter has to be of the mixin type or " + target.name.replace('/', '.'));
            }
            return self;
        }

        /** Parameters of the redirect handler without the {@link Self} parameter */
        private static Type[] redirectedParameters(MethodNode handler, boolean self) {
            Type[] parameters = Type.getArgumentTypes(handler.desc);
            return self ? Arrays.copyOf(parameters, parameters.length - 1) : parameters;
        }

        private void redirectCall(MethodNode handler, AnnotationNode annotation, boolean self) {
            String where = "@Redirect.Call " + describe(handler);
            String owner = ((Type) value(annotation, "owner")).getInternalName();
            String name = (String) value(annotation, "name");
            Type[] parameters = redirectedParameters(handler, self);
            Type returnType = Type.getReturnType(handler.desc);
            String staticDesc = Type.getMethodDescriptor(returnType, parameters);
            // A virtual call passes its receiver as first parameter
            String virtualDesc = parameters.length > 0 && parameters[0].getSort() >= Type.ARRAY
                    ? Type.getMethodDescriptor(returnType, Arrays.copyOfRange(parameters, 1, parameters.length)) : null;

            MethodNode method = codeTarget(where, (String) value(annotation, "method"));
            List<AbstractInsnNode> matches = new ArrayList<>();
            Set<String> sameName = new TreeSet<>();
            for (AbstractInsnNode insn : method.instructions) {
                if (!(insn instanceof MethodInsnNode call) || !call.name.equals(name)) continue;
                boolean isStaticCall = call.getOpcode() == Opcodes.INVOKESTATIC;
                sameName.add(call.owner.replace('/', '.') + "." + call.name + call.desc + (isStaticCall ? " (static)" : ""));
                if (call.owner.equals(owner) && call.desc.equals(isStaticCall ? staticDesc : virtualDesc)) matches.add(call);
            }
            String calls = sameName.isEmpty() ? "no calls named " + name : "calls named " + name + ": " + sameName;
            redirect(where, annotation, method, matches, "call " + owner.replace('/', '.') + "." + name + " matching " + describe(handler) + " (" + calls + ")",
                    "@Redirect.Call " + owner.replace('/', '.') + "." + name, handler, self);
        }

        private void redirectField(MethodNode handler, AnnotationNode annotation, boolean self) {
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
                throw error(where + ": has to be T name(), T name(Owner receiver), void name(T value) or void name(Owner receiver, T value), optionally with a last @Self parameter");
            }

            MethodNode method = codeTarget(where, (String) value(annotation, "method"));
            AbstractInsnNode initCall = method.name.equals("<init>") ? findInitCall(method) : null;
            boolean beforeInitCall = initCall != null;
            List<AbstractInsnNode> matches = new ArrayList<>();
            for (AbstractInsnNode insn : method.instructions) {
                if (insn == initCall) beforeInitCall = false;
                if (!(insn instanceof FieldInsnNode field) || field.getOpcode() != opcode || !field.owner.equals(owner) || !field.name.equals(name) || !field.desc.equals(fieldType.getDescriptor())) continue;
                // javac assigns e.g. this$0 before super(...), the uninitialized this cannot be passed to a method
                if (opcode == Opcodes.PUTFIELD && beforeInitCall) throw error(where + ": the field is written before super(...), that cannot be redirected");
                matches.add(field);
            }
            String access = switch (opcode) {
                case Opcodes.GETSTATIC -> "read of static field ";
                case Opcodes.GETFIELD -> "read of field ";
                case Opcodes.PUTSTATIC -> "write of static field ";
                default -> "write of field ";
            };
            redirect(where, annotation, method, matches, access + owner.replace('/', '.') + "." + name + " " + fieldType.getClassName(),
                    "@Redirect.Field " + owner.replace('/', '.') + "." + name, handler, self);
        }

        private void redirect(String where, AnnotationNode annotation, MethodNode method, List<AbstractInsnNode> matches, String description, String marker, MethodNode handler, boolean self) {
            if (context.overwritten.contains(method.name + method.desc)) {
                throw error(where + ": " + describe(method) + " is overwritten, change it in the overwrite");
            }
            if (self && isStatic(method.access)) throw error(where + ": " + describe(method) + " is static, it has no instance for @Self");
            checkFingerprint(where, method, annotation);
            if (matches.isEmpty()) throw error(where + ": no " + description + " in " + describe(method));

            List<AbstractInsnNode> selected = select(where, annotation, method, matches, marker.substring(marker.indexOf(' ') + 1));
            if (self && method.name.equals("<init>")) {
                // The uninitialized this cannot be passed to a method
                AbstractInsnNode initCall = findInitCall(method);
                for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null && insn != initCall; insn = insn.getNext()) {
                    if (selected.contains(insn)) throw error(where + ": redirected before super(...), where this cannot be passed as @Self");
                }
            }
            for (AbstractInsnNode match : selected) {
                if (self) method.instructions.insertBefore(match, new VarInsnNode(Opcodes.ALOAD, 0));
                method.instructions.set(match, new MethodInsnNode(Opcodes.INVOKESTATIC, target.name, handler.name, handler.desc, false));
            }
            mark(method, marker + " -> " + handler.name + "()");
        }

        /** The occurrences listed in ordinal, all of them if it is empty */
        @SuppressWarnings("unchecked")
        private List<AbstractInsnNode> select(String where, AnnotationNode annotation, MethodNode method, List<AbstractInsnNode> matches, String what) {
            List<Integer> ordinals = (List<Integer>) value(annotation, "ordinal");
            if (ordinals == null || ordinals.isEmpty()) return matches;

            List<AbstractInsnNode> selected = new ArrayList<>();
            for (int ordinal : new TreeSet<>(ordinals)) {
                if (ordinal < 0 || ordinal >= matches.size()) {
                    throw error(where + ": ordinal " + ordinal + ", but " + describe(method) + " has only " + matches.size() + " occurrences of " + what);
                }
                selected.add(matches.get(ordinal));
            }
            return selected;
        }

        /**
         * Replaces the occurrences of the annotated constant in its target method.
         *
         * @param isStatic false if the replacement needs {@code this}
         */
        private void replaceConstant(String where, AnnotationNode annotation, boolean isStatic, String replacement, java.util.function.BiConsumer<MethodNode, AbstractInsnNode> replace) {
            MethodNode method = codeTarget(where, (String) value(annotation, "method"));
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

            for (AbstractInsnNode match : select(where, annotation, method, matches, describeConstant(constant))) {
                replace.accept(method, match);
            }
            mark(method, annotationName(annotation) + " " + describeConstant(constant) + " -> " + replacement);
        }

        private void checkFingerprint(String where, MethodNode method, AnnotationNode annotation) {
            if (fingerprintCheck == Fingerprints.IGNORE) return;
            String actual = context.fingerprints.get(method.name + method.desc);
            Object since = value(annotation, "since");
            String prefix = mixinName() + " -> " + target.name.replace('/', '.') + ": " + where + ": ";
            // Mixins with several targets list one fingerprint per target
            boolean severalTargets = targetsOf.get(mixin.name).size() > 1;
            List<String> accepted = since == null ? List.of() : Arrays.stream(((String) since).split(",")).map(String::strip).filter(v -> !v.isEmpty()).toList();
            if (fingerprintCheck == Fingerprints.ENFORCE) {
                if (accepted.isEmpty()) {
                    throw error(where + ": has no since fingerprint, it was not built by the mixins Gradle plugin");
                }
                if (!accepted.contains(actual)) {
                    throw error(where + ": " + describe(method) + " on this server (fingerprint \"" + actual + "\") is not the one the mixin was built against (since \""
                            + since + "\"). The server runs a different jar than the build, update the build's server dependency and review the mixin.");
                }
                return;
            }
            if (accepted.isEmpty()) {
                fingerprintProblems.add(prefix + (severalTargets ? "add \"" + actual + "\" to since (comma separated, one per target)" : "add since = \"" + actual + "\""));
            } else if (!accepted.contains(actual)) {
                fingerprintProblems.add(prefix + describe(method) + " changed since \"" + since + "\", review the mixin, then "
                        + (severalTargets ? "replace this target's fingerprint in since with \"" + actual + "\"" : "set since = \"" + actual + "\""));
            }
        }

        private MethodNode codeTarget(String where, String spec) {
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
            if (annotation(mixin.invisibleAnnotations, mixin.visibleAnnotations, Accessible.class) != null) {
                target.access = makePublic(target.access);
                if (markChanges) target.invisibleAnnotations = Bytecode.mark(target.invisibleAnnotations, "@Accessible by " + mixinName());
            }
            if (annotation(mixin.invisibleAnnotations, mixin.visibleAnnotations, Extendable.class) != null) {
                if ((target.access & Opcodes.ACC_INTERFACE) != 0) throw error("@Extendable: interfaces are not final");
                target.access &= ~Opcodes.ACC_FINAL;
                if (markChanges) target.invisibleAnnotations = Bytecode.mark(target.invisibleAnnotations, "@Extendable by " + mixinName());
            }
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
                } else if (annotation(source, Overwrite.class) != null || !constantAnnotations(source.invisibleAnnotations, source.visibleAnnotations).isEmpty() || isRedirect(source)) {
                    // applied in overwrite() and modifyConstants()
                } else if (method.name.equals("<init>")) {
                    mergeConstructor(source, method);
                } else if (annotation(source, Shadow.class) != null) {
                    MethodNode shadowed = targetMethod(method, "@Shadow");
                    if (annotation(source, Accessible.class) != null) makeAccessible(shadowed);
                    if (annotation(source, Extendable.class) != null) makeExtendable(shadowed);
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
                    throw error(describe(method) + ": needs @Add, @Shadow, @Overwrite, @Surround, @Original, @Initializer, @CopyConstructor, a @ModifyConstant or a @Redirect");
                }
            }

            for (int i = 0; i < mixin.methods.size(); i++) {
                MethodNode source = mixin.methods.get(i);
                if (annotation(source, Accessible.class) != null && annotation(source, Shadow.class) == null) {
                    throw error("@Accessible " + describe(remapped.methods.get(i)) + ": only works together with @Shadow");
                }
                if (annotation(source, Extendable.class) != null && (annotation(source, Shadow.class) == null || source.name.startsWith("<"))) {
                    throw error("@Extendable " + describe(remapped.methods.get(i)) + ": only works on @Shadow methods");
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
                if (annotation(source, Accessible.class) != null && (existing.access & Opcodes.ACC_PUBLIC) == 0) {
                    existing.access = makePublic(existing.access);
                    if (markChanges) existing.invisibleAnnotations = Bytecode.mark(existing.invisibleAnnotations, "@Accessible by " + mixinName());
                }
                if (annotation(source, Mutable.class) != null && (existing.access & Opcodes.ACC_FINAL) != 0) {
                    existing.access &= ~Opcodes.ACC_FINAL;
                    if (markChanges) existing.invisibleAnnotations = Bytecode.mark(existing.invisibleAnnotations, "@Mutable by " + mixinName());
                }
                return;
            }
            if (annotation(source, Mutable.class) != null) throw error("@Mutable field " + field.name + ": only works together with @Shadow");
            if (annotation(source, Accessible.class) != null) throw error("@Accessible field " + field.name + ": only works together with @Shadow");

            List<AnnotationNode> constants = constantAnnotations(source.invisibleAnnotations, source.visibleAnnotations);
            AnnotationNode constant = constants.isEmpty() ? null : constants.get(0);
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
            if (annotation(source, CopyConstructor.class) != null) {
                String desc = "(L" + target.name + ";)V";
                if (!constructor.desc.equals(desc)) {
                    throw error("@CopyConstructor " + describe(constructor) + ": has to take exactly one parameter of type " + target.name.replace('/', '.'));
                }
                if (!target.superName.equals("java/lang/Object")) {
                    throw error("@CopyConstructor: the target extends " + target.superName.replace('/', '.') + ", fields of superclasses cannot be copied");
                }
                if (findMethod(target, "<init>", desc) != null) throw error("@CopyConstructor: target already has a constructor " + desc);

                MethodNode copy = new MethodNode(constructor.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED | Opcodes.ACC_PRIVATE), "<init>", desc, null, null);
                target.methods.add(copy);
                context.copyConstructors.add(copy);
                mark(copy, "@CopyConstructor");
            } else if (annotation(source, Shadow.class) != null) {
                MethodNode shadowed = findMethod(target, "<init>", constructor.desc);
                if (shadowed == null) throw error("@Shadow " + describe(constructor) + ": no such constructor in target");
                if (annotation(source, Accessible.class) != null) makeAccessible(shadowed);
            } else if (annotation(source, Add.class) != null) {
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
            if (method.invisibleParameterAnnotations != null) {
                for (List<AnnotationNode> parameter : method.invisibleParameterAnnotations) strip(parameter);
            }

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

        private void makeAccessible(MethodNode method) {
            if ((method.access & Opcodes.ACC_PUBLIC) != 0) return;
            // A public non-final method could be overridden, calls of the formerly private method would dispatch to it
            if ((method.access & Opcodes.ACC_PRIVATE) != 0 && !isStatic(method.access) && !method.name.equals("<init>")) {
                method.access |= Opcodes.ACC_FINAL;
            }
            method.access = makePublic(method.access);
            mark(method, "@Accessible");
        }

        private void makeExtendable(MethodNode method) {
            if ((method.access & Opcodes.ACC_PRIVATE) != 0) {
                throw error("@Extendable " + describe(method) + ": private methods cannot be overridden, add @Accessible");
            }
            if (isStatic(method.access)) throw error("@Extendable " + describe(method) + ": static methods cannot be overridden");
            if ((method.access & Opcodes.ACC_FINAL) == 0) return;
            method.access &= ~Opcodes.ACC_FINAL;
            mark(method, "@Extendable");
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
