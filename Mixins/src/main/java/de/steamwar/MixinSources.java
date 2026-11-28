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

import com.sun.source.tree.*;
import com.sun.source.util.JavacTask;
import com.sun.source.util.SourcePositions;
import com.sun.source.util.TreeScanner;
import com.sun.source.util.Trees;
import org.objectweb.asm.Type;

import javax.lang.model.element.Modifier;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Writes what the mixins change into the sources of their targets, for the sources jars next to the mixed jars: the
 * IDE then shows added members with their Javadoc, and where the other annotations changed something.
 * <ul>
 *     <li>{@code @Add}, {@code @Initializer}, redirect and constant handlers, static blocks: the member is copied
 *     from the mixin source, without the mixin annotations and with mixin types replaced by their targets</li>
 *     <li>{@code @Accessible}, {@code @Mutable}, {@code @Extendable}: the modifiers of the target member or class</li>
 *     <li>{@code @Overwrite}: the body of the target method</li>
 *     <li>{@code @Surround}: the mixin method takes the place of the target method, the original follows as the
 *     private method it is renamed to</li>
 *     <li>{@code @CopyConstructor}: a constructor copying the fields of the mixed class</li>
 *     <li>{@code @Redirect}, {@code @ModifyConstant}: a comment on the target method, the calls and constants in
 *     its source stay as they are</li>
 *     <li>Interfaces the mixin implements are added to the target</li>
 * </ul>
 * Every change is marked with a comment naming the mixin. Only for display: the build compiles against the mixed jars.
 * Members the patcher cannot find are skipped with a warning, the source stays readable.
 */
final class MixinSources {

    private static final String ANNOTATION_PACKAGE = "de.steamwar.mixin.";
    /** The annotations of de.steamwar.mixin, for wildcard imports */
    private static final Set<String> ANNOTATIONS = Set.of("Accessible", "Add", "CopyConstructor", "Extendable", "Initializer", "Mixin",
            "ModifyConstant", "Mutable", "Original", "Overwrite", "Patched", "Priority", "Redirect", "Self", "ServerType", "Shadow", "Surround");
    private static final Pattern KEYWORDS = Pattern.compile("\\b(public|protected|private|static|final|abstract|native|synchronized|transient|volatile|strictfp|default|sealed|non-sealed)\\b\\s*");

    private final List<Path> sourceDirs;
    /** mixin -> targets (internal names) */
    private final Function<String, List<String>> targetsOf;
    /** Internal names of all mixins */
    private final Set<String> mixins;

    MixinSources(List<Path> sourceDirs, Set<String> mixins, Function<String, List<String>> targetsOf) {
        this.sourceDirs = sourceDirs;
        this.mixins = mixins;
        this.targetsOf = targetsOf;
    }

    /** The source file of a class: nested classes are in the file of their outermost class */
    static String sourceFile(String internalName) {
        int nested = internalName.indexOf('$');
        return (nested < 0 ? internalName : internalName.substring(0, nested)) + ".java";
    }

    /**
     * @param text            source of the outermost class of the targets
     * @param targets         targets in this file
     * @param mixinsOf        target -> its mixins, in the order they are applied
     * @param instanceFields  target -> the instance fields of the mixed class, for copy constructors
     */
    String patch(String text, List<String> targets, Function<String, List<String>> mixinsOf, Function<String, List<String>> instanceFields) {
        for (String target : targets) {
            for (String mixin : mixinsOf.apply(target)) {
                try {
                    text = apply(text, target, mixin, instanceFields.apply(target));
                } catch (RuntimeException | IOException e) {
                    System.out.println("  Sources: " + mixin.replace('/', '.') + " not shown in " + target.replace('/', '.') + ": " + e);
                }
            }
        }
        return text;
    }

    private String apply(String targetText, String target, String mixin, List<String> fields) throws IOException {
        Path mixinFile = null;
        for (Path dir : sourceDirs) {
            Path file = dir.resolve(sourceFile(mixin));
            if (Files.exists(file)) {
                mixinFile = file;
                break;
            }
        }
        if (mixinFile == null) {
            System.out.println("  Sources: no source of " + mixin.replace('/', '.'));
            return targetText;
        }

        Source mixinSource = new Source(Files.readString(mixinFile));
        Source targetSource = new Source(targetText);
        ClassTree mixinClass = mixinSource.findClass(mixin);
        ClassTree targetClass = targetSource.findClass(target);
        if (mixinClass == null || targetClass == null) throw new IllegalStateException("class declaration not found");
        return new Application(mixinSource, mixinClass, targetSource, targetClass, target, mixin, fields).run();
    }

