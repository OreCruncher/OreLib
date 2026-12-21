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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.orecruncher.lib.scripting.engine.ScriptDialect;
import org.orecruncher.lib.scripting.engine.ScriptEngine;
import org.orecruncher.lib.scripting.engine.ScriptException;

/**
 * What {@link ScriptDialect#CLASSIC} adds to OreLib's older language from the 26.x line's, none of which an older
 * script could have used, and what stays the 26.x line's own in {@link ScriptDialect#MODERN}. The older language
 * itself is held by ScriptCompatibilityTests.
 */
public class ClassicDialectTests {

    private static Object eval(ScriptEngine engine, String script) {
        return engine.compile(script).eval();
    }

    @Test
    public void theConditionalOperatorReads() {
        var engine = ScriptCompatibilityTests.engine();
        assertEquals("wet", eval(engine, "weather.isRaining ? 'wet' : 'dry'"));
        assertEquals(2D, eval(engine, "weather.isThundering ? 1 : dim.id == -1 ? 2 : 3"));
    }

    @Test
    public void aMinusSignBeforeANameNegatesIt() {
        assertEquals(1D, eval(ScriptCompatibilityTests.engine(), "-dim.id"));
    }

    @Test
    public void doubleQuotesMakeTextToo() {
        assertEquals(true, eval(ScriptCompatibilityTests.engine(), "dim.name == \"the_nether\""));
    }

    @Test
    public void namesReadWithOrWithoutParentheses() {
        var engine = ScriptCompatibilityTests.engine();
        assertEquals(true, eval(engine, "weather.isRaining"));
        assertEquals(true, eval(engine, "weather.isRaining()"));
        assertEquals(-1D, eval(engine, "dim.id()"));
    }

    @Test
    public void theNewerFunctionsAreThereToo() {
        var engine = ScriptCompatibilityTests.engine();
        assertEquals(true, eval(engine, "lib.isBetween(weather.rainIntensity, 0.5, 0.7)"));
        // math.sin is the 26.x line's, in radians; SIN the older one's, in degrees
        assertEquals(1D, (Double) eval(engine, "math.sin(math.pi / 2)"), 1e-9);
        assertEquals(1D, (Double) eval(engine, "SIN(90)"), 1e-3);
    }

    @Test
    public void aNotAfterAStrongerOperatorIsItsOperand() {
        // The older engine (and this one, before) closed the * of "x * !b" before b was read: alone it didn't compile,
        // and with something weaker to its left it compiled as "(c * a) == !b"
        var engine = ScriptCompatibilityTests.engine();
        assertEquals(2D, eval(engine, "2 * !FALSE"));
        // A minus takes the boolean ! gives as 1 or 0, as the classic + and * do
        assertEquals(-1D, eval(engine, "-!FALSE"));
        assertEquals(true, eval(engine, "2 == 2 * !FALSE"));
        assertEquals(true, eval(engine, "weather.isRaining && 3 * !weather.isThundering == 3"));
        // ! stays as strong as +, weaker than *: a * after its operand is inside it, as before
        assertEquals(true, eval(engine, "!0 * 5"));
        assertEquals(6D, eval(engine, "6 / !FALSE * 0"), "6 / !(FALSE * 0)");
        assertEquals(2D, eval(engine, "2 * !1 * 0"), "2 * !(1 * 0)");
    }

    @Test
    public void aMinusOrNotReadsItsOperandAsTheClassicOperatorsDo() {
        var engine = ScriptCompatibilityTests.engine();
        // The 26.x line's conversions refused a boolean after a minus; the classic * took it as 1 or 0
        assertEquals(-1D, eval(engine, "-weather.isRaining"));
        assertEquals(0D, eval(engine, "-weather.isThundering"));
        assertEquals(1D, eval(engine, "--TRUE"));
        assertEquals(true, eval(engine, "-weather.isThundering == 0"), "not -0, below 0 as a float compares");
        assertEquals(-5D, eval(engine, "-'5'"));
        assertEquals(eval(engine, "0 - weather.rainIntensity"), eval(engine, "-weather.rainIntensity"), "at a float's precision");
        // Text that isn't a number fails at the minus, folded as the script compiles or as it runs
        var folded = assertThrows(ScriptException.class, () -> engine.compile("-'a'"));
        assertTrue(folded.getMessage().contains("Operand of '-' is not a number"), folded.getMessage());
        var running = assertThrows(ScriptException.class, () -> engine.compile("-dim.name").eval());
        assertTrue(running.getMessage().contains("Operand of '-' is not a number"), running.getMessage());
        // ! takes a value as a condition does: a number true unless 0, text only if it says TRUE
        assertEquals(false, eval(engine, "!5"));
        assertEquals(true, eval(engine, "!0"));
        assertEquals(false, eval(engine, "!'true'"));
        assertEquals(true, eval(engine, "!'yes'"));
        assertEquals(true, eval(engine, "!dim.name"));
        // The modern dialect keeps its own: no boolean after a minus
        var modern = new ScriptEngine(ScriptDialect.MODERN);
        assertThrows(ScriptException.class, () -> modern.compile("-true"));
    }

    @Test
    public void textThatIsNotANumberFailsTheCallByName() {
        var engine = ScriptCompatibilityTests.engine();
        // Folded as the script compiles, its argument constant
        var folded = assertThrows(ScriptException.class, () -> engine.compile("ABS('q')"));
        assertTrue(folded.getMessage().contains("ABS: argument 1 is not a number"), folded.getMessage());
        var clamp = assertThrows(ScriptException.class, () -> engine.compile("CLAMP(1, 'a', 2)"));
        assertTrue(clamp.getMessage().contains("CLAMP: argument 2 is not a number"), clamp.getMessage());
        // As it runs, its argument the game's
        var running = assertThrows(ScriptException.class, () -> engine.compile("SQRT(dim.name)").eval());
        assertTrue(running.getMessage().contains("SQRT: argument 1 is not a number"), running.getMessage());
    }

    @Test
    public void theModernDialectKeepsItsOwnRules() {
        var modern = new ScriptEngine(ScriptDialect.MODERN);
        modern.property("dim.id", () -> -1D);
        // No =, <>, % or exponents; ! strongest; types compared strictly; names that are functions need ()
        assertThrows(ScriptException.class, () -> modern.compile("1 = 1"));
        assertThrows(ScriptException.class, () -> modern.compile("1 <> 2"));
        assertThrows(ScriptException.class, () -> modern.compile("7 % 3"));
        assertThrows(ScriptException.class, () -> modern.compile("dim.id == -1"));
        // (!1) * 0 there, and a boolean isn't a number; the classic dialect reads !(1 * 0), true
        assertThrows(ScriptException.class, () -> eval(modern, "!1 * 0"));
        assertEquals(true, eval(ScriptCompatibilityTests.engine(), "!1 * 0"));
        assertEquals(false, eval(modern, "true == 1"));
        assertEquals(true, eval(modern, "dim.id() == -1"));
        assertThrows(ScriptException.class, () -> modern.compile("IF(true, 1, 2)"));
    }
}
