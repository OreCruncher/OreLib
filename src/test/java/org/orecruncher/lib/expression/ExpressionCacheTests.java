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

package org.orecruncher.lib.expression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.apache.logging.log4j.LogManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.orecruncher.lib.logging.ModLog;

public class ExpressionCacheTests {

	private float dimId;
	private String dimName;
	private boolean raining;
	private boolean failing;
	private ExpressionCache cache;

	@BeforeEach
	public void setUp() {
		final DynamicVariantList list = new DynamicVariantList();
		list.add(new Dynamic.DynamicNumber("dim.id", () -> this.dimId));
		list.add(new Dynamic.DynamicString("dim.name", () -> this.dimName));
		list.add(new Dynamic.DynamicBoolean("weather.isRaining", () -> this.raining));
		// Throws while failing is set, as a variable might while the world loads
		list.add(new Dynamic.DynamicBoolean("flaky.value", () -> {
			if (this.failing)
				throw new IllegalStateException("not ready");
			return true;
		}));
		this.cache = new ExpressionCache(ModLog.setLogger("test", LogManager.getLogger("test")));
		this.cache.add(list);
	}

	@Test
	public void dynamicNumberOnTheLeftOfAComparisonIsCurrent() {
		this.dimId = -1;
		assertTrue(this.cache.check("dim.id == -1"), "nothing had read dim.id before the comparison");

		this.dimId = 0;
		this.cache.reset();
		assertFalse(this.cache.check("dim.id == -1"), "the value from before the reset was used");
		assertTrue(this.cache.check("dim.id == 0"));
	}

	@Test
	public void dynamicStringAndBooleanOnTheLeftAreCurrent() {
		this.dimName = "twilight_forest";
		this.raining = true;
		assertTrue(this.cache.check("dim.name == 'twilight_forest'"));
		assertTrue(this.cache.check("weather.isRaining == TRUE"));
		assertEquals(4F, this.cache.eval("MAX(dim.id, 4)").asNumber());
	}

	@Test
	public void aNumberComparedWithTextIsComparedAsText() {
		this.dimId = 0;
		// Comparing a number with text threw, and the script was false from then on
		assertFalse(this.cache.check("dim.id == 'nether'"));
		assertTrue(this.cache.check("dim.id != 'nether'"));
		assertTrue(this.cache.check("ONEOF(dim.id, 'nether', 0)"));
		// Text that is a number still compares as a number
		assertTrue(this.cache.check("dim.id == '0'"));
		assertTrue(this.cache.getNaughtyList().isEmpty(), "a script failed: " + this.cache.getNaughtyList());
	}

	@Test
	public void anEvaluationErrorIsLoggedOnceAndTheScriptTriedAgain() {
		this.failing = true;
		final String script = "flaky.value && weather.isRaining == FALSE";
		assertFalse(this.cache.check(script));
		this.cache.reset();
		assertFalse(this.cache.check(script));
		assertEquals(1, this.cache.getNaughtyList().size(), "the error was recorded more than once");
		assertEquals(0F, this.cache.eval(script).asNumber());
		assertNotNull(this.cache.compile(script).getError());
		// What it reads is there again: the script works, as it would not have when the error was kept
		this.failing = false;
		this.cache.reset();
		assertTrue(this.cache.check(script));
	}

	@Test
	public void aCompileErrorIsKept() {
		final Script script = this.cache.compile("dim.id ==");
		assertFalse(script.isCompiled());
		assertFalse(script.check());
		assertFalse(this.cache.check("dim.id =="));
		assertEquals(1, this.cache.getNaughtyList().size(), "the error was recorded more than once");
		assertNotNull(script.getError());
	}

	@Test
	public void aCompiledScriptCanBeKeptAndFollowsTheVariables() {
		final String text = "dim.id == 1";
		final Script script = this.cache.compile(text);
		assertTrue(script.isCompiled());
		// The same script for the same text, whichever String it comes in
		assertSame(script, this.cache.compile(new String(text.toCharArray())));
		this.dimId = 1;
		assertTrue(script.check());
		this.dimId = 2;
		this.cache.reset();
		assertFalse(script.check());
		assertTrue(this.cache.compile("").check());
	}

	@Test
	public void leadingParenthesisOrCommaIsAnErrorWithAMessage() {
		for (final String script : new String[] { ")", ",1", ") && weather.isRaining" }) {
			final IVariant result = this.cache.eval(script);
			assertFalse(result.asBoolean(), script);
			assertNotNull(result.asString(), script);
			assertEquals(0F, result.asNumber(), script);
		}
	}

	@Test
	public void notMayOpenAGroupOrAParameter() {
		this.raining = false;
		this.dimId = 0;
		assertTrue(this.cache.check("(!weather.isRaining)"));
		assertTrue(this.cache.check("!((!weather.isRaining && dim.id == 1) || dim.id == 2)"));
		assertFalse(this.cache.check("((!weather.isRaining) && dim.id == 1)"));
		assertEquals(1F, this.cache.eval("MAX(0, !weather.isRaining)").asNumber());
		assertTrue(this.cache.getNaughtyList().isEmpty(), "a script failed: " + this.cache.getNaughtyList());
		// A binary operator there still needs something on its left
		assertFalse(this.cache.check("(&& weather.isRaining)"));
		assertEquals(1, this.cache.getNaughtyList().size());
	}

	@Test
	public void emptyScriptIsTrue() {
		assertTrue(this.cache.check(""));
	}

	private String errorOf(final String script) {
		final Script compiled = this.cache.compile(script);
		assertFalse(compiled.isCompiled(), script);
		return compiled.getError();
	}

	@Test
	public void anUnknownNameSaysWhatItIsAndSuggestsTheNearest() {
		final String variable = errorOf("dim.idd == 1");
		assertTrue(variable.startsWith("Unknown variable 'dim.idd'"), variable);
		assertTrue(variable.contains("did you mean 'dim.id'"), variable);
		final String function = errorOf("MAXX(1, 2) > 0");
		assertTrue(function.startsWith("Unknown function 'MAXX'"), function);
		assertTrue(function.contains("did you mean 'MAX'"), function);
		// In a function's arguments it was read as a number ("For input string: ...")
		assertTrue(errorOf("MAX(nothing.like.it, 1)").startsWith("Unknown variable 'nothing.like.it'"));
		// Nothing close: no suggestion
		assertFalse(errorOf("nothing.like.it").contains("did you mean"));
		// A name starting with an underscore was dropped without a word
		assertTrue(errorOf("_missing || TRUE").startsWith("Unknown variable '_missing'"));
	}

	@Test
	public void matchCompilesALiteralRegularExpressionOnce() {
		this.dimName = "twilight_forest";
		assertTrue(this.cache.check("MATCH('twilight.*', dim.name)"));
		assertFalse(this.cache.check("MATCH('nether', dim.name)"));
		// A bad literal one fails as the script compiles, not each time it runs
		final String bad = errorOf("MATCH('twilight[', dim.name)");
		assertTrue(bad.startsWith("Invalid regular expression 'twilight['"), bad);
		// One from a variable can only be found wanting when it runs
		this.dimName = "[";
		this.cache.reset();
		final Script fromVariable = this.cache.compile("MATCH(dim.name, 'x')");
		assertTrue(fromVariable.isCompiled());
		assertFalse(fromVariable.check());
		assertTrue(fromVariable.getError().startsWith("Invalid regular expression '['"));
		assertTrue(Patterns.size() <= Patterns.LIMIT);
	}
}
