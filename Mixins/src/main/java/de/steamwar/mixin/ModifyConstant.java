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
 * Replaces a constant inside a target method, one annotation per constant type: {@link Int}, {@link Long},
 * {@link Float}, {@link Double}, {@link Boolean}, {@link Char}, {@link Byte}, {@link Short}, {@link String} and
 * {@link Class}. The replacing method or field has exactly the constant's type. All of them are repeatable, so one
 * method or field can replace constants in several target methods.
 * <p>
 * On a method: the constant is replaced by the return value of the method, which is added to the target. It takes the
 * original constant or nothing, both of the constant's type:
 * <pre>{@code
 * @ModifyConstant.Int(method = "tick", value = 20, since = "...")
 * private int steamwar$ticksPerSecond(int original) {
 *     return original * 2;
 * }
 * }</pre>
 * On a field: the constant is replaced by reading the field, which is added to the target (or, with {@link Shadow},
 * already exists there). A non-final static field is a value plugin code can change at runtime:
 * <pre>{@code
 * @ModifyConstant.Int(method = "tick", value = 20, since = "...")
 * public static int steamwar$ticksPerSecond = 20;
 * }</pre>
 * Instance methods and fields cannot be used in static target methods and before {@code super(...)} in constructors.
 * <p>
 * javac inlines {@code static final} constants, so constants of other classes are matched as well. Constants inside
 * string concatenations ({@code "a" + b}) are not separate constants and cannot be matched. boolean, char, byte, short
 * and int constants are the same in bytecode, {@code Boolean(true)}, {@code Byte(1)} and {@code Int(1)} match the same
 * instructions: the annotation decides the type of the replacement.
 * The build fails if the constant is not found, e.g. after a Paper update.
 */
public final class ModifyConstant {
    private ModifyConstant() {
        throw new IllegalStateException("Annotation holder");
    }

    /** Replaces an int constant. */
    @Retention(RetentionPolicy.CLASS)
    @Target({ElementType.METHOD, ElementType.FIELD})
    @Repeatable(Ints.class)
    public @interface Int {
        /** Target method, with descriptor if it is overloaded: "tick", "tick(I)V", "<init>()V" or "<clinit>" */
        java.lang.String method();

        /** The constant to replace */
        int value();

        /** Which occurrences in the method to replace, starting at 0. Empty replaces all of them. */
        int[] ordinal() default {};

        /** Fingerprint of the target method, required, see {@link Overwrite#since()} */
        java.lang.String since() default "";
    }

    /** Container of repeated {@link Int}s */
    @Retention(RetentionPolicy.CLASS)
    @Target({ElementType.METHOD, ElementType.FIELD})
    public @interface Ints {
        Int[] value();
    }

    /** Replaces a byte constant. */
    @Retention(RetentionPolicy.CLASS)
    @Target({ElementType.METHOD, ElementType.FIELD})
    @Repeatable(Bytes.class)
    public @interface Byte {
        /** Target method, with descriptor if it is overloaded: "tick", "tick(I)V", "<init>()V" or "<clinit>" */
        java.lang.String method();

        /** The constant to replace */
        byte value();

        /** Which occurrences in the method to replace, starting at 0. Empty replaces all of them. */
        int[] ordinal() default {};

        /** Fingerprint of the target method, required, see {@link Overwrite#since()} */
        java.lang.String since() default "";
    }

    /** Container of repeated {@link Byte}s */
    @Retention(RetentionPolicy.CLASS)
    @Target({ElementType.METHOD, ElementType.FIELD})
    public @interface Bytes {
        Byte[] value();
    }

    /** Replaces a short constant. */
    @Retention(RetentionPolicy.CLASS)
    @Target({ElementType.METHOD, ElementType.FIELD})
    @Repeatable(Shorts.class)
    public @interface Short {
        /** Target method, with descriptor if it is overloaded: "tick", "tick(I)V", "<init>()V" or "<clinit>" */
        java.lang.String method();

        /** The constant to replace */
        short value();

        /** Which occurrences in the method to replace, starting at 0. Empty replaces all of them. */
        int[] ordinal() default {};

        /** Fingerprint of the target method, required, see {@link Overwrite#since()} */
        java.lang.String since() default "";
    }

    /** Container of repeated {@link Short}s */
    @Retention(RetentionPolicy.CLASS)
    @Target({ElementType.METHOD, ElementType.FIELD})
    public @interface Shorts {
        Short[] value();
    }

    /** Replaces a long constant. */
    @Retention(RetentionPolicy.CLASS)
    @Target({ElementType.METHOD, ElementType.FIELD})
    @Repeatable(Longs.class)
    public @interface Long {
        /** Target method, with descriptor if it is overloaded: "tick", "tick(I)V", "<init>()V" or "<clinit>" */
        java.lang.String method();

        /** The constant to replace */
        long value();

        /** Which occurrences in the method to replace, starting at 0. Empty replaces all of them. */
        int[] ordinal() default {};

        /** Fingerprint of the target method, required, see {@link Overwrite#since()} */
        java.lang.String since() default "";
    }

    /** Container of repeated {@link Long}s */
    @Retention(RetentionPolicy.CLASS)
    @Target({ElementType.METHOD, ElementType.FIELD})
    public @interface Longs {
        Long[] value();
    }

