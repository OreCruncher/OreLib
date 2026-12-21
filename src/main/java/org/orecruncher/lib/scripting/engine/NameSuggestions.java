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
import java.util.Locale;

/**
 * The nearest known name to a misspelled one, for the error saying a name isn't known: "Unable to locate variable
 * 'diurnal.isDayy' (did you mean 'diurnal.isDay'?)". From OreLib's older engine (lib/expression's Compiler); the 26.x
 * line's engine took it from here (Dynamic Surroundings 5.4.0).
 */
final class NameSuggestions {

    private NameSuggestions() {
    }

    /**
     * " (did you mean 'x'?)" for the nearest of the known names, or nothing if none is close: within a quarter of the
     * name's length in edits, and at least one, ignoring case
     */
    @Nonnull
    static String suggestion(@Nonnull String name, @Nonnull Iterable<String> known) {
        String lower = name.toLowerCase(Locale.ROOT);
        int limit = Math.max(1, name.length() / 4);
        String best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (String candidate : known) {
            int d = distance(lower, candidate.toLowerCase(Locale.ROOT), limit);
            // The name itself is no suggestion: it is known, as another kind (a function named without its
            // parentheses), which the caller says instead
            if (d > 0 && d < bestDistance) {
                bestDistance = d;
                best = candidate;
            }
        }
        return best != null && bestDistance <= limit ? " (did you mean '" + best + "'?)" : "";
    }

    /**
     * Edits from one name to another (Levenshtein), or more than the limit once it is plainly beyond it
     */
    static int distance(@Nonnull String a, @Nonnull String b, int limit) {
        if (Math.abs(a.length() - b.length()) > limit)
            return limit + 1;
        int[] previous = new int[b.length() + 1];
        int[] current = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++)
            previous[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            current[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                current[j] = Math.min(Math.min(current[j - 1] + 1, previous[j] + 1), previous[j - 1] + cost);
            }
            int[] t = previous;
            previous = current;
            current = t;
        }
        return previous[b.length()];
    }
}