    /** One mixin written into one target */
    private final class Application {
        final Source mixinSource;
        final ClassTree mixinClass;
        final Source targetSource;
        final ClassTree targetClass;
        final String target;
        final String mixinName;
        final List<String> fields;
        final String tag;
        /** Simple names of mixin types -> simple names of their targets */
        final Map<String, String> renames = new LinkedHashMap<>();
        /** Original stub names -> names of the renamed originals */
        final Map<String, String> stubs = new HashMap<>();
        final Set<String> imports = new LinkedHashSet<>();
        final Edits edits = new Edits();
        /** Members already copied, a handler of several redirects is copied once */
        final Set<Tree> added = new HashSet<>();
        final String indent;

        Application(Source mixinSource, ClassTree mixinClass, Source targetSource, ClassTree targetClass, String target, String mixin, List<String> fields) {
            this.mixinSource = mixinSource;
            this.mixinClass = mixinClass;
            this.targetSource = targetSource;
            this.targetClass = targetClass;
            this.target = target;
            this.mixinName = mixin.replace('/', '.').replace('$', '.');
            this.fields = fields;
            this.tag = mixin.substring(Math.max(mixin.lastIndexOf('/'), mixin.lastIndexOf('$')) + 1);
            this.indent = targetSource.memberIndent(targetClass);

            renames.put(simpleName(mixin), simpleName(target));
            for (String other : mixins) {
                List<String> otherTargets = targetsOf.apply(other);
                if (other.equals(mixin) || otherTargets.size() != 1) continue;
                renames.putIfAbsent(simpleName(other), simpleName(otherTargets.get(0)));
            }
        }

        String run() {
            for (ImportTree importTree : mixinSource.unit.getImports()) importFromMixin(importTree);
            classChanges();
            for (Tree member : mixinClass.getMembers()) {
                for (AnnotationTree annotation : mixinSource.mixinAnnotations(member)) {
                    if (mixinSource.annotationName(annotation).equals("Original") && member instanceof MethodTree stub) {
                        stubs.put(stub.getName().toString(), argument(annotation, "value") + "$original$" + tag);
                    }
                }
            }
            for (Tree member : mixinClass.getMembers()) {
                List<AnnotationTree> annotations = mixinSource.mixinAnnotations(member);
                Set<String> names = new HashSet<>();
                for (AnnotationTree annotation : annotations) names.add(mixinSource.annotationName(annotation));

                if (member instanceof BlockTree block) {
                    if (block.isStatic()) add(member, "static block of " + mixinName + ": runs at the end of the static initializer", null, null);
                } else if (names.contains("Shadow")) {
                    shadow(member, names);
                } else if (names.contains("Overwrite")) {
                    overwrite((MethodTree) member);
                } else if (names.contains("Surround")) {
                    surround((MethodTree) member);
                } else if (names.contains("CopyConstructor")) {
                    copyConstructor((MethodTree) member);
                } else if (names.contains("Initializer")) {
                    add(member, "@Initializer by " + mixinName + ": runs right after super(...) in every constructor", Set.of(Modifier.PRIVATE), null);
                } else if (names.contains("Add")) {
                    add(member, "@Add by " + mixinName, null, null);
                }

                for (AnnotationTree annotation : annotations) {
                    String name = mixinSource.annotationName(annotation);
                    if (name.startsWith("Redirect.")) redirect(member, annotation, name);
                    if (name.startsWith("ModifyConstant.")) modifyConstant(member, annotation, name, names.contains("Add") || names.contains("Shadow"));
                }
            }
            addImports();
            return edits.apply(targetSource.text);
        }

        private void importFromMixin(ImportTree importTree) {
            String name = importTree.getQualifiedIdentifier().toString();
            if (isAnnotationImport(name)) return;
            String internal = name.replace('.', '/');
            if (!importTree.isStatic() && mixins.contains(internal)) {
                List<String> otherTargets = targetsOf.apply(internal);
                if (otherTargets.size() == 1) imports.add("import " + otherTargets.get(0).replace('/', '.').replace('$', '.') + ";");
                return;
            }
            imports.add("import " + (importTree.isStatic() ? "static " : "") + name + ";");
        }

        private void addImports() {
            String own = target.replace('/', '.').replace('$', '.');
            String ownPackage = target.contains("/") ? target.substring(0, target.lastIndexOf('/')).replace('/', '.') + "." : "";
            Set<String> existing = new HashSet<>();
            for (ImportTree importTree : targetSource.unit.getImports()) existing.add(targetSource.text(importTree).strip());
            StringBuilder missing = new StringBuilder();
            for (String importLine : imports) {
                if (existing.contains(importLine) || importLine.equals("import " + own + ";")) continue;
                // Classes of the same package need no import
                String imported = importLine.substring("import ".length(), importLine.length() - 1);
                if (!imported.startsWith("static ") && imported.startsWith(ownPackage) && !imported.substring(ownPackage.length()).contains(".")) continue;
                missing.append('\n').append(importLine);
            }
            if (missing.isEmpty()) return;

            List<? extends ImportTree> targetImports = targetSource.unit.getImports();
            int position;
            if (!targetImports.isEmpty()) {
                position = targetSource.end(targetImports.get(targetImports.size() - 1));
            } else if (targetSource.unit.getPackage() != null) {
                position = targetSource.end(targetSource.unit.getPackage());
                missing.insert(0, '\n');
            } else {
                position = 0;
            }
            edits.insert(position, missing.toString());
        }

