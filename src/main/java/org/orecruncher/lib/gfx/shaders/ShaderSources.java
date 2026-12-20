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


package org.orecruncher.lib.gfx.shaders;

import java.util.regex.Pattern;

import javax.annotation.Nonnull;

/**
 * What a shader's source text declares, read without the driver
 */
final class ShaderSources {

	private static final Pattern COMMENTS = Pattern.compile("//[^\\n]*|/\\*.*?\\*/", Pattern.DOTALL);

	private ShaderSources() {
	}

	/**
	 * Whether the source declares a uniform of this name ({@code uniform vec3 A, B;}, {@code uniform vec4 C[4];}),
	 * outside comments. The driver may leave out a declared uniform that is never used; one not declared is a mistake.
	 */
	static boolean declaresUniform(@Nonnull final String source, @Nonnull final String name) {
		final String code = COMMENTS.matcher(source).replaceAll(" ");
		final Pattern declaration = Pattern
				.compile("\\buniform\\b[^;]*?(?<![\\w.])" + Pattern.quote(name) + "(?!\\w)[^;]*;");
		return declaration.matcher(code).find();
	}
}
