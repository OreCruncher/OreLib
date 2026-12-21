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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.orecruncher.lib.scripting.ConstantVariable;

/**
 * An unknown name's error suggests the nearest known one, as OreLib's older engine did: a misspelled condition says
 * what was meant
 */
public class NameSuggestionTests {

    private static String problem(ScriptEngine engine, String script) {
        return assertThrows(ScriptException.class, () -> engine.compile(script)).getMessage();
    }

    private static ScriptEngine engine(ScriptDialect dialect) {
        var engine = new ScriptEngine(dialect);
        engine.property("diurnal.isDay", () -> true);
        engine.property("weather.isRaining", () -> false);
        return engine;
    }

    @Test
    public void aMisspelledNameSuggestsTheNearest() {
        for (var dialect : ScriptDialect.values()) {
            var engine = engine(dialect);
            assertTrue(problem(engine, "diurnal.isDayy()").contains("(did you mean 'diurnal.isDay'?)"), dialect.name());
            assertTrue(problem(engine, "weather.isRainng() && TRUE").contains("(did you mean 'weather.isRaining'?)"), dialect.name());
        }
    }

    @Test
    public void aMisspelledFunctionSuggestsTheNearest() {
        assertTrue(problem(engine(ScriptDialect.MODERN), "math.sqr(4)").contains("(did you mean 'math.sqrt'?)"));
        assertTrue(problem(engine(ScriptDialect.CLASSIC), "CLAMPP(1, 0, 2)").contains("(did you mean 'CLAMP'?)"));
    }

    @Test
    public void theConfigFilesNamesAreSuggestedToo() {
        var engine = engine(ScriptDialect.CLASSIC);
        engine.define("def.SPOOKY_CHANCE", ConstantVariable.of(0.1D));
        assertTrue(problem(engine, "def.SPOOKY_CHANCES > 0").contains("(did you mean 'def.SPOOKY_CHANCE'?)"));
    }

    @Test
    public void nothingIsSuggestedForANameFarFromAny() {
        var message = problem(engine(ScriptDialect.CLASSIC), "player.isInside");
        assertFalse(message.contains("did you mean"), message);
        assertTrue(message.contains("Unable to locate variable 'player.isInside'"), message);
    }

    @Test
    public void suggestionsIgnoreCaseAndStayClose() {
        var known = Arrays.asList("diurnal.isDay", "diurnal.isNight");
        assertEquals(" (did you mean 'diurnal.isDay'?)", NameSuggestions.suggestion("DIURNAL.ISDAYY", known));
        // Within a quarter of the name's length in edits
        assertEquals("", NameSuggestions.suggestion("diurnal.isDawnn", Arrays.asList("diurnal.isNight")));
        assertEquals(1, NameSuggestions.distance("abc", "abd", 3));
    }

    @Test
    public void aFunctionNamedWithoutItsParenthesesSaysSo() {
        // It suggested itself: "Unable to locate variable 'weather.isRaining' (did you mean 'weather.isRaining'?)"
        var engine = engine(ScriptDialect.MODERN);
        for (var script : Arrays.asList("weather.isRaining", "!weather.isRaining", "1 +\n weather.isRaining")) {
            var message = problem(engine, script);
            assertTrue(message.contains("Unable to locate variable 'weather.isRaining': it is a function, called as 'weather.isRaining()'"), message);
            assertFalse(message.contains("did you mean"), message);
        }
    }

    @Test
    public void aVariableCalledSaysSo() {
        // The modern dialect's: the classic one reads a name with or without empty parentheses
        var engine = engine(ScriptDialect.MODERN);
        engine.define("def.SPOOKY_CHANCE", ConstantVariable.of(0.1D));
        var message = problem(engine, "def.SPOOKY_CHANCE() > 0");
        assertTrue(message.contains("Unable to locate function 'def.SPOOKY_CHANCE': it is a variable, used without '()'"), message);
    }

    @Test
    public void theNameItselfIsNoSuggestion() {
        assertEquals("", NameSuggestions.suggestion("Diurnal.IsDay", Arrays.asList("diurnal.isDay")));
        assertEquals(" (did you mean 'diurnal.isNight'?)",
                NameSuggestions.suggestion("diurnal.isNigh", Arrays.asList("diurnal.isNigh", "diurnal.isNight")));
    }
}
