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

import java.lang.annotation.ElementType;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Redirects a method call ({@link Call}) or field access ({@link Field}) inside a target method to the annotated
 * method, which has to be static and is added to the target. Both are repeatable, so one method can redirect in
 * several target methods.
 * <pre>{@code
 * // Virtual call: the receiver becomes the first parameter
 * @Redirect.Call(method = "tick", owner = GameRules.class, name = "getBoolean", since = "...")
 * private static boolean steamwar$rule(GameRules rules, GameRules.Key<GameRules.BooleanValue> key) {
 *     return key == GameRules.RULE_DOFIRETICK ? false : rules.getBoolean(key);
 * }
 * }</pre>
 * The descriptor of the redirected call is the one of the annotated method (without the receiver), so name and
 * owner select the call, the parameter types select the overload. {@code owner} is the class javac compiled the call
 * against: the static type of the receiver, not the class that declares the method. If nothing matches, the build
 * lists the calls of that name in the target method.
 * <p>
 * The handler gets the target instance (the {@code this} of the target method) with a last parameter annotated with
 * {@link Self}, it is not part of the redirected descriptor.
 * <p>
 * Redirecting a call before {@code super(...)} in a constructor is possible, redirecting a field write there is not.
 */
public final class Redirect {
    private Redirect() {
        throw new IllegalStateException("Annotation holder");
    }

    /**
     * Redirects method calls. For a call {@code R owner.name(A, B)} the annotated method is
     * {@code static R name(Owner receiver, A, B)}, for a static call {@code static R name(A, B)}.
     */
    @Retention(RetentionPolicy.CLASS)
    @Target(ElementType.METHOD)
    @Repeatable(Calls.class)
    public @interface Call {
        /** Target method containing the calls, with descriptor if it is overloaded: "tick", "tick(I)V", "<init>()V" */
        String method();

        /** Class the call is compiled against */
        Class<?> owner();

        /** Name of the called method */
        String name();

        /** Which occurrences in the method to redirect, starting at 0. Empty redirects all of them. */
        int[] ordinal() default {};

        /** Fingerprint of the target method, required, see {@link Overwrite#since()} */
        String since() default "";
    }

    /** Container of repeated {@link Call}s */
    @Retention(RetentionPolicy.CLASS)
    @Target(ElementType.METHOD)
    public @interface Calls {
        Call[] value();
    }

    /**
     * Redirects field reads and writes, the annotated method decides which:
     * <ul>
     *     <li>read: {@code static T name(Owner receiver)}, static field {@code static T name()}</li>
     *     <li>write: {@code static void name(Owner receiver, T value)}, static field {@code static void name(T value)}</li>
     * </ul>
     */
    @Retention(RetentionPolicy.CLASS)
    @Target(ElementType.METHOD)
    @Repeatable(Fields.class)
    public @interface Field {
        /** Target method containing the field accesses, with descriptor if it is overloaded */
        String method();

        /** Class the field access is compiled against */
        Class<?> owner();

        /** Name of the field */
        String name();

        /** Which occurrences in the method to redirect, starting at 0. Empty redirects all of them. */
        int[] ordinal() default {};

        /** Fingerprint of the target method, required, see {@link Overwrite#since()} */
        String since() default "";
    }

    /** Container of repeated {@link Field}s */
    @Retention(RetentionPolicy.CLASS)
    @Target(ElementType.METHOD)
    public @interface Fields {
        Field[] value();
    }
}
