// SPDX-License-Identifier: MIT
// Copyright (c) OreCruncher - https://github.com/OreCruncher/OreLib

package org.orecruncher.lib.expression;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * The older engine's tokenizer with whitespace String.trim leaves (an em space, U+2003): at the end of a script it
 * read past the last character (StringIndexOutOfBoundsException)
 */
public class TokenizerTests {

	private static List<String> tokens(final String script) {
		final Tokenizer tokenizer = new Tokenizer(script, new HashSet<>(Arrays.asList("+", "==")));
		final List<String> tokens = new ArrayList<>();
		while (tokenizer.hasNext())
			tokens.add(tokenizer.next());
		return tokens;
	}

	@Test
	public void unicodeWhitespaceAtEitherEndIsLeftOut() {
		assertEquals(Arrays.asList("a", "+", "b"), tokens("a + b "));
		assertEquals(Arrays.asList("a", "+", "b"), tokens(" 　a + b 　 "));
		assertEquals(Arrays.asList("a", "==", "1"), tokens("a == 1"));
	}

	@Test
	public void onlyWhitespaceHasNoTokens() {
		assertEquals(new ArrayList<String>(), tokens("  　"));
	}
}
