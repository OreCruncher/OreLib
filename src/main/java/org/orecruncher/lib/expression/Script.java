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

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * A script compiled by an {@link ExpressionCache}, for a caller to keep and evaluate as often as it likes without the
 * cache looking it up each time (a sound's conditions, say). Evaluating never throws: a script that failed to compile
 * is an error value for good (false, 0, its message as text); one that throws while evaluating gives an error value
 * for that evaluation only and is tried again the next time, as what it reads may only be missing for a moment (the
 * world loading). Either is logged and put on the cache's naughty list once.
 */
public final class Script {

	private final ExpressionCache owner;
	private final String expression;
	// The compiled script, or null if it failed to compile (then error says why)
	@Nullable
	private final LazyVariant program;
	@Nullable
	private IVariant error;

	Script(@Nonnull final ExpressionCache owner, @Nonnull final String expression, @Nullable final LazyVariant program,
			@Nullable final IVariant error) {
		this.owner = owner;
		this.expression = expression;
		this.program = program;
		this.error = error;
	}

	/**
	 * The script's text
	 */
	@Nonnull
	public String getExpression() {
		return this.expression;
	}

	/**
	 * Whether the script compiled
	 */
	public boolean isCompiled() {
		return this.program != null;
	}

	/**
	 * Why the script failed, the first time it did, or null if it never has
	 */
	@Nullable
	public String getError() {
		return this.error == null ? null : this.error.asString();
	}

	/**
	 * Evaluates the script
	 *
	 * @return its result, or an error value (false, 0, the message as text) if it failed
	 */
	@Nonnull
	public IVariant eval() {
		if (this.program == null)
			return this.error;
		try {
			return settled(this.program.eval());
		} catch (final Throwable t) {
			// Compiles, but couldn't be evaluated this time; the first failure is logged
			final boolean first = this.error == null;
			if (first)
				this.error = new ExpressionCache.ErrorValue(t);
			this.owner.evaluationFailed(this, first);
			return this.error;
		}
	}

	/**
	 * A live variable's value, read now: a script that is only a variable gives the variable itself, which reads its
	 * value in each accessor, after this script's evaluation had returned; one that threw while the world loaded then
	 * threw at the caller rather than giving the error value
	 */
	@Nonnull
	private static IVariant settled(@Nonnull final IVariant result) {
		if (!(result instanceof IDynamicVariant))
			return result;
		if (result instanceof BooleanValue)
			return result.asBoolean() ? Expression.TRUE : Expression.FALSE;
		if (result instanceof NumberValue)
			return new NumberValue(result.asNumber());
		return new StringValue(result.asString());
	}

	/**
	 * Evaluates the script as a condition: an empty script is true, a failed one false
	 */
	public boolean check() {
		return eval().asBoolean();
	}

	@Override
	@Nonnull
	public String toString() {
		return this.expression;
	}
}