        private void classChanges() {
            Set<String> names = new HashSet<>();
            for (AnnotationTree annotation : mixinSource.mixinAnnotations(mixinClass)) names.add(mixinSource.annotationName(annotation));
            Set<Modifier> flags = EnumSet.noneOf(Modifier.class);
            flags.addAll(targetClass.getModifiers().getFlags());
            List<String> changes = new ArrayList<>();
            if (names.contains("Accessible") && !flags.contains(Modifier.PUBLIC)) {
                flags.removeAll(Set.of(Modifier.PRIVATE, Modifier.PROTECTED));
                flags.add(Modifier.PUBLIC);
                changes.add("@Accessible");
            }
            if (names.contains("Extendable") && flags.remove(Modifier.FINAL)) changes.add("@Extendable");
            if (!changes.isEmpty()) {
                targetSource.setModifiers(edits, targetClass, targetClass.getModifiers(), flags);
                comment(targetClass, String.join(" ", changes) + " by " + mixinName);
            }

            boolean itf = targetClass.getKind() == Tree.Kind.INTERFACE;
            List<? extends Tree> mixinInterfaces = mixinClass.getKind() == Tree.Kind.INTERFACE ? mixinClass.getImplementsClause() : mixinClass.getImplementsClause();
            List<? extends Tree> targetInterfaces = targetClass.getImplementsClause();
            List<String> added = new ArrayList<>();
            for (Tree mixinInterface : mixinInterfaces) {
                String name = rename(mixinSource.text(mixinInterface));
                if (erased(name).equals(simpleName(target))) continue;
                if (targetInterfaces.stream().anyMatch(existing -> erased(targetSource.text(existing)).equals(erased(name)))) continue;
                added.add(name);
            }
            if (added.isEmpty()) return;
            String list = String.join(", ", added) + " /* by " + mixinName + " */";
            if (!targetInterfaces.isEmpty()) {
                edits.insert(targetSource.end(targetInterfaces.get(targetInterfaces.size() - 1)), ", " + list);
            } else {
                edits.insert(targetSource.bodyStart(targetClass), (itf ? "extends " : "implements ") + list + " ");
            }
        }

        private void shadow(Tree member, Set<String> names) {
            Tree targetMember = findTargetMember(member);
            if (targetMember == null) {
                if (names.contains("Accessible") || names.contains("Mutable") || names.contains("Extendable")) {
                    throw new IllegalStateException("no shadowed member for " + describe(member));
                }
                return;
            }
            ModifiersTree modifiers = modifiers(targetMember);
            Set<Modifier> flags = EnumSet.noneOf(Modifier.class);
            flags.addAll(modifiers.getFlags());
            boolean interfaceMember = targetClass.getKind() == Tree.Kind.INTERFACE;
            List<String> changes = new ArrayList<>();
            if (names.contains("Accessible") && !interfaceMember && !flags.contains(Modifier.PUBLIC)) {
                boolean wasPrivate = flags.removeAll(Set.of(Modifier.PRIVATE, Modifier.PROTECTED)) && modifiers.getFlags().contains(Modifier.PRIVATE);
                flags.add(Modifier.PUBLIC);
                // Private instance methods become final, so making them public does not let subclasses override them
                if (wasPrivate && targetMember instanceof MethodTree method && !method.getName().contentEquals("<init>") && !flags.contains(Modifier.STATIC)) {
                    flags.add(Modifier.FINAL);
                }
                changes.add("@Accessible");
            }
            if (names.contains("Mutable") && flags.remove(Modifier.FINAL)) changes.add("@Mutable");
            if (names.contains("Extendable") && targetMember instanceof MethodTree && flags.remove(Modifier.FINAL)) changes.add("@Extendable");
            if (changes.isEmpty()) return;
            targetSource.setModifiers(edits, targetMember, modifiers, flags);
            comment(targetMember, String.join(" ", changes) + " by " + mixinName);
        }

        private void overwrite(MethodTree method) {
            MethodTree original = (MethodTree) findTargetMember(method);
            if (original == null || original.getBody() == null) throw new IllegalStateException("no overwritten method for " + describe(method));
            comment(original, "@Overwrite by " + mixinName);
            edits.replace(targetSource.start(original.getBody()), targetSource.end(original.getBody()), mixinText(method.getBody(), false));
        }

