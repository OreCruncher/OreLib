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

// Ported from Dynamic Surroundings' 26.x line (lib/scripting/ConstantVariable.java).

package org.orecruncher.lib.scripting;

import com.google.common.base.Preconditions;
import javax.annotation.Nonnull;

public final class ConstantVariable<T> implements IScriptVariable {
    private final T value;

    public ConstantVariable(T value) {
        this.value = value;
    }

    public T value() {
        return this.value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || o.getClass() != this.getClass())
            return false;
        var other = (ConstantVariable<?>) o;
        return java.util.Objects.equals(this.value, other.value);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(this.value);
    }

    @Override
    public Object getValue() {
        return this.value;
    }

    @Override
    public @Nonnull String toString() {
        return String.format("Constant %s", this.value.toString());
    }

    public static <T> ConstantVariable<T> of(T value) {
        Preconditions.checkNotNull(value);
        return new ConstantVariable<>(value);
    }

    public static final ConstantVariable<Boolean> TRUE = of(Boolean.TRUE);
    public static final ConstantVariable<Boolean> FALSE = of(Boolean.FALSE);
}