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
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.util.Map;

import org.junit.jupiter.api.Test;

/**
 * RLCraft's RLMixins (its "Chat Bubble Config (DSurroundings)" mixin, which is required) shadows
 * {@code private Map<String, String> lookup} in this class and assigns it. Renamed, retyped, made static or final, the
 * mixin fails to apply and RLCraft crashes at load. Read by reflection, without initializing the class.
 */
public class TranslationsContractTests {

	@Test
	public void lookupKeepsItsNameAndShape() throws NoSuchFieldException {
		final Field lookup = Translations.class.getDeclaredField("lookup");
		assertEquals(Map.class, lookup.getType(), "RLMixins shadows a Map");
		assertEquals("java.util.Map<java.lang.String, java.lang.String>", ((ParameterizedType) lookup.getGenericType()).getTypeName());
		assertFalse(Modifier.isStatic(lookup.getModifiers()), "an instance field, as the shadow is");
		assertFalse(Modifier.isFinal(lookup.getModifiers()), "RLMixins assigns it");
	}
}