        private void surround(MethodTree method) {
            MethodTree original = (MethodTree) findTargetMember(method);
            if (original == null) throw new IllegalStateException("no surrounded method for " + describe(method));
            boolean constructor = original.getName().contentEquals("<init>");
            ModifiersTree originalModifiers = original.getModifiers();
            int start = targetSource.declarationStart(original);
            String memberIndent = targetSource.lineIndent(start);

            // The surround takes over access and annotations of the original
            String modifierText = targetSource.modifiersText(originalModifiers);
            String surround = "// @Surround by " + mixinName + "\n" + memberIndent
                    + (modifierText.isEmpty() ? "" : modifierText + " ")
                    + mixinText(method, true)
                    + "\n\n" + memberIndent + "// original of @Surround by " + mixinName + (constructor ? ", called with null for the extra parameter" : "") + "\n" + memberIndent;
            edits.insert(start, surround);

            Set<Modifier> flags = EnumSet.noneOf(Modifier.class);
            flags.add(Modifier.PRIVATE);
            for (Modifier keep : List.of(Modifier.STATIC, Modifier.FINAL, Modifier.SYNCHRONIZED, Modifier.STRICTFP)) {
                if (originalModifiers.getFlags().contains(keep)) flags.add(keep);
            }
            String keywords = keywords(flags);
            if (targetSource.start(originalModifiers) >= 0 && targetSource.end(originalModifiers) > targetSource.start(originalModifiers)) {
                edits.replace(targetSource.start(originalModifiers), targetSource.end(originalModifiers), keywords);
            } else {
                edits.insert(start, keywords + " ");
            }

            String name = constructor ? simpleName(target) : original.getName().toString();
            int namePosition = targetSource.namePosition(original, name);
            if (constructor) {
                int close = targetSource.parametersEnd(original, namePosition);
                edits.insert(close, (original.getParameters().isEmpty() ? "" : ", ") + "Void steamwar$original");
            } else {
                edits.replace(namePosition, namePosition + name.length(), name + "$original$" + tag);
            }
        }

        private void copyConstructor(MethodTree constructor) {
            String parameter = constructor.getParameters().isEmpty() ? "original" : constructor.getParameters().get(0).getName().toString();
            StringBuilder body = new StringBuilder("{\n");
            String bodyIndent = indent + "    ";
            for (String field : fields) body.append(bodyIndent).append("this.").append(field).append(" = ").append(parameter).append('.').append(field).append(";\n");
            body.append(indent).append('}');
            String header = mixinText(constructor, mixinSource.start(constructor), mixinSource.start(constructor.getBody()));
            insertMember("// @CopyConstructor by " + mixinName + ", the body is generated: it copies every instance field\n" + indent + header + body);
        }

        private void redirect(Tree member, AnnotationTree annotation, String name) {
            MethodTree handler = (MethodTree) member;
            if (!mixinSource.mixinAnnotationNames(member).contains("Add")) add(member, "@Redirect handler by " + mixinName, null, Set.of(Modifier.PRIVATE, Modifier.STATIC));
            String what = name.equals("Redirect.Call")
                    ? "calls of " + rename(argument(annotation, "owner")) + "." + argument(annotation, "name") + "(...)"
                    : "accesses of " + rename(argument(annotation, "owner")) + "." + argument(annotation, "name");
            commentTargetMethod(argument(annotation, "method"), "@Redirect by " + mixinName + ": " + what + ordinals(annotation) + " go to " + handler.getName() + "(...)");
        }

        private void modifyConstant(Tree member, AnnotationTree annotation, String name, boolean declared) {
            String replacement;
            if (member instanceof MethodTree handler) {
                if (!declared) add(member, "@" + name + " handler by " + mixinName, Set.of(Modifier.PRIVATE), null);
                replacement = handler.getName() + "(...)";
            } else {
                if (!declared) add(member, "@" + name + " by " + mixinName, null, null);
                replacement = "the field " + ((VariableTree) member).getName();
            }
            commentTargetMethod(argument(annotation, "method"), "@" + name + " by " + mixinName + ": the constant " + rawArgument(annotation, "value") + ordinals(annotation) + " is replaced by " + replacement);
        }

        private String ordinals(AnnotationTree annotation) {
            String ordinal = argument(annotation, "ordinal");
            return ordinal == null ? "" : " (occurrences " + ordinal.replaceAll("[{}]", "") + ")";
        }

        private void commentTargetMethod(String spec, String comment) {
            if (spec == null) return;
            int descStart = spec.indexOf('(');
            String name = descStart < 0 ? spec : spec.substring(0, descStart);
            String desc = descStart < 0 ? null : spec.substring(descStart);
            if (name.equals("<clinit>")) {
                comment(targetClass, comment + " (static initializer)");
                return;
            }
            for (Tree member : targetClass.getMembers()) {
                if (!(member instanceof MethodTree method) || !method.getName().contentEquals(name)) continue;
                if (desc != null && !matches(method, Arrays.stream(Type.getArgumentTypes(desc)).map(type -> erased(type.getClassName().replace('$', '.'))).toList())) continue;
                comment(method, comment);
            }
        }

