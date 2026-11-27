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
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.apache.logging.log4j.LogManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.orecruncher.lib.logging.ModLog;

public class ExpressionCacheTests {

	private float dimId;
	private String dimName;
	private boolean raining;
	private ExpressionCache cache;

	@BeforeEach
	public void setUp() {
		final DynamicVariantList list = new DynamicVariantList();
		list.add(new Dynamic.DynamicNumber("dim.id", () -> this.dimId));
		list.add(new Dynamic.DynamicString("dim.name", () -> this.dimName));
		list.add(new Dynamic.DynamicBoolean("weather.isRaining", () -> this.raining));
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
	public void evaluationErrorsAreCaughtAndRemembered() {
		this.dimId = 0;
		// Compiles, but comparing a number with text throws when evaluated
		assertFalse(this.cache.check("dim.id == 'nether'"));
		assertFalse(this.cache.check("dim.id == 'nether'"));
		assertEquals(1, this.cache.getNaughtyList().size(), "the error was recorded more than once");
		assertEquals(0F, this.cache.eval("dim.id == 'nether'").asNumber());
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
}
