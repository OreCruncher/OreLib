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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.orecruncher.lib.scripting.engine.ScriptDialect;

/**
 * An execution context reading {@link ScriptDialect#CLASSIC}, as Dynamic Surroundings uses it: a blank script is true,
 * any result reads as a condition, a broken script is found as a config loads and listed for diagnostics, and the
 * diagnostics' lines read as text.
 */
public class ClassicContextTests {

    private boolean raining = true;
    private boolean ready = true;

    private ExecutionContext context() {
        var context = new ExecutionContext("test", new RecordingLog(), ScriptDialect.CLASSIC);
        context.add(new VariableSet("weather") {
            @Override
            public void configure(IConfigureDefinition config) {
                config.property(this.id("isRaining"), () -> ClassicContextTests.this.raining);
                config.property(this.id("rainfall"), () -> (double) 0.6F);
            }
        });
        context.add(new VariableSet("late") {
            @Override
            public void configure(IConfigureDefinition config) {
                config.property(this.id("value"), () -> {
                    if (!ClassicContextTests.this.ready)
                        throw new IllegalStateException("not ready");
                    return true;
                });
            }
        });
        return context;
    }

    @Test
    public void aBlankScriptIsTrue() {
        var context = context();
        assertTrue(context.check(new Script("")));
        assertTrue(context.check(new Script("   ")));
    }

    @Test
    public void anyResultReadsAsACondition() {
        var context = context();
        assertTrue(context.check(new Script("5")));
        assertFalse(context.check(new Script("0")));
        assertTrue(context.check(new Script("'true'")));
        assertFalse(context.check(new Script("'yes'")));
        assertTrue(context.check(new Script("weather.isRaining")));
    }

    @Test
    public void conditionsFollowTheGame() {
        var context = context();
        var script = new Script("weather.isRaining && weather.rainfall == 0.6");
        assertTrue(context.check(script));
        this.raining = false;
        assertFalse(context.check(script));
    }

    @Test
    public void aBrokenScriptIsFoundAsTheConfigLoads() {
        var context = context();
        assertFalse(context.compileProblem(new Script("weather.isRaining && player.isInside")).orElse("").isEmpty());
        assertEquals("", context.compileProblem(new Script("weather.isRaining")).orElse(""));
        assertTrue(context.failingScripts().contains("weather.isRaining && player.isInside"));
    }

    @Test
    public void aFailedEvaluationIsTriedAgainAndListed() {
        var context = context();
        var script = new Script("late.value");
        this.ready = false;
        assertFalse(context.check(script));
        assertTrue(context.failingScripts().contains("late.value"));
        this.ready = true;
        assertTrue(context.check(script));
    }

    @Test
    public void theDiagnosticsLinesReadAsText() {
        var context = context();
        assertEquals("Weather: rainfall: 0.6", context.evalAsString(
                new Script("'Weather: ' + IF(weather.isRaining, 'rainfall: ' + weather.rainfall, 'not raining')")));
        assertEquals("TRUE", context.evalAsString(new Script("weather.isRaining")));
    }

    @Test
    public void theNamesAreListed() {
        var names = context().names();
        assertTrue(names.contains("weather.isRaining"));
        assertTrue(names.contains("IF"));
        assertTrue(names.contains("math.sin"));
    }
}
