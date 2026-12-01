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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import javax.annotation.Nonnull;

import org.apache.commons.lang3.StringUtils;
import org.orecruncher.lib.logging.ModLog;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

/**
 * Compiles and evaluates scripts against a set of dynamic variables, caching each script's compiled form by its text.
 * A caller that evaluates the same script often can keep the {@link Script} {@link #compile(String)} gives it and skip
 * the lookup. Client thread only.
 */
public final class ExpressionCache {

	protected final ModLog logger;
	protected final List<IDynamicVariant> variants = new ArrayList<>();
	// By the script's text: a String caches its hash, so a lookup is a hash probe and, for the same String object
	// handed in again, no comparison of characters (interning each script to look it up by identity cost ten times
	// as much as evaluating it)
	protected final Map<String, Script> cache = new Object2ObjectOpenHashMap<>();
	protected final List<String> naughtyList = new ArrayList<>();

	public ExpressionCache(@Nonnull final ModLog logger) {
		this.logger = logger;
	}

	/**
	 * Adds a DynamicVariantList to the cache. New expressions that are created
	 * using this cache will automatically have these variables added to them. These
	 * variants will be updated when the ExpressionCache gets ticked.
	 *
	 * @param dvl DynamicVariantList to add to the cache
	 */
	public void add(@Nonnull final DynamicVariantList dvl) {
		// Names are looked up ignoring case: a second of the same name would silently stand in for the first
		final Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
		this.variants.forEach(v -> names.add(v.getName()));
		for (final IDynamicVariant v : dvl.getList())
			if (!names.add(v.getName()))
				this.logger.warn("Script variable [%s] is defined more than once; one of them will be used", v.getName());
		this.variants.addAll(dvl.getList());
		Collections.sort(this.variants, (o1, o2) -> {
			return o1.getName().compareTo(o2.getName());
		});
	}

	/**
	 * Returns a list of expressions that have been examined by the ExpressionCache
	 * but failed due to some error. Used for diagnostics because ideally there
	 * should be no failures.
	 *
	 * @return List of expressions that failed to compile or evaluate
	 */
	@Nonnull
	public List<String> getNaughtyList() {
		return this.naughtyList;
	}

	/**
	 * Returns a list of all dynamic variants available to the ExpressionCache. Used
	 * for diagnostic purpose. The list is sorted before returning.
	 *
	 * @return List of dynamic variants registered with the expression cache
	 */
	@Nonnull
	public List<IDynamicVariant> getVariantList() {
		return new ArrayList<>(this.variants);
	}

	/**
	 * Resets the internally cached DynamicVariableList entities.
	 */
	public void reset() {
		this.variants.forEach(IDynamicVariant::reset);
	}

	/**
	 * Compiles a script against the cache's variables, or gives the one compiled before from the same text. A script
	 * that fails to compile gives a {@link Script} that evaluates as an error value, logged and listed on the naughty
	 * list once. An empty script is true.
	 *
	 * @param expression the script
	 * @return the compiled script, to keep and evaluate
	 */
	@Nonnull
	public Script compile(@Nonnull final String expression) {
		Script script = this.cache.get(expression);
		if (script == null) {
			script = build(expression);
			this.cache.put(expression, script);
		}
		return script;
	}

	@Nonnull
	private Script build(@Nonnull final String expression) {
		if (StringUtils.isEmpty(expression))
			return new Script(this, expression, Expression.TRUE, null);
		try {
			final Expression x = new Expression(expression);
			this.variants.forEach(v -> x.addVariable((Variant) v));
			return new Script(this, expression, x.getProgram(), null);
		} catch (final Throwable t) {
			final ErrorValue error = new ErrorValue(t);
			this.naughtyList.add(expression);
			this.logger.warn("Unable to compile [%s]: %s", expression, error.asString());
			return new Script(this, expression, null, error);
		}
	}

	/**
	 * A script that compiled threw while evaluating: the first time, it is logged and listed
	 */
	void evaluationFailed(@Nonnull final Script script, final boolean first) {
		if (first) {
			this.naughtyList.add(script.getExpression());
			this.logger.warn("Unable to evaluate [%s]: %s", script.getExpression(), script.getError());
		}
	}

	/**
	 * The result of a script that failed: carries the error text for diagnostics, and reads as false and 0 wherever
	 * it is used.
	 */
	static final class ErrorValue extends StringValue {

		ErrorValue(@Nonnull final Throwable t) {
			// Some exceptions (an NPE, say) carry no message
			super(t.getMessage() != null ? t.getMessage() : t.toString());
		}

		@Override
		public float asNumber() {
			return 0F;
		}

		@Override
		public boolean asBoolean() {
			return false;
		}
	}

	/**
	 * Evaluates a script. Its compiled form is cached by its text; a caller evaluating one often can keep the
	 * {@link Script} from {@link #compile(String)} instead.
	 *
	 * @return the result, or an error value (false, 0, the message as text) if the script failed
	 */
	@Nonnull
	public IVariant eval(@Nonnull final String script) {
		return compile(script).eval();
	}

	/**
	 * Evaluates a script as a condition.
	 *
	 * @param expression The expression to evaluate
	 * @return true if the expression evaluates true or is empty, false otherwise (and if it failed)
	 */
	public boolean check(@Nonnull final String expression) {
		// If the string is empty return true.
		if (StringUtils.isEmpty(expression))
			return true;
		return compile(expression).check();
	}
}