    /** Replaces a float constant. */
    @Retention(RetentionPolicy.CLASS)
    @Target({ElementType.METHOD, ElementType.FIELD})
    @Repeatable(Floats.class)
    public @interface Float {
        /** Target method, with descriptor if it is overloaded: "tick", "tick(I)V", "<init>()V" or "<clinit>" */
        java.lang.String method();

        /** The constant to replace */
        float value();

        /** Which occurrences in the method to replace, starting at 0. Empty replaces all of them. */
        int[] ordinal() default {};

        /** Fingerprint of the target method, required, see {@link Overwrite#since()} */
        java.lang.String since() default "";
    }

    /** Container of repeated {@link Float}s */
    @Retention(RetentionPolicy.CLASS)
    @Target({ElementType.METHOD, ElementType.FIELD})
    public @interface Floats {
        Float[] value();
    }

    /** Replaces a double constant. */
    @Retention(RetentionPolicy.CLASS)
    @Target({ElementType.METHOD, ElementType.FIELD})
    @Repeatable(Doubles.class)
    public @interface Double {
        /** Target method, with descriptor if it is overloaded: "tick", "tick(I)V", "<init>()V" or "<clinit>" */
        java.lang.String method();

        /** The constant to replace */
        double value();

        /** Which occurrences in the method to replace, starting at 0. Empty replaces all of them. */
        int[] ordinal() default {};

        /** Fingerprint of the target method, required, see {@link Overwrite#since()} */
        java.lang.String since() default "";
    }

    /** Container of repeated {@link Double}s */
    @Retention(RetentionPolicy.CLASS)
    @Target({ElementType.METHOD, ElementType.FIELD})
    public @interface Doubles {
        Double[] value();
    }

    /** Replaces a boolean constant (true/false, 1/0 in bytecode). */
    @Retention(RetentionPolicy.CLASS)
    @Target({ElementType.METHOD, ElementType.FIELD})
    @Repeatable(Booleans.class)
    public @interface Boolean {
        /** Target method, with descriptor if it is overloaded: "tick", "tick(I)V", "<init>()V" or "<clinit>" */
        java.lang.String method();

        /** The constant to replace */
        boolean value();

        /** Which occurrences in the method to replace, starting at 0. Empty replaces all of them. */
        int[] ordinal() default {};

        /** Fingerprint of the target method, required, see {@link Overwrite#since()} */
        java.lang.String since() default "";
    }

    /** Container of repeated {@link Boolean}s */
    @Retention(RetentionPolicy.CLASS)
    @Target({ElementType.METHOD, ElementType.FIELD})
    public @interface Booleans {
        Boolean[] value();
    }

    /** Replaces a char constant ('a'). */
    @Retention(RetentionPolicy.CLASS)
    @Target({ElementType.METHOD, ElementType.FIELD})
    @Repeatable(Chars.class)
    public @interface Char {
        /** Target method, with descriptor if it is overloaded: "tick", "tick(I)V", "<init>()V" or "<clinit>" */
        java.lang.String method();

        /** The constant to replace */
        char value();

        /** Which occurrences in the method to replace, starting at 0. Empty replaces all of them. */
        int[] ordinal() default {};

        /** Fingerprint of the target method, required, see {@link Overwrite#since()} */
        java.lang.String since() default "";
    }

    /** Container of repeated {@link Char}s */
    @Retention(RetentionPolicy.CLASS)
    @Target({ElementType.METHOD, ElementType.FIELD})
    public @interface Chars {
        Char[] value();
    }

    /** Replaces a String constant. */
    @Retention(RetentionPolicy.CLASS)
    @Target({ElementType.METHOD, ElementType.FIELD})
    @Repeatable(Strings.class)
    public @interface String {
        /** Target method, with descriptor if it is overloaded: "tick", "tick(I)V", "<init>()V" or "<clinit>" */
        java.lang.String method();

        /** The constant to replace */
        java.lang.String value();

        /** Which occurrences in the method to replace, starting at 0. Empty replaces all of them. */
        int[] ordinal() default {};

        /** Fingerprint of the target method, required, see {@link Overwrite#since()} */
        java.lang.String since() default "";
    }

    /** Container of repeated {@link String}s */
    @Retention(RetentionPolicy.CLASS)
    @Target({ElementType.METHOD, ElementType.FIELD})
    public @interface Strings {
        String[] value();
    }

    /** Replaces a class literal ({@code Foo.class}). */
    @Retention(RetentionPolicy.CLASS)
    @Target({ElementType.METHOD, ElementType.FIELD})
    @Repeatable(Classes.class)
    public @interface Class {
        /** Target method, with descriptor if it is overloaded: "tick", "tick(I)V", "<init>()V" or "<clinit>" */
        java.lang.String method();

        /** The constant to replace */
        java.lang.Class<?> value();

        /** Which occurrences in the method to replace, starting at 0. Empty replaces all of them. */
        int[] ordinal() default {};

        /** Fingerprint of the target method, required, see {@link Overwrite#since()} */
        java.lang.String since() default "";
    }

    /** Container of repeated {@link Class}s */
    @Retention(RetentionPolicy.CLASS)
    @Target({ElementType.METHOD, ElementType.FIELD})
    public @interface Classes {
        Class[] value();
    }
}
