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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.apache.logging.log4j.LogManager;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.orecruncher.lib.logging.ModLog;

/**
 * The script language as Dynamic Surroundings' configs and resource packs use it today, held to OreLib's engine: every
 * case in {@code compatibility.cases} (its format is described there). An engine that replaces this one runs the same
 * cases, so the scripts packs have keep their answers; each kept quirk is marked there.
 */
public class ExpressionCompatibilityTests {

	static final String CASES = "/org/orecruncher/lib/expression/compatibility.cases";
	private static final float TOLERANCE = 0.001F;

	/**
	 * A case: what the script gives, the script, and where it is in the file
	 */
	public static final class Case {
		final int line;
		final String expected;
		final String script;

		Case(final int line, final String expected, final String script) {
			this.line = line;
			this.expected = expected;
			this.script = script;
		}

		public String expected() {
			return this.expected;
		}

		public String script() {
			return this.script;
		}

		@Override
		public String toString() {
			return "line " + this.line + ": " + this.script;
		}
	}

	/**
	 * The cases in the file, in order
	 */
	public static List<Case> cases() throws IOException {
		final List<Case> cases = new ArrayList<>();
		try (InputStream in = ExpressionCompatibilityTests.class.getResourceAsStream(CASES)) {
			assertNotNull(in, CASES);
			final BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
			String text;
			int line = 0;
			while ((text = reader.readLine()) != null) {
				line++;
				final String trimmed = text.trim();
				if (trimmed.isEmpty() || trimmed.startsWith("#"))
					continue;
				// The expected value is the first word, or quoted text
				final int end;
				if (trimmed.startsWith("'")) {
					end = trimmed.indexOf('\'', 1) + 1;
					assertTrue(end > 0, "unterminated expected text at line " + line);
				} else {
					int space = 0;
					while (space < trimmed.length() && !Character.isWhitespace(trimmed.charAt(space)))
						space++;
					end = space;
				}
				final String script = trimmed.substring(end).trim();
				assertFalse(script.isEmpty(), "no script at line " + line);
				cases.add(new Case(line, trimmed.substring(0, end), script));
			}
		}
		return cases;
	}

	/**
	 * The variables the cases are written against: the kinds Dynamic Surroundings defines
	 */
	static DynamicVariantList variables() {
		final DynamicVariantList list = new DynamicVariantList();
		list.add(new Dynamic.DynamicNumber("dim.id", () -> -1F));
		list.add(new Dynamic.DynamicString("dim.name", () -> "the_nether"));
		list.add(new Dynamic.DynamicBoolean("weather.isRaining", () -> true));
		list.add(new Dynamic.DynamicBoolean("weather.isThundering", () -> false));
		list.add(new Dynamic.DynamicNumber("weather.rainIntensity", () -> 0.6F));
		list.add(new Dynamic.DynamicBoolean("biome.isMountain", () -> true));
		list.add(new Dynamic.DynamicBoolean("biome.isSwamp", () -> false));
		list.add(new Dynamic.DynamicString("biome.name", () -> "Extreme Hills"));
		list.add(new Dynamic.DynamicNumber("player.temperature", () -> 0.25F));
		list.add(new Dynamic.DynamicBoolean("flaky.value", () -> {
			throw new IllegalStateException("not ready");
		}));
		return list;
	}

	private static ExpressionCache engine() {
		final ExpressionCache cache = new ExpressionCache(ModLog.setLogger("test", LogManager.getLogger("test")));
		cache.add(variables());
		return cache;
	}

	@TestFactory
	public Stream<DynamicTest> everyCaseHasItsAnswer() throws IOException {
		final ExpressionCache cache = engine();
		return cases().stream().map(c -> DynamicTest.dynamicTest(c.toString(), () -> check(cache, c)));
	}

	private static void check(final ExpressionCache cache, final Case c) {
		final Script script = cache.compile(c.script);
		if ("error".equals(c.expected)) {
			assertFalse(script.isCompiled(), "compiled, giving " + (script.isCompiled() ? script.eval().asString() : ""));
			return;
		}
		assertTrue(script.isCompiled(), () -> "didn't compile: " + script.getError());
		final IVariant result = script.eval();
		if ("evalerror".equals(c.expected)) {
			assertNotNull(script.getError(), "evaluated, giving " + result.asString());
			assertFalse(result.asBoolean(), "a failed script reads false");
			assertEquals(0F, result.asNumber(), "a failed script reads 0");
			return;
		}
		assertNull(script.getError(), () -> "failed: " + script.getError());
		if ("true".equals(c.expected) || "false".equals(c.expected)) {
			assertEquals(Boolean.parseBoolean(c.expected), result.asBoolean(), "as a condition, from " + result.asString());
		} else if (c.expected.startsWith("'")) {
			assertEquals(c.expected.substring(1, c.expected.length() - 1), result.asString());
		} else {
			assertEquals(Float.parseFloat(c.expected), result.asNumber(), TOLERANCE, "from " + result.asString());
		}
	}

	@Test
	public void theCasesAreThere() throws IOException {
		final List<Case> cases = cases();
		assertTrue(cases.size() > 150, "cases: " + cases.size());
		// Every kind of answer is covered
		for (final String kind : new String[] { "true", "false", "error", "evalerror" })
			assertTrue(cases.stream().anyMatch(c -> c.expected.equals(kind)), kind);
	}

	@Test
	public void anEmptyScriptIsTrue() {
		// A sound or effect with no conditions always plays
		final ExpressionCache cache = engine();
		assertTrue(cache.check(""));
		assertTrue(cache.compile("").check());
	}

	@Test
	public void randomIsFromZeroToOne() {
		final ExpressionCache cache = engine();
		for (int i = 0; i < 1000; i++) {
			final float r = cache.eval("RANDOM()").asNumber();
			assertTrue(r >= 0F && r < 1F, "RANDOM() gave " + r);
		}
		// A new value each time: a script that keeps it is evaluated again
		boolean differs = false;
		final Script script = cache.compile("RANDOM()");
		final float first = script.eval().asNumber();
		for (int i = 0; i < 100 && !differs; i++)
			differs = script.eval().asNumber() != first;
		assertTrue(differs, "RANDOM() gave the same value every time");
	}

	@Test
	public void aFailedEvaluationIsTriedAgain() {
		// A variable that throws while the world loads: the script answers once it can
		final boolean[] ready = { false };
		final DynamicVariantList list = new DynamicVariantList();
		list.add(new Dynamic.DynamicBoolean("late.value", () -> {
			if (!ready[0])
				throw new IllegalStateException("not ready");
			return true;
		}));
		final ExpressionCache cache = new ExpressionCache(ModLog.setLogger("test", LogManager.getLogger("test")));
		cache.add(list);
		final Script script = cache.compile("late.value");
		assertFalse(script.check());
		ready[0] = true;
		cache.reset();
		assertTrue(script.check());
	}
}
