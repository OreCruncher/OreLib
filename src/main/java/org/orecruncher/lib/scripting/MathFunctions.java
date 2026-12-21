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

// Ported from Dynamic Surroundings' 26.x line (lib/scripting/MathFunctions.java).

package org.orecruncher.lib.scripting;

/**
 * Core math functions that are automatically defined for the Script Engine when it is initialized
 */
public final class MathFunctions {

    public static void configure(IConfigureDefinition setup) {

        setup.defineVariable("math.pi", ConstantVariable.of(Math.PI));
        setup.defineVariable("math.tau", ConstantVariable.of(2D * Math.PI));
        setup.defineVariable("math.e", ConstantVariable.of(Math.E));

        setup.numberFunction("math.cos", Math::cos);
        setup.numberFunction("math.sin", Math::sin);
        setup.numberFunction("math.tan", Math::tan);
        setup.numberFunction("math.toDegrees", Math::toDegrees);
        setup.numberFunction("math.toRadians", Math::toRadians);

        setup.numberFunction("math.pow", Math::pow);
        setup.numberFunction("math.log", Math::log);
        setup.numberFunction("math.exp", Math::exp);

        setup.numberFunction("math.sqrt", Math::sqrt);
        setup.numberFunction("math.abs", Math::abs);

        // math.round(value) or math.round(value, places)
        setup.function("math.round")
                .param(ArgType.NUMBER)
                .optional(ArgType.INTEGER)
                .pure()
                .handler(args -> round(args.number(0), args.count() > 1 ? args.integer(1) : 0));

        // Not pure: a different result on every call
        setup.function("math.random")
                .handler(args -> Math.random());
    }

    /**
     * Rounds to the number of decimal places. A negative number of places rounds to the left of the decimal
     * point, so round(1234, -2) is 1200.
     */
    private static double round(double number, int places) {
        if (places == 0)
            return Math.round(number);
        if (places > 0) {
            var factor = Math.pow(10, places);
            return Math.round(number * factor) / factor;
        }
        var factor = Math.pow(10, -places);
        return Math.round(number / factor) * factor;
    }
}
