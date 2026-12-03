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

// Ported from Dynamic Surroundings' 26.x line (lib/scripting/ExecutionContext.java).

package org.orecruncher.lib.scripting;

import com.google.common.base.Preconditions;
import org.orecruncher.lib.scripting.engine.expression.Expression;
import org.orecruncher.lib.scripting.engine.ClassicValues;
import org.orecruncher.lib.scripting.engine.ScriptDialect;
import org.orecruncher.lib.scripting.engine.ScriptEngine;
import org.orecruncher.lib.scripting.engine.ScriptException;
import org.orecruncher.lib.scripting.engine.ScriptHelpers;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Holds a script engine along with its variable sets, and evaluates scripts against it.
 * <p>
 * Configuration ({@link #add(VariableSet)} and {@link #configureScripting(IConfigureScripting)}) is expected to
 * happen from a single thread during setup. Evaluation is safe from multiple threads as far as the engine is
 * concerned; whether it is safe overall depends on the variable sets being thread-safe.
 */
public final class ExecutionContext {

    private final IScriptLog logger;
    private final String contextName;
    private final ScriptEngine engine;
    private final List<VariableSet> variables = new ArrayList<>(8);
    private final Set<String> variableSetNames = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

    // Successfully compiled scripts, keyed by script text
    private final Map<String, Expression> expressions = new ConcurrentHashMap<>(32);
    // Scripts that failed to compile with the current definitions, keyed by script text
    private final Map<String, Expression> failedCompiles = new ConcurrentHashMap<>();
    // Runtime errors, keyed by script text, so a broken script run every tick logs only once (per definition change)
    private final LogThrottle<String> scriptFailures;

    // Incremented whenever definitions change so that compile failures are retried with the new definitions
    private volatile int generation;

    // Why each script that failed to compile with the current definitions did, keyed by script text
    private final Map<String, String> compileProblems = new ConcurrentHashMap<>();
    // The scripts that have failed, compiling or evaluating, in the order they first did, for diagnostics
    private final Set<String> failing = java.util.Collections.synchronizedSet(new java.util.LinkedHashSet<>());

    public ExecutionContext(final String contextName, IScriptLog logger) {
        this(contextName, logger, ScriptDialect.MODERN);
    }

    /**
     * A context reading a dialect: {@link ScriptDialect#CLASSIC} for scripts written for OreLib's older engine, where a
     * blank script is true and any result reads as a condition (a number is true unless 0, text only if it says TRUE)
     */
    public ExecutionContext(final String contextName, IScriptLog logger, ScriptDialect dialect) {
        this.logger = logger;
        this.contextName = contextName;
        this.scriptFailures = LogThrottle.oncePerKey(logger, "script errors", "the script definitions change");
        this.engine = new ScriptEngine(dialect);
        this.logger.info("[%s] Configured", this.contextName);
    }

    /**
     * The language this context reads
     */
    public ScriptDialect dialect() {
        return this.engine.dialect();
    }

    /**
     * Every name scripts can use here, variables' and functions', defined in code, sorted ignoring case
     */
    public Set<String> names() {
        return this.engine.names();
    }

    /**
     * Compiles a script now, if it isn't already, as a config loads, so a broken one is reported then rather than when
     * first used
     *
     * @return why it doesn't compile, or empty if it does
     */
    public Optional<String> compileProblem(final Script script) {
        Preconditions.checkNotNull(script);
        this.getExpression(script);
        return Optional.ofNullable(this.compileProblems.get(script.asString()));
    }

    /**
     * The scripts that have failed, compiling or evaluating, in the order they first did
     */
    public List<String> failingScripts() {
        synchronized (this.failing) {
            return new ArrayList<>(this.failing);
        }
    }

    /**
     * Evaluates a script as text, as the diagnostics show it: a failed one gives why
     */
    public String evalAsString(final Script script) {
        var value = this.eval(script).orElse(null);
        if (this.dialect() == ScriptDialect.CLASSIC)
            return ClassicValues.asString(value);
        return value == null ? "null" : ScriptHelpers.toStringValue(value);
    }

    public void add(final VariableSet varSet) {
        Preconditions.checkNotNull(varSet);
        if (this.variableSetNames.contains(varSet.getSetName()))
            throw new IllegalStateException(String.format("Variable set '%s' already defined!", varSet.getSetName()));

        this.configureScripting(varSet);
        this.variableSetNames.add(varSet.getSetName());
        this.variables.add(varSet);
    }

    public void configureScripting(IConfigureScripting config) {
        config.configure(this.engine);
        this.onDefinitionsChanged();
    }

    /**
     * Defines the config files' constants and one section's functions, in place of what was defined before; scripts
     * compile again with them. Each problem is described to {@code problems}, and what it concerns is left out.
     */
    public void define(ScriptDefinitions definitions, ScriptDefinitions.Section functions, Consumer<String> problems) {
        Preconditions.checkNotNull(definitions);
        definitions.defineIn(this.engine, functions, problems);
        // Compiled scripts hold the definitions they were compiled with. The generation moves first, so a compile
        // begun with the old definitions doesn't put its result in the caches after they are cleared
        this.onDefinitionsChanged();
        this.expressions.clear();
    }

    public String getName() {
        return this.contextName;
    }

    public void tick() {
        this.variables.forEach(VariableSet::tick);
    }

    /**
     * Evaluates the script as a condition. A script that fails, returns null, or returns a value that cannot be
     * converted to a boolean is treated as false (and the problem is logged once).
     * <p>
     * This is the common call, so it evaluates directly to a boolean rather than going through
     * {@link #eval(Script)} and its Optional.
     */
    public boolean check(final Script script) {
        Preconditions.checkNotNull(script);
        Object value;
        try {
            value = this.getExpression(script).eval();
        } catch (final ScriptException e) {
            this.reportScriptError(script, e);
            return false;
        } catch (final Throwable t) {
            this.reportUnexpectedError(script, t);
            return false;
        }

        if (value instanceof Boolean b)
            return b;
        if (this.dialect() == ScriptDialect.CLASSIC)
            return ClassicValues.asBoolean(value);
        var converted = ScriptHelpers.tryToBoolean(value);
        if (converted != null)
            return converted;
        // The exception is only created if the message is logged, so a script failing every tick costs nothing extra
        this.scriptFailures.error(script.asString(), () -> conversionError(value),
                "Script result cannot be converted to a boolean: %s", script.asString());
        return false;
    }

    /**
     * The exception explaining why {@code value} isn't a boolean, for the log.
     */
    private static Throwable conversionError(final Object value) {
        try {
            ScriptHelpers.toBoolean(value);
        } catch (final ScriptException e) {
            return e;
        }
        return new IllegalArgumentException("Cannot convert to a boolean: " + value);
    }

    public Optional<Object> eval(final Script script) {
        Preconditions.checkNotNull(script);
        try {
            var func = this.getExpression(script);
            return Optional.ofNullable(func.eval());
        } catch (final ScriptException e) {
            this.reportScriptError(script, e);
            return Optional.of(e.getMessage());
        } catch (final Throwable t) {
            this.reportUnexpectedError(script, t);
            return Optional.of("ERROR? " + t.getMessage());
        }
    }

    private void reportScriptError(final Script script, final ScriptException e) {
        this.failing.add(script.asString());
        this.scriptFailures.error(script.asString(), e, () -> e.getMessageForLogging(script.asString()));
    }

    private void reportUnexpectedError(final Script script, final Throwable t) {
        this.failing.add(script.asString());
        this.scriptFailures.error(script.asString(), t, "Error executing script: %s", script.asString());
    }

    private void onDefinitionsChanged() {
        this.generation++;
        this.failedCompiles.clear();
        this.compileProblems.clear();
        this.failing.clear();
        this.scriptFailures.reset();
    }

    private Expression getExpression(final Script script) {
        var gen = this.generation;
        var cached = script.getCompiledExpression(this, gen);
        if (cached != null)
            return cached;
        var compiled = this.generateExpression(script.asString(), gen);
        script.setCompiledScript(this, gen, compiled);
        return compiled;
    }

    // Kept only while the definitions it was compiled with are still the current ones
    private void cache(Map<String, Expression> cache, String script, Expression expression, int gen) {
        if (this.generation == gen)
            cache.put(script, expression);
    }

    private Expression generateExpression(final String script, int gen) {
        var cached = this.expressions.get(script);
        if (cached != null)
            return cached;
        cached = this.failedCompiles.get(script);
        if (cached != null)
            return cached;

        // The classic dialect's blank script is true: a sound or effect with no conditions always plays
        if (this.dialect() == ScriptDialect.CLASSIC && script.trim().isEmpty()) {
            Expression always = () -> Boolean.TRUE;
            this.cache(this.expressions, script, always, gen);
            return always;
        }
        try {
            var compiled = this.engine.compile(script);
            this.cache(this.expressions, script, compiled, gen);
            return compiled;
        } catch (final ScriptException e) {
            var msg = e.getMessageForLogging(script);
            this.logger.error(e, "%s", msg);
            var error = e.asExpression();
            this.cache(this.failedCompiles, script, error, gen);
            this.compileProblems.put(script, e.getMessage());
            this.failing.add(script);
            return error;
        } catch (final Throwable t) {
            this.logger.error(t, "Error compiling script: %s", t.getMessage());
            var error = makeErrorFunction(t);
            this.cache(this.failedCompiles, script, error, gen);
            this.compileProblems.put(script, String.valueOf(t.getMessage()));
            this.failing.add(script);
            return error;
        }
    }

    private static Expression makeErrorFunction(Throwable t) {
        var msg = String.valueOf(t.getMessage());
        return () -> msg;
    }
}
