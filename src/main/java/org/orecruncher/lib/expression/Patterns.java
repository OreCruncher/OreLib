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

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import javax.annotation.Nonnull;

/**
 * MATCH's regular expressions, each compiled once: compiling one on every evaluation cost more than the rest of the
 * script. A script can build its expression from variables, so the cache is bounded; past it, it starts over.
 */
final class Patterns {

	static final int LIMIT = 256;

	private static final Map<String, Pattern> CACHE = new ConcurrentHashMap<>();

	private Patterns() {
	}

	/**
	 * The compiled regular expression
	 *
	 * @throws ExpressionException if it isn't a valid one
	 */
	@Nonnull
	static Pattern of(@Nonnull final String regex) {
		Pattern pattern = CACHE.get(regex);
		if (pattern == null) {
			try {
				pattern = Pattern.compile(regex);
			} catch (final PatternSyntaxException e) {
				throw new ExpressionException("Invalid regular expression '" + regex + "': " + e.getDescription());
			}
			if (CACHE.size() >= LIMIT)
				CACHE.clear();
			CACHE.put(regex, pattern);
		}
		return pattern;
	}

	static int size() {
		return CACHE.size();
	}
}
