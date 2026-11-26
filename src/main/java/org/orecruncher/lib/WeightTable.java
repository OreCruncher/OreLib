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

import java.util.Random;
import java.util.function.Predicate;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import org.orecruncher.lib.collections.ObjectArray;
import org.orecruncher.lib.random.XorShiftRandom;

/**
 * Classic WeightTable for random weighted selection.
 *
 * @param <T>
 */
public class WeightTable<T> extends ObjectArray<WeightTable.IItem<? extends T>> {

	/**
	 * @deprecated The thread that loaded this class's generator, shared with every thread; use
	 *             XorShiftRandom.current(). Kept for subclasses.
	 */
	@Deprecated
	protected static final Random RANDOM = XorShiftRandom.current();

	protected int totalWeight = 0;

	public static interface IItem<T> {

		int getWeight();

		T getItem();
	}

	public static interface IEntrySource<T> {
		WeightTable.IItem<T> getEntry();

		boolean matches();
	}

	public WeightTable() {
	}

	@SafeVarargs
	public WeightTable(@Nonnull final IEntrySource<? extends T>... src) {
		super(src.length);
		for (int i = 0; i < src.length; i++)
			if (src[i].matches())
				this.add(src[i].getEntry());
	}

	public boolean add(@Nonnull final T e, final int weight) {
		return this.add(new IItem<T>() {
			@Override
			public int getWeight() {
				return weight;
			}

			@Override
			public T getItem() {
				return e;
			}
		});
	}

	@Override
	public boolean add(@Nonnull final WeightTable.IItem<? extends T> entry) {
		this.totalWeight += entry.getWeight();
		return super.add(entry);
	}

	// Removals recount the total, or next() would draw past the entries left (removeAll and retainAll use removeIf)
	@Override
	public boolean remove(@Nonnull final Object o) {
		final boolean result = super.remove(o);
		recountWeight();
		return result;
	}

	@Override
	public boolean removeIf(@Nonnull final Predicate<? super WeightTable.IItem<? extends T>> pred) {
		final boolean result = super.removeIf(pred);
		recountWeight();
		return result;
	}

	@Override
	public void clear() {
		super.clear();
		this.totalWeight = 0;
	}

	private void recountWeight() {
		int total = 0;
		for (int i = 0; i < this.insertionIdx; i++)
			total += ((WeightTable.IItem<?>) this.data[i]).getWeight();
		this.totalWeight = total;
	}

	@SuppressWarnings("unchecked")
	@Nullable
	public T next() {
		if (this.totalWeight <= 0)
			return null;

		// The calling thread's generator: RANDOM is one thread's, and XorShiftRandom isn't thread safe
		int targetWeight = XorShiftRandom.current().nextInt(this.totalWeight);

		WeightTable.IItem<T> selected = null;
		int i = -1;
		do {
			selected = (WeightTable.IItem<T>) this.data[++i];
			targetWeight -= selected.getWeight();
		} while (targetWeight >= 0);

		return selected.getItem();
	}
}
