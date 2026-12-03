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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.orecruncher.lib.expression.ExpressionCompatibilityTests;
import org.orecruncher.lib.scripting.engine.ClassicValues;
import org.orecruncher.lib.scripting.engine.ScriptDialect;
import org.orecruncher.lib.scripting.engine.ScriptEngine;
import org.orecruncher.lib.scripting.engine.ScriptException;
import org.orecruncher.lib.scripting.engine.expression.Expression;

/**
 * The 26.x line's engine reading {@link ScriptDialect#CLASSIC}, held to the same cases as OreLib's older engine
 * (ExpressionCompatibilityTests, compatibility.cases): a script a pack has gives the same answer on either.
 */
public class ScriptCompatibilityTests {

    private static final float TOLERANCE = 0.001F;

    /**
     * The older engine's test variables, as the game gives them: numbers are floats
     */
    static ScriptEngine engine() {
        var engine = new ScriptEngine(ScriptDialect.CLASSIC);
        engine.property("dim.id", () -> (double) -1F);
        engine.property("dim.name", () -> "the_nether");
        engine.property("weather.isRaining", () -> true);
        engine.property("weather.isThundering", () -> false);
        engine.property("weather.rainIntensity", () -> (double) 0.6F);
        engine.property("biome.isMountain", () -> true);
        engine.property("biome.isSwamp", () -> false);
        engine.property("biome.name", () -> "Extreme Hills");
        engine.property("player.temperature", () -> (double) 0.25F);
        engine.property("flaky.value", () -> {
            throw new IllegalStateException("not ready");
        });
        return engine;
    }

    @TestFactory
    public Stream<DynamicTest> everyCaseHasItsAnswer() throws IOException {
        var engine = engine();
        return ExpressionCompatibilityTests.cases().stream()
                .map(c -> DynamicTest.dynamicTest(c.toString(), () -> check(engine, c.expected(), c.script())));
    }

    private static void check(ScriptEngine engine, String expected, String script) {
        Expression compiled;
        try {
            compiled = engine.compile(script);
        } catch (ScriptException e) {
            // A script that always fails reads false and 0, whether it fails compiling or evaluating
            if ("error".equals(expected) || "evalerror".equals(expected))
                return;
            fail("didn't compile: " + e.getMessage());
            return;
        }
        if ("error".equals(expected)) {
            // Today's engine refuses it, so no pack depends on it: this one may read it
            return;
        }
        Object result;
        try {
            result = compiled.eval();
        } catch (RuntimeException e) {
            if ("evalerror".equals(expected))
                return;
            fail("failed: " + e.getMessage());
            return;
        }
        if ("evalerror".equals(expected))
            fail("evaluated, giving " + result);
        if ("true".equals(expected) || "false".equals(expected)) {
            assertEquals(Boolean.parseBoolean(expected), ClassicValues.asBoolean(result), "as a condition, from " + result);
        } else if (expected.startsWith("'")) {
            assertEquals(expected.substring(1, expected.length() - 1), ClassicValues.asString(result));
        } else {
            assertEquals(Float.parseFloat(expected), ClassicValues.asNumber(result), TOLERANCE, "from " + result);
        }
    }

    @Test
    public void randomIsFromZeroToOne() {
        var engine = engine();
        var random = engine.compile("RANDOM()");
        boolean differs = false;
        float first = ClassicValues.asNumber(random.eval());
        for (int i = 0; i < 1000; i++) {
            float r = ClassicValues.asNumber(random.eval());
            assertTrue(r >= 0F && r < 1F, "RANDOM() gave " + r);
            differs |= r != first;
        }
        assertTrue(differs, "RANDOM() gave the same value every time: folded as a constant?");
    }
}