        /**
         * Copies a member of the mixin to the end of the target, once
         *
         * @param access replaces public/protected/private, if not null
         * @param flags  replaces all modifier keywords, if not null
         */
        private void add(Tree member, String comment, Set<Modifier> access, Set<Modifier> flags) {
            if (!added.add(member)) return;
            ModifiersTree modifiers = modifiers(member);
            String text = mixinText(member, true);
            if (member instanceof BlockTree block && block.isStatic() && !text.startsWith("static")) text = "static " + text;
            if (modifiers != null && (access != null || flags != null)) {
                Set<Modifier> newFlags = EnumSet.noneOf(Modifier.class);
                newFlags.addAll(modifiers.getFlags());
                if (flags != null) {
                    newFlags = EnumSet.copyOf(flags);
                } else {
                    newFlags.removeAll(Set.of(Modifier.PUBLIC, Modifier.PROTECTED, Modifier.PRIVATE));
                    newFlags.addAll(access);
                }
                text = keywords(newFlags) + " " + text;
            } else if (modifiers != null) {
                String keywords = keywords(modifiers.getFlags());
                if (!keywords.isEmpty()) text = keywords + " " + text;
            }
            String annotations = mixinSource.otherAnnotations(member);
            if (!annotations.isEmpty()) text = annotations + "\n" + indent + text;
            text = "// " + comment + "\n" + indent + text;
            String doc = mixinSource.docComment(member);
            if (!doc.isEmpty()) text = reindent(rename(doc), mixinSource.lineIndent(mixinSource.declarationStart(member)), indent) + "\n" + indent + text;
            insertMember(text);
        }

        private void insertMember(String text) {
            int close = targetSource.end(targetClass) - 1;
            edits.insert(close, "\n" + indent + text + "\n" + targetSource.lineIndent(close));
        }

        /**
         * The member's text from the mixin: without Javadoc and modifiers (these come separately) if declaration is
         * set, mixin annotations removed, mixin names replaced, re-indented to the target
         */
        private String mixinText(Tree tree, boolean declaration) {
            return mixinText(tree, declaration ? mixinSource.afterModifiers(tree) : mixinSource.start(tree), mixinSource.end(tree));
        }

        private String mixinText(Tree tree, int start, int end) {
            Edits local = new Edits();
            for (AnnotationTree annotation : mixinSource.allMixinAnnotations(tree)) {
                int annotationStart = mixinSource.start(annotation);
                if (annotationStart < start || annotationStart >= end) continue;
                local.replace(annotationStart - start, mixinSource.skipWhitespace(mixinSource.end(annotation)) - start, "");
            }
            // Renamed first: the names of the originals end with the mixin name
            String text = rename(local.apply(mixinSource.text.substring(start, end)));
            for (Map.Entry<String, String> stub : stubs.entrySet()) {
                text = text.replaceAll("(?<![\\w$])" + Pattern.quote(stub.getKey()) + "(?=\\s*\\()", Matcher.quoteReplacement(stub.getValue()));
            }
            return reindent(text, mixinSource.lineIndent(mixinSource.declarationStart(tree)), indent);
        }

        private String rename(String text) {
            for (Map.Entry<String, String> rename : renames.entrySet()) {
                text = text.replaceAll("(?<![\\w$])" + Pattern.quote(rename.getKey()) + "(?![\\w$])", Matcher.quoteReplacement(rename.getValue()));
            }
            return text;
        }

        private void comment(Tree member, String comment) {
            int start = targetSource.declarationStart(member);
            edits.insert(start, "// " + comment + "\n" + targetSource.lineIndent(start));
        }

        private Tree findTargetMember(Tree member) {
            if (member instanceof VariableTree field) {
                for (Tree candidate : targetClass.getMembers()) {
                    if (candidate instanceof VariableTree variable && variable.getName().contentEquals(field.getName())) return candidate;
                }
                return null;
            }
            if (!(member instanceof MethodTree method)) return null;
            List<String> parameters = method.getParameters().stream().map(parameter -> erased(rename(mixinSource.text(parameter.getType())))).toList();
            List<MethodTree> byCount = new ArrayList<>();
            for (Tree candidate : targetClass.getMembers()) {
                if (!(candidate instanceof MethodTree other) || !other.getName().contentEquals(method.getName())) continue;
                if (other.getParameters().size() != parameters.size()) continue;
                if (matches(other, parameters)) return other;
                byCount.add(other);
            }
            // Type variables or other spellings: fine as long as only one has that many parameters
            return byCount.size() == 1 ? byCount.get(0) : null;
        }

