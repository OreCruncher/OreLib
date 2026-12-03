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

/**
 * Which language an engine reads. Both have the 26.x line's engine under them; they differ where scripts written for
 * OreLib's older engine (lib/expression, which Dynamic Surroundings' 1.12.2 configs and resource packs use) would
 * otherwise change their answers. ExpressionCompatibilityTests' cases hold {@link #CLASSIC} to that engine.
 */
public enum ScriptDialect {
    /**
     * The 26.x line's language as it is
     */
    MODERN,
    /**
     * OreLib's older language, with the 26.x line's additions that no older script could have used (the conditional
     * operator, a minus sign before a name, double quotes, def. names). As before: {@code =} and {@code <>} for
     * equal and not equal, {@code %}, numbers with exponents ({@code 1e2}); {@code !} as strong as {@code +} and
     * weaker than {@code *}; comparisons by the left side's kind (a number compares as a number, text as text, a
     * boolean as a boolean: {@code TRUE == 1}, {@code '5' == 5}), a number compared with text that isn't a number
     * compared as text, {@code +} joining text, a boolean on the left of {@code +} an or; numbers worked out and
     * compared at a float's precision, as the game's values are floats; empty parentheses after a variable read it
     * ({@code weather.isRaining()}); and the older functions ({@code IF}, {@code MATCH}, {@code ONEOF}, {@code MAX},
     * {@code SIN} in degrees...) beside the 26.x line's.
     */
    CLASSIC
}
