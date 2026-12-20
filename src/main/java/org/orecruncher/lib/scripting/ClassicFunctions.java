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

package org.orecruncher.lib.scripting;

import org.orecruncher.lib.math.MathStuff;
import org.orecruncher.lib.random.XorShiftRandom;
import org.orecruncher.lib.scripting.engine.ClassicValues;
import org.orecruncher.lib.scripting.engine.ScriptException;

import java.util.regex.Pattern;

/**
 * The functions and constants of OreLib's older engine (lib/expression), for {@link
 * org.orecruncher.lib.scripting.engine.ScriptDialect#CLASSIC}: the same names, arguments and answers, beside the 26.x
 * line's {@code lib.*} and {@code math.*}. They read their arguments as the older engine did ({@link ClassicValues}):
 * MAX picks by its comparison, MATCH matches the whole of its text, the trigonometry is in degrees, from OreLib's
 * table of sines, as it was. Names are matched ignoring case.
 */
public final class ClassicFunctions {

    private ClassicFunctions() {
    }

    public static void configure(IConfigureDefinition config) {
        config.defineVariable("PI", ConstantVariable.of((double) MathStuff.PI_F));
        config.defineVariable("e", ConstantVariable.of((double) MathStuff.E_F));

        // Only the branch chosen is evaluated
        config.function("IF")
                .param(ArgType.ANY).param(ArgType.ANY).param(ArgType.ANY)
                .pure()
                .lazy()
                .handler(args -> ClassicValues.asBoolean(args.value(0)) ? args.value(1) : args.value(2));
        config.function("NOT")
                .param(ArgType.ANY)
                .pure()
                .handler(args -> !ClassicValues.asBoolean(args.value(0)));
        // A constant pattern is compiled with the script, so a bad one fails it then
        config.function("MATCH")
                .param(LibraryFunctions.REGEX).param(ArgType.ANY)
                .pure()
                .handler(args -> args.<Pattern>get(0).matcher(ClassicValues.asString(args.value(1))).matches());
        config.function("ONEOF")
                .param(ArgType.ANY).varParams(ArgType.ANY)
                .pure()
                .handler(args -> {
                    if (args.count() < 2)
                        ScriptException.throwException("ONEOF requires at least two parameters");
                    var selector = args.value(0);
                    for (int i = 1; i < args.count(); i++)
                        if (ClassicValues.compare(selector, args.value(i)) == 0)
                            return true;
                    return false;
                });
        config.function("MAX")
                .varParams(ArgType.ANY)
                .pure()
                .handler(args -> pick(args, "MAX", 1));
        config.function("MIN")
                .varParams(ArgType.ANY)
                .pure()
                .handler(args -> pick(args, "MIN", -1));
        number(config, "ABS", MathStuff::abs);
        number(config, "ROUND", x -> Math.round(x));
        number(config, "FLOOR", x -> (float) Math.floor(x));
        number(config, "CEILING", x -> (float) Math.ceil(x));
        number(config, "SQRT", x -> (float) Math.sqrt(x));
        number(config, "SIN", x -> MathStuff.sin(MathStuff.toRadians(x)));
        number(config, "COS", x -> MathStuff.cos(MathStuff.toRadians(x)));
        number(config, "TAN", x -> MathStuff.tan(MathStuff.toRadians(x)));
        number(config, "RAD", MathStuff::toRadians);
        number(config, "DEG", MathStuff::toDegrees);
        config.function("CLAMP")
                .param(ArgType.ANY).param(ArgType.ANY).param(ArgType.ANY)
                .pure()
                .handler(args -> ClassicValues.number(MathStuff.clamp(number(args, 0, "CLAMP"),
                        number(args, 1, "CLAMP"), number(args, 2, "CLAMP"))));
        // A new value each time: not pure
        config.function("RANDOM")
                .handler(args -> ClassicValues.number(XorShiftRandom.current().nextFloat()));
    }

    private interface FloatOperator {
        float apply(float x);
    }

    private static void number(IConfigureDefinition config, String name, FloatOperator operator) {
        config.function(name)
                .param(ArgType.ANY)
                .pure()
                .handler(args -> ClassicValues.number(operator.apply(number(args, 0, name))));
    }

    // An argument as a number; text that isn't one fails the call, at the call (a bare NumberFormatException,
    // saying only "For input string", reached the log with no function or place)
    private static float number(ScriptArguments args, int index, String name) {
        try {
            return ClassicValues.asNumber(args.value(index));
        } catch (NumberFormatException e) {
            ScriptException.throwException(String.format("%s: argument %d is not a number", name, index + 1));
            return 0F;
        }
    }

    // The greatest (direction 1) or least (-1) of the arguments, by the older engine's comparison, as given
    private static Object pick(ScriptArguments args, String name, int direction) {
        if (args.count() == 0)
            ScriptException.throwException(name + " requires at least one parameter");
        var picked = args.value(0);
        for (int i = 1; i < args.count(); i++) {
            var value = args.value(i);
            if (Integer.signum(ClassicValues.compare(value, picked)) == direction)
                picked = value;
        }
        return picked;
    }
}
