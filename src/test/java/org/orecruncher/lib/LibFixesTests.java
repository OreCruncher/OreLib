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
}
