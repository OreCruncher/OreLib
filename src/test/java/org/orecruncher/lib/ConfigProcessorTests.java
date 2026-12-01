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

package org.orecruncher.lib;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * Tests for the optional PATH field a config category class may have, given its category's path.
 */
public class ConfigProcessorTests {

	static class WithPath {
		static String PATH;
	}

	static class WithoutPath {
		static String OTHER;
	}

	static class WithFinalPath {
		static final String PATH = "fixed";
	}

	static class WithInstancePath {
		String PATH;
	}

	@Test
	public void aCategoryWithAPathGetsItsCategory() {
		ConfigProcessor.setCategoryPath(WithPath.class, "sound.footsteps");
		assertEquals("sound.footsteps", WithPath.PATH);
	}

	@Test
	public void aCategoryWithoutOneIsPassedOver() {
		ConfigProcessor.setCategoryPath(WithoutPath.class, "fog");
		assertNull(WithoutPath.OTHER);
	}

	@Test
	public void aPathThatCannotTakeItIsLeftAlone() {
		ConfigProcessor.setCategoryPath(WithFinalPath.class, "rain");
		assertEquals("fixed", WithFinalPath.PATH);
		final WithInstancePath instance = new WithInstancePath();
		ConfigProcessor.setCategoryPath(WithInstancePath.class, "rain");
		assertNull(instance.PATH);
	}
}
