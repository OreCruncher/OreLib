/*
 * Licensed under the MIT License (MIT).
 *
 * Copyright (c) OreCruncher
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */

package org.orecruncher.lib.scripting.engine;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * How {@link ScriptDialect#CLASSIC} reads and combines values: as OreLib's older engine's (lib/expression's
 * NumberValue, StringValue and BooleanValue), on the 26.x line's values (Boolean, Double, String). Numbers are worked
 * out and compared at a float's precision, as the older engine's were: the game's values are floats, so 0.6 read from
 * one is 0.6 written in a script.
 */
public final class ClassicValues {

    private ClassicValues() {
    }

    /**
     * A number is true unless 0; text only if it says TRUE, in any case
     */
    public static boolean asBoolean(@Nullable Object value) {
        if (value instanceof Boolean b)
            return b;
        if (value instanceof Number n)
            return n.floatValue() != 0F;
        if (value instanceof String s)
            return "TRUE".equalsIgnoreCase(s);
        return false;
    }

    /**
     * A boolean is 1 or 0; text is read as a number, failing if it isn't one
     *
     * @throws NumberFormatException for text that isn't a number
     */
    public static float asNumber(@Nullable Object value) {
        if (value instanceof Number n)
            return n.floatValue();
        if (value instanceof Boolean b)
            return b ? 1F : 0F;
        if (value instanceof String s)
            return Float.parseFloat(s);
        throw new NumberFormatException("no value");
    }

    /**
     * A whole number without its point, a boolean as TRUE or FALSE
     */
    @Nonnull
    public static String asString(@Nullable Object value) {
        if (value instanceof Boolean b)
            return b ? "TRUE" : "FALSE";
        if (value instanceof Number n) {
            float f = n.floatValue();
            int i = (int) f;
            return i == f ? Integer.toString(i) : Float.toString(f);
        }
        return value == null ? "" : value.toString();
    }

    /**
     * Compares by the left side's kind: a number as a number (but as text against text that isn't a number, so never
     * equal and no failure), text as text, a boolean as a boolean
     */
    public static int compare(@Nullable Object left, @Nullable Object right) {
        if (left instanceof Boolean b)
            return Boolean.compare(b, asBoolean(right));
        if (left instanceof Number n) {
            float other;
            try {
                other = asNumber(right);
            } catch (NumberFormatException notANumber) {
                return asString(left).compareTo(asString(right));
            }
            return Float.compare(n.floatValue(), other);
        }
        return asString(left).compareTo(asString(right));
    }

    /**
     * {@code +} by the left side's kind: numbers add, text joins, a boolean is an or
     *
     * @throws NumberFormatException for a number plus text that isn't a number
     */
    @Nonnull
    public static Object add(@Nullable Object left, @Nullable Object right) {
        if (left instanceof Number n)
            return number(n.floatValue() + asNumber(right));
        if (left instanceof Boolean b)
            return b || asBoolean(right);
        return asString(left).concat(asString(right));
    }

    /**
     * A float's result as the engine's number
     */
    public static Double number(float value) {
        return (double) value;
    }
}
