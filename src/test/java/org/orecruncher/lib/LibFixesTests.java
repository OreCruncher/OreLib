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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.orecruncher.lib.collections.EmptyList;
import org.orecruncher.lib.collections.EmptySet;
import org.orecruncher.lib.random.XorShiftRandom;

public class LibFixesTests {

	@Test
	public void daySeedChangesOncePerDay() {
		final long day = Instant.now().toEpochMilli() / 86_400_000L;
		assertEquals(day * 311, TimeUtils.getGMTDaySeedBase());
	}

	@Test
	public void emptyListFollowsTheListContract() {
		final List<String> empty = EmptyList.empty();
		assertEquals(new ArrayList<String>(), empty);
		assertEquals(empty, new ArrayList<String>());
		assertEquals(Collections.emptyList().hashCode(), empty.hashCode());
		assertArrayEquals(new String[0], empty.toArray(new String[0]));
		assertTrue(empty.containsAll(Collections.emptyList()));
		assertTrue(!empty.listIterator().hasNext());
	}

	@Test
	public void emptySetFollowsTheSetContract() {
		final EmptySet<String> empty = EmptySet.empty();
		assertEquals(new HashSet<String>(), empty);
		assertEquals(empty, new HashSet<String>());
		assertEquals(0, empty.hashCode());
		assertArrayEquals(new String[0], empty.toArray(new String[0]));
	}

	@Test
	public void weightTableDrawsOnlyWhatIsLeft() {
		final WeightTable<String> table = new WeightTable<>();
		table.add("a", 10);
		table.add("b", 1000);
		table.removeIf(entry -> "b".equals(entry.getItem()));
		for (int i = 0; i < 1000; i++)
			assertEquals("a", table.next());
		table.clear();
		assertNull(table.next());
	}

	@Test
	public void weightTableFromNoSourcesTakesEntries() {
		final WeightTable<String> table = new WeightTable<>(new WeightTable.IEntrySource[0]);
		table.add("a", 1);
		assertEquals("a", table.next());
	}

	@Test
	public void nextBytesFillsEveryByte() {
		final byte[] bytes = new byte[8 * 1000];
		new XorShiftRandom(42).nextBytes(bytes);
		// Bytes 4-7 of each 8 were all 0x00 or all 0xFF (sign extension); count values seen at those positions
		final boolean[] seen = new boolean[256];
		for (int i = 4; i < bytes.length; i += 8)
			seen[bytes[i] & 0xFF] = true;
		int distinct = 0;
		for (final boolean b : seen)
			if (b)
				distinct++;
		assertTrue(distinct > 200, "only " + distinct + " distinct values in byte 4 of each 8");
	}

	@Test
	public void intsAndFloatsTakeTheGeneratorsHighBits() {
		// xoroshiro128+'s low bits are its weakest; ints, floats and next(bits) took the low 32
		final XorShiftRandom random = new XorShiftRandom(42);
		final XorShiftRandom stream = new XorShiftRandom(42);
		for (int i = 0; i < 100; i++) {
			assertEquals((int) (stream.nextLong() >>> 32), random.nextInt());
			assertEquals((stream.nextLong() >>> 40) * 0x1.0p-24f, random.nextFloat());
			assertEquals(stream.nextLong() < 0, random.nextBoolean());
		}
	}

	@Test
	public void gaussiansUseAnExactLog() {
		// MathStuff.log's approximation skewed the tails by up to 2%; replays the polar method with Math.log
		final XorShiftRandom random = new XorShiftRandom(7);
		final XorShiftRandom stream = new XorShiftRandom(7);
		for (int i = 0; i < 100; i++) {
			double v1, v2, s;
			do {
				v1 = 2 * stream.nextDouble() - 1;
				v2 = 2 * stream.nextDouble() - 1;
				s = v1 * v1 + v2 * v2;
			} while (s >= 1 || s == 0);
			final double multiplier = Math.sqrt(-2 * Math.log(s) / s);
			assertEquals(v1 * multiplier, random.nextGaussian());
			assertEquals(v2 * multiplier, random.nextGaussian());
		}
	}

	public static final class Shield {
		static int calls;

		static Boolean shouldRain(final int x) {
			calls++;
			if (x < 0)
				throw new IllegalStateException("a mod's method failing");
			return x == 0 ? null : x > 1;
		}
	}

	@Test
	public void aReflectedMethodThatThrowsGivesTheFallback() {
		final ReflectedMethod<Boolean> shouldRain = new ReflectedMethod<>(Shield.class, "shouldRain", null, int.class);
		assertTrue(shouldRain.isAvailable());
		assertEquals(Boolean.TRUE, shouldRain.invokeOr(Boolean.FALSE, null, 2));
		assertEquals(Boolean.FALSE, shouldRain.invokeOr(Boolean.TRUE, null, 1));
		// A throw or a null: the fallback, not a null for the caller to unbox
		assertEquals(Boolean.TRUE, shouldRain.invokeOr(Boolean.TRUE, null, -1));
		assertEquals(Boolean.TRUE, shouldRain.invokeOr(Boolean.TRUE, null, -1));
		assertEquals(Boolean.TRUE, shouldRain.invokeOr(Boolean.TRUE, null, 0));
		assertNull(shouldRain.invoke(null, -1));
	}

	@Test
	public void aReflectedMethodNotThereGivesTheFallback() {
		final ReflectedMethod<Boolean> missing = new ReflectedMethod<>("no.such.Mod", "shouldRain", null, int.class);
		assertTrue(!missing.isAvailable());
		assertEquals(Boolean.TRUE, missing.invokeOr(Boolean.TRUE, null, 1));
		assertNull(missing.invoke(null, 1));
	}

	@Test
	public void theSharedColorsCantBeChanged() {
		// add, blend and the three-factor scale changed Color.RED for every caller after
		assertThrows(UnsupportedOperationException.class, () -> Color.RED.add(Color.BLUE));
		assertThrows(UnsupportedOperationException.class, () -> Color.RED.add(0.1F, 0.1F, 0.1F));
		assertThrows(UnsupportedOperationException.class, () -> Color.RED.blend(Color.BLUE, 0.5F));
		assertThrows(UnsupportedOperationException.class, () -> Color.RED.scale(0.5F, 0.5F, 0.5F));
		assertThrows(UnsupportedOperationException.class, () -> Color.RED.mix(Color.BLUE));
		assertEquals(new Color(255, 0, 0), Color.RED);
		// A copy changes as before
		assertEquals(new Color(255, 0, 255), new Color(Color.RED).add(Color.BLUE));
	}

	@Test
	public void aStrayPercentInATranslationIsNoThrow() {
		final Translations translations = new Translations();
		translations.put("test.stray", "100% sure");
		translations.put("test.count", "%d left");
		assertEquals("Format error: 100% sure", translations.format("test.stray"));
		assertEquals("3 left", translations.format("test.count", 3));
		assertEquals("test.missing", translations.format("test.missing"));
	}
}
