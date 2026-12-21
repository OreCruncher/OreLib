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

    // What was compiled with the current definitions, replaced whole when they change (see Compiled)
    private volatile Compiled compiled = new Compiled(0);
    // Runtime errors, keyed by script text, so a broken script run every tick logs only once (per definition change)
    private final LogThrottle<String> scriptFailures;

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
        var compiled = this.compiled;
        this.getExpression(script, compiled);
        return Optional.ofNullable(compiled.problems.get(script.asString()));
    }

    /**
     * The scripts that have failed, compiling or evaluating, in the order they first did
     */
    public List<String> failingScripts() {
        var failing = this.compiled.failing;
        synchronized (failing) {
            return new ArrayList<>(failing);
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
        // Compiled scripts hold the definitions they were compiled with: new caches, after the definitions are in
        this.onDefinitionsChanged();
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
            value = this.getExpression(script, this.compiled).eval();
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
            var func = this.getExpression(script, this.compiled);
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
        this.compiled.failing.add(script.asString());
        this.scriptFailures.error(script.asString(), e, () -> e.getMessageForLogging(script.asString()));
    }

    private void reportUnexpectedError(final Script script, final Throwable t) {
        this.compiled.failing.add(script.asString());
        this.scriptFailures.error(script.asString(), t, "Error executing script: %s", script.asString());
    }

    private void onDefinitionsChanged() {
        // After the engine has the new definitions: a compile that takes these caches sees them
        this.compiled = new Compiled(this.compiled.generation + 1);
        this.scriptFailures.reset();
    }

    private Expression getExpression(final Script script, final Compiled compiled) {
        var cached = script.getCompiledExpression(this, compiled.generation);
        if (cached != null)
            return cached;
        var expression = this.generateExpression(script.asString(), compiled);
        script.setCompiledScript(this, compiled.generation, expression);
        return expression;
    }

    private Expression generateExpression(final String script, final Compiled compiled) {
        var cached = compiled.expressions.get(script);
        if (cached != null)
            return cached;
        cached = compiled.failed.get(script);
        if (cached != null)
            return cached;

        // The classic dialect's blank script is true: a sound or effect with no conditions always plays
        if (this.dialect() == ScriptDialect.CLASSIC && script.trim().isEmpty()) {
            Expression always = () -> Boolean.TRUE;
            compiled.expressions.put(script, always);
            return always;
        }
        try {
            var expression = this.engine.compile(script);
            compiled.expressions.put(script, expression);
            return expression;
        } catch (final ScriptException e) {
            var msg = e.getMessageForLogging(script);
            this.logger.error(e, "%s", msg);
            var error = e.asExpression();
            compiled.failed(script, error, e.getMessage());
            return error;
        } catch (final Throwable t) {
            this.logger.error(t, "Error compiling script: %s", t.getMessage());
            var error = makeErrorFunction(t);
            compiled.failed(script, error, String.valueOf(t.getMessage()));
            return error;
        }
    }

    /**
     * The scripts compiled with one set of definitions, and what failed with them. A change of definitions puts new
     * ones in place, in one write, once the engine has them; a compile works with the ones it took as it began and
     * keeps its result there. One begun before a change (with the old definitions, or a mix if the change came
     * partway) so leaves its result, and its problem, in caches no longer used. Clearing shared caches instead, a
     * compile that had checked the definitions were current could still store an old result after the clearing, kept
     * from then on.
     */
    private static final class Compiled {
        // Moved on each change, for the compiled expression each Script keeps
        final int generation;
        // Successfully compiled scripts, keyed by script text
        final Map<String, Expression> expressions = new ConcurrentHashMap<>(32);
        // Scripts that failed to compile, keyed by script text
        final Map<String, Expression> failed = new ConcurrentHashMap<>();
        // Why each script that failed to compile did, keyed by script text
        final Map<String, String> problems = new ConcurrentHashMap<>();
        // The scripts that have failed, compiling or evaluating, in the order they first did, for diagnostics
        final Set<String> failing = java.util.Collections.synchronizedSet(new java.util.LinkedHashSet<>());

        Compiled(final int generation) {
            this.generation = generation;
        }

        void failed(final String script, final Expression error, final String problem) {
            this.failed.put(script, error);
            this.problems.put(script, problem);
            this.failing.add(script);
        }
    }

    private static Expression makeErrorFunction(Throwable t) {
        var msg = String.valueOf(t.getMessage());
        return () -> msg;
    }
}