        private boolean matches(MethodTree method, List<String> parameters) {
            if (method.getParameters().size() != parameters.size()) return false;
            for (int i = 0; i < parameters.size(); i++) {
                if (!erased(targetSource.text(method.getParameters().get(i).getType())).equals(parameters.get(i))) return false;
            }
            return true;
        }

        /** The argument as written, e.g. "hello" with quotes */
        private String rawArgument(AnnotationTree annotation, String name) {
            for (ExpressionTree argument : annotation.getArguments()) {
                if (argument instanceof AssignmentTree assignment && assignment.getVariable().toString().equals(name)) return mixinSource.text(assignment.getExpression());
                if (!(argument instanceof AssignmentTree) && name.equals("value")) return mixinSource.text(argument);
            }
            return null;
        }

        private String argument(AnnotationTree annotation, String name) {
            for (ExpressionTree argument : annotation.getArguments()) {
                if (argument instanceof AssignmentTree assignment && assignment.getVariable().toString().equals(name)) {
                    return value(assignment.getExpression());
                }
                if (!(argument instanceof AssignmentTree) && name.equals("value")) return value(argument);
            }
            return null;
        }

        private String value(ExpressionTree expression) {
            if (expression instanceof LiteralTree literal && literal.getValue() instanceof String string) return string;
            String text = mixinSource.text(expression);
            return text.endsWith(".class") ? text.substring(0, text.length() - ".class".length()) : text;
        }

        private String describe(Tree member) {
            if (member instanceof MethodTree method) return method.getName() + "(" + method.getParameters().size() + " parameters)";
            if (member instanceof VariableTree field) return field.getName().toString();
            return member.getKind().toString();
        }
    }

    /** de.steamwar.mixin.Add, de.steamwar.mixin.Redirect.Call, de.steamwar.mixin.* */
    private static boolean isAnnotationImport(String name) {
        if (!name.startsWith(ANNOTATION_PACKAGE)) return false;
        char first = name.charAt(ANNOTATION_PACKAGE.length());
        return first == '*' || Character.isUpperCase(first);
    }

    private static ModifiersTree modifiers(Tree member) {
        if (member instanceof MethodTree method) return method.getModifiers();
        if (member instanceof VariableTree field) return field.getModifiers();
        if (member instanceof ClassTree type) return type.getModifiers();
        return null;
    }

    private static String keywords(Set<Modifier> flags) {
        StringJoiner joiner = new StringJoiner(" ");
        for (Modifier modifier : EnumSet.copyOf(flags.isEmpty() ? EnumSet.noneOf(Modifier.class) : flags)) joiner.add(modifier.toString());
        return joiner.toString();
    }

