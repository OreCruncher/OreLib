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


package org.orecruncher.lib.gui.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Tests for a slider row's values: what it shows is what it saves, and a saved value with more places than it shows
 * isn't a change
 */
public class SliderValuesTests {

	@Test
	public void theTextIsTheValueSaved() {
		// Forge's slider cut 16.58 off to "16" while the row saved 17
		assertEquals("17", SliderValues.text(16.58, 0));
		assertEquals(17.0, SliderValues.round(16.58, 0));
		assertEquals("0.01", SliderValues.text(0.00658, 2));
		assertEquals(0.01, SliderValues.round(0.00658, 2));
		assertEquals("7.0", SliderValues.text(6.98, 1));
		assertEquals("0.60", SliderValues.text(0.6, 2));
	}

	@Test
	public void aFloatAtDoublePrecisionIsNoChange() {
		assertTrue(SliderValues.same(0.6, 0.6000000238418579, 2));
		assertTrue(SliderValues.same(0.3, 0.30000001192092896, 2));
		assertTrue(SliderValues.same(0.333, 0.33, 2), "a hand-written 0.333 stays until moved");
		assertFalse(SliderValues.same(0.6, 0.61, 2));
	}

	@Test
	public void aDragNearTheDefaultIsTheDefault() {
		// A drag never lands on 7.0 exactly
		assertTrue(SliderValues.same(7.0123, 7.0, 1));
		assertFalse(SliderValues.same(7.06, 7.0, 1));
	}
}
