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

import java.util.Locale;

/**
 * A slider row's value as it is shown and saved: rounded to the option's decimal places. Forge's slider cut the text
 * off at its precision while the row saved the value rounded, so half its positions saved one step above what showed.
 */
final class SliderValues {

	private SliderValues() {
	}

	/**
	 * The value to its decimal places, as shown and saved
	 */
	static double round(final double value, final int decimals) {
		final double scale = Math.pow(10, decimals);
		return Math.round(value * scale) / scale;
	}

	/**
	 * The text the slider shows for a value
	 */
	static String text(final double value, final int decimals) {
		return String.format(Locale.ROOT, "%." + decimals + "f", round(value, decimals));
	}

	/**
	 * Whether two values are the same once rounded: a saved value with more places than the slider shows (a float
	 * written out at double precision, 0.30000001192092896, or 0.333 written by hand) isn't changed until moved
	 */
	static boolean same(final double a, final double b, final int decimals) {
		return round(a, decimals) == round(b, decimals);
	}
}
