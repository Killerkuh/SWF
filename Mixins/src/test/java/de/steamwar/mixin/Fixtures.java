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

import de.steamwar.mixin.applier.MixinApplier;
import de.steamwar.mixin.applier.MixinException;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.fail;

/**
 * Applies fixture mixins to fixture targets and loads the result in its own class loader, so the JVM verifies it.
 */
public final class Fixtures {
    private Fixtures() {
        throw new IllegalStateException("Utility class");
    }

    public static byte[] bytes(Class<?> type) {
        try (InputStream in = Fixtures.class.getClassLoader().getResourceAsStream(type.getName().replace('.', '/') + ".class")) {
            return in.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static ClassNode node(Class<?> type) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes(type)).accept(node, ClassReader.EXPAND_FRAMES);
        return node;
    }

    public static List<ClassNode> nodes(Class<?>... types) {
        return Arrays.stream(types).map(Fixtures::node).toList();
    }

    public static ClassNode patchNode(boolean markChanges, Class<?> target, Class<?>... mixins) {
        ClassNode node = node(target);
        new MixinApplier(nodes(mixins), markChanges, false).apply(node);
        return node;
    }

    /** Fingerprint problems of the build mode */
    public static List<String> fingerprintProblems(Class<?> target, Class<?>... mixins) {
        MixinApplier applier = new MixinApplier(nodes(mixins), false, true);
        applier.apply(node(target));
        return applier.fingerprintProblems();
    }

    /** The patched target, defined by a fresh class loader */
    public static Class<?> patch(Class<?> target, Class<?>... mixins) {
        return define(target, new MixinApplier(nodes(mixins)).apply(bytes(target)));
    }

    /** The patched bytes of the target, defined by a fresh class loader */
    public static Class<?> define(Class<?> target, byte[] patched) {
        ClassLoader loader = new ClassLoader(Fixtures.class.getClassLoader()) {
            @Override
            protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if (!name.equals(target.getName())) return super.loadClass(name, resolve);
                synchronized (getClassLoadingLock(name)) {
                    Class<?> loaded = findLoadedClass(name);
                    return loaded != null ? loaded : defineClass(name, patched, 0, patched.length);
                }
            }
        };
        try {
            return loader.loadClass(target.getName());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    public static MixinException fails(Class<?> target, Class<?>... mixins) {
        try {
            new MixinApplier(nodes(mixins)).apply(bytes(target));
        } catch (MixinException e) {
            return e;
        }
        fail("Expected a MixinException");
        return null;
    }

    public static Object create(Class<?> type, Object... args) throws ReflectiveOperationException {
        for (var constructor : type.getDeclaredConstructors()) {
            if (constructor.getParameterCount() != args.length || !matches(constructor.getParameterTypes(), args)) continue;
            constructor.setAccessible(true);
            return constructor.newInstance(args);
        }
        throw new NoSuchMethodException(type.getName() + ".<init> with " + args.length + " arguments");
    }

    public static Object call(Object target, String name, Object... args) throws ReflectiveOperationException {
        Class<?> type = target instanceof Class<?> c ? c : target.getClass();
        for (Method method : type.getDeclaredMethods()) {
            if (!method.getName().equals(name) || method.getParameterCount() != args.length || !matches(method.getParameterTypes(), args)) continue;
            method.setAccessible(true);
            return method.invoke(target instanceof Class<?> ? null : target, args);
        }
        throw new NoSuchMethodException(type.getName() + "." + name);
    }

    public static Object get(Object target, String name) throws ReflectiveOperationException {
        Class<?> type = target instanceof Class<?> c ? c : target.getClass();
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target instanceof Class<?> ? null : target);
    }

    public static void set(Class<?> type, String name, Object value) throws ReflectiveOperationException {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(null, value);
    }

    private static boolean matches(Class<?>[] parameters, Object[] args) {
        for (int i = 0; i < parameters.length; i++) {
            Class<?> parameter = parameters[i].isPrimitive() ? box(parameters[i]) : parameters[i];
            if (args[i] != null && !parameter.isInstance(args[i])) return false;
        }
        return true;
    }

    private static Class<?> box(Class<?> primitive) {
        if (primitive == int.class) return Integer.class;
        if (primitive == long.class) return Long.class;
        if (primitive == boolean.class) return Boolean.class;
        if (primitive == float.class) return Float.class;
        if (primitive == double.class) return Double.class;
        if (primitive == byte.class) return Byte.class;
        if (primitive == short.class) return Short.class;
        return Character.class;
    }
}
