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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Tests for telling a uniform the driver left out (declared, unused) from a name the shaders don't have
 */
public class ShaderSourcesTests {

	private static final String SOURCE = String.join("\n",
			"#version 120",
			"uniform sampler2D Sampler0;",
			"uniform vec2 ScreenSize, Offset;",
			"uniform  vec4 Lights[4];",
			"uniform float",
			"    Fade;",
			"// uniform float Commented;",
			"/* uniform float Blocked; */",
			"varying vec2 texCoord;",
			"float FadeOut = 0.0;",
			"void main() { gl_FragColor = texture2D(Sampler0, texCoord); }");

	@Test
	public void aDeclaredUniformIsKnown() {
		assertTrue(ShaderSources.declaresUniform(SOURCE, "Sampler0"));
		assertTrue(ShaderSources.declaresUniform(SOURCE, "ScreenSize"));
		assertTrue(ShaderSources.declaresUniform(SOURCE, "Offset"), "the second of a list");
		assertTrue(ShaderSources.declaresUniform(SOURCE, "Lights"), "an array");
		assertTrue(ShaderSources.declaresUniform(SOURCE, "Fade"), "over two lines");
	}

	@Test
	public void aNameNotDeclaredIsAMistake() {
		assertFalse(ShaderSources.declaresUniform(SOURCE, "Sampler"), "part of a name");
		assertFalse(ShaderSources.declaresUniform(SOURCE, "texCoord"), "a varying");
		assertFalse(ShaderSources.declaresUniform(SOURCE, "FadeOut"), "a global");
		assertFalse(ShaderSources.declaresUniform(SOURCE, "Commented"));
		assertFalse(ShaderSources.declaresUniform(SOURCE, "Blocked"));
		assertFalse(ShaderSources.declaresUniform(SOURCE, "Offsets"));
	}
}