    /** "java.util.List<String>" -> "List", "Foo.Bar..." -> "Bar[]" */
    static String erased(String type) {
        String text = type.replaceAll("@\\w+(\\.\\w+)*\\s*", "").replaceAll("\\s+", "");
        int depth = 0;
        StringBuilder plain = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (c == '<') depth++;
            else if (c == '>') depth--;
            else if (depth == 0) plain.append(c);
        }
        String result = plain.toString().replace("...", "[]");
        String arrays = "";
        while (result.endsWith("[]")) {
            arrays += "[]";
            result = result.substring(0, result.length() - 2);
        }
        return result.substring(result.lastIndexOf('.') + 1) + arrays;
    }

    private static String simpleName(String internalName) {
        return internalName.substring(Math.max(internalName.lastIndexOf('/'), internalName.lastIndexOf('$')) + 1);
    }

    private static String reindent(String text, String from, String to) {
        if (from.equals(to)) return text;
        StringBuilder result = new StringBuilder();
        String[] lines = text.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (i > 0) {
                result.append('\n');
                if (line.startsWith(from)) line = to + line.substring(from.length());
            }
            result.append(line);
        }
        return result.toString();
    }

    /** Text changes, applied back to front so the positions stay valid */
    private static final class Edits {
        private record Edit(int start, int end, String text, int order) {}

        private final List<Edit> edits = new ArrayList<>();

        void insert(int position, String text) {
            replace(position, position, text);
        }

        void replace(int start, int end, String text) {
            edits.add(new Edit(start, end, text, edits.size()));
        }

        String apply(String text) {
            List<Edit> sorted = new ArrayList<>(edits);
            // Back to front. At the same position replacements first, so insertions end up before them, and insertions
            // keep their order.
            sorted.sort(Comparator.comparingInt(Edit::start).thenComparingInt(Edit::end).thenComparingInt(Edit::order).reversed());
            StringBuilder result = new StringBuilder(text);
            for (Edit edit : sorted) result.replace(edit.start, edit.end, edit.text);
            return result.toString();
        }
    }

    /** A parsed source file */
    private static final class Source {
        final String text;
        final CompilationUnitTree unit;
        final SourcePositions positions;
        /** Simple names of the imported mixin annotations (and their holders): name -> name in de.steamwar.mixin */
        final Map<String, String> annotationImports = new HashMap<>();

        Source(String text) {
            this.text = text;
            JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
            if (compiler == null) throw new IllegalStateException("no Java compiler, the build has to run on a JDK");
            JavaFileObject file = new SimpleJavaFileObject(URI.create("string:///Source.java"), JavaFileObject.Kind.SOURCE) {
                @Override
                public CharSequence getCharContent(boolean ignoreEncodingErrors) {
                    return text;
                }
            };
            JavacTask task = (JavacTask) compiler.getTask(null, null, diagnostic -> {}, List.of("-proc:none"), null, List.of(file));
            try {
                this.unit = task.parse().iterator().next();
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            this.positions = Trees.instance(task).getSourcePositions();
            for (ImportTree importTree : unit.getImports()) {
                String name = importTree.getQualifiedIdentifier().toString();
                if (importTree.isStatic() || !isAnnotationImport(name)) continue;
                String local = name.substring(ANNOTATION_PACKAGE.length());
                if (local.equals("*")) {
                    for (String annotation : ANNOTATIONS) annotationImports.putIfAbsent(annotation, annotation);
                    continue;
                }
                annotationImports.put(local.substring(local.lastIndexOf('.') + 1), local);
            }
        }

        int start(Tree tree) {
            return (int) positions.getStartPosition(unit, tree);
        }

        int end(Tree tree) {
            return (int) positions.getEndPosition(unit, tree);
        }

        String text(Tree tree) {
            return text.substring(start(tree), end(tree));
        }

        /** "Add", "Redirect.Call", "ModifyConstant.Int", or null for other annotations */
        String annotationName(AnnotationTree annotation) {
            String name = annotation.getAnnotationType().toString();
            if (name.startsWith(ANNOTATION_PACKAGE)) return name.substring(ANNOTATION_PACKAGE.length());
            int dot = name.indexOf('.');
            String first = dot < 0 ? name : name.substring(0, dot);
            String imported = annotationImports.get(first);
            if (imported == null) return null;
            return dot < 0 ? imported : imported + name.substring(dot);
        }

        /** The mixin annotations directly on the member */
        List<AnnotationTree> mixinAnnotations(Tree member) {
            ModifiersTree modifiers = modifiers(member);
            List<AnnotationTree> result = new ArrayList<>();
            if (modifiers == null) return result;
            for (AnnotationTree annotation : modifiers.getAnnotations()) {
                String name = annotationName(annotation);
                if (name == null) continue;
                // Containers of repeated annotations: @Redirect.Calls({...})
                if (name.endsWith("s") && annotation.getArguments().size() == 1) {
                    ExpressionTree value = annotation.getArguments().get(0);
                    if (value instanceof AssignmentTree assignment) value = assignment.getExpression();
                    if (value instanceof NewArrayTree array && array.getInitializers() != null) {
                        boolean nested = false;
                        for (ExpressionTree element : array.getInitializers()) {
                            if (element instanceof AnnotationTree inner && annotationName(inner) != null) {
                                result.add(inner);
                                nested = true;
                            }
                        }
                        if (nested) continue;
                    }
                }
                result.add(annotation);
            }
            return result;
        }

        Set<String> mixinAnnotationNames(Tree member) {
            Set<String> names = new HashSet<>();
            for (AnnotationTree annotation : mixinAnnotations(member)) names.add(annotationName(annotation));
            return names;
        }

        /** All mixin annotations inside the tree, also on parameters (@Self), outermost ones only */
        List<AnnotationTree> allMixinAnnotations(Tree tree) {
            List<AnnotationTree> result = new ArrayList<>();
            new TreeScanner<Void, Void>() {
                @Override
                public Void visitAnnotation(AnnotationTree annotation, Void unused) {
                    if (annotationName(annotation) != null) {
                        result.add(annotation);
                        return null;
                    }
                    return super.visitAnnotation(annotation, unused);
                }
            }.scan(tree, null);
            return result;
        }

        /** The annotations of the member that are no mixin annotations, as written */
        String otherAnnotations(Tree member) {
            ModifiersTree modifiers = modifiers(member);
            if (modifiers == null) return "";
            StringJoiner joiner = new StringJoiner(" ");
            for (AnnotationTree annotation : modifiers.getAnnotations()) {
                if (annotationName(annotation) == null) joiner.add(text(annotation));
            }
            return joiner.toString();
        }

        /** The annotations and modifier keywords as written, "" if there are none */
        String modifiersText(ModifiersTree modifiers) {
            int start = start(modifiers);
            int end = end(modifiers);
            return start < 0 || end <= start ? "" : text.substring(start, end).strip();
        }

        void setModifiers(Edits edits, Tree member, ModifiersTree modifiers, Set<Modifier> flags) {
            String keywords = keywords(flags);
            int start = start(modifiers);
            int end = end(modifiers);
            if (start < 0 || end <= start) {
                if (!keywords.isEmpty()) edits.insert(declarationStart(member), keywords + " ");
                return;
            }
            String annotations = KEYWORDS.matcher(text.substring(start, end)).replaceAll("").strip();
            String separator = annotations.isEmpty() ? "" : (annotations.contains("\n") || text.substring(start, end).contains("\n") ? "\n" + lineIndent(start) : " ");
            edits.replace(start, end, annotations + (keywords.isEmpty() ? "" : separator + keywords));
        }

        /** Where the declaration starts, after its Javadoc */
        int declarationStart(Tree member) {
            ModifiersTree modifiers = modifiers(member);
            int start = start(member);
            if (modifiers != null && start(modifiers) >= 0 && end(modifiers) > start(modifiers)) start = Math.min(start, start(modifiers));
            return start;
        }

        /** After the modifiers and annotations: the type parameters or type */
        int afterModifiers(Tree member) {
            ModifiersTree modifiers = modifiers(member);
            if (modifiers == null || start(modifiers) < 0 || end(modifiers) <= start(modifiers)) return start(member);
            return skipWhitespace(end(modifiers));
        }

        /** The Javadoc right before the declaration, "" if there is none */
        String docComment(Tree member) {
            int start = declarationStart(member);
            int position = start;
            while (position > 0 && Character.isWhitespace(text.charAt(position - 1))) position--;
            if (position < 2 || !text.startsWith("*/", position - 2)) return "";
            int docStart = text.lastIndexOf("/**", position - 2);
            if (docStart < 0) return "";
            return text.substring(docStart, position);
        }

        int skipWhitespace(int position) {
            while (position < text.length() && Character.isWhitespace(text.charAt(position))) position++;
            return position;
        }

        String lineIndent(int position) {
            int lineStart = text.lastIndexOf('\n', position - 1) + 1;
            int end = lineStart;
            while (end < text.length() && (text.charAt(end) == ' ' || text.charAt(end) == '\t')) end++;
            return text.substring(lineStart, end);
        }

        /** Indentation of the members of the class */
        String memberIndent(ClassTree type) {
            for (Tree member : type.getMembers()) {
                int start = declarationStart(member);
                if (start >= 0 && text.lastIndexOf('\n', start - 1) >= start(type)) return lineIndent(start);
            }
            return lineIndent(start(type)) + "    ";
        }

        /** Position of the '{' that opens the class body */
        int bodyStart(ClassTree type) {
            int position = start(type);
            List<Tree> header = new ArrayList<>();
            header.addAll(type.getTypeParameters());
            if (type.getExtendsClause() != null) header.add(type.getExtendsClause());
            header.addAll(type.getImplementsClause());
            header.addAll(type.getPermitsClause());
            for (Tree tree : header) position = Math.max(position, end(tree));
            if (header.isEmpty()) {
                Matcher matcher = Pattern.compile("\\b(class|interface|enum|record)\\s+" + Pattern.quote(type.getSimpleName().toString()) + "\\b").matcher(text);
                if (matcher.find(afterModifiers(type))) position = matcher.end();
            }
            return text.indexOf('{', position);
        }

        /** Position of the method or constructor name */
        int namePosition(MethodTree method, String name) {
            int from = afterModifiers(method);
            if (method.getReturnType() != null) from = end(method.getReturnType());
            Matcher matcher = Pattern.compile("\\b" + Pattern.quote(name) + "\\s*\\(").matcher(text);
            if (!matcher.find(from)) throw new IllegalStateException("name " + name + " not found");
            return matcher.start();
        }

        /** Position of the ')' that closes the parameters */
        int parametersEnd(MethodTree method, int namePosition) {
            int from = method.getParameters().isEmpty() ? text.indexOf('(', namePosition) + 1 : end(method.getParameters().get(method.getParameters().size() - 1));
            return text.indexOf(')', from);
        }

        /** The class with the internal name, also nested ones */
        ClassTree findClass(String internalName) {
            String name = internalName.substring(internalName.lastIndexOf('/') + 1);
            String[] path = name.split("\\$");
            List<? extends Tree> candidates = unit.getTypeDecls();
            ClassTree found = null;
            for (String simple : path) {
                found = null;
                for (Tree candidate : candidates) {
                    if (candidate instanceof ClassTree type && type.getSimpleName().contentEquals(simple)) {
                        found = type;
                        break;
                    }
                }
                if (found == null) return null;
                candidates = found.getMembers();
            }
            return found;
        }
    }
}
