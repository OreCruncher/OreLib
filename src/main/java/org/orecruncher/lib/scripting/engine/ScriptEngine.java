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

// Ported from Dynamic Surroundings' 26.x line (lib/scripting/engine/ScriptEngine.java).

package org.orecruncher.lib.scripting.engine;

import com.google.common.base.Preconditions;
import javax.annotation.Nonnull;
import org.orecruncher.lib.scripting.*;
import org.orecruncher.lib.scripting.engine.expression.Expression;

import java.util.LinkedHashSet;
import java.util.Set;

public final class ScriptEngine implements IConfigureDefinition {

    final Environment environment;
    final Compiler compiler;

    public ScriptEngine() {
        this(ScriptDialect.MODERN);
    }

    /**
     * An engine reading a dialect: {@link ScriptDialect#CLASSIC} for scripts written for OreLib's older engine
     */
    public ScriptEngine(@Nonnull ScriptDialect dialect) {
        Preconditions.checkNotNull(dialect);
        this.environment = new Environment(dialect);
        this.compiler = new Compiler(this.environment);
        LibraryFunctions.configure(this);
        MathFunctions.configure(this);
        if (dialect == ScriptDialect.CLASSIC)
            ClassicFunctions.configure(this);
    }

    /**
     * Every name defined in code, variables' and functions', sorted ignoring case (not the config files' def. names)
     */
    public Set<String> names() {
        var names = new java.util.TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
        names.addAll(this.environment.variables.keySet());
        names.addAll(this.environment.functions.keySet());
        return names;
    }

    /**
     * The language this engine reads
     */
    public ScriptDialect dialect() {
        return this.environment.dialect();
    }

    private ScriptEngine(Environment environment) {
        this.environment = environment;
        this.compiler = new Compiler(environment);
    }

    /**
     * Compiles the script into a syntax tree that can be used for evaluation. Expression instances should be cached
     * for performance.
     * @param script The script compile
     * @return An expression tree use to execute the script logic and obtain a value
     */
    public Expression compile(String script) {
        Preconditions.checkNotNull(script);
        return this.compiler.compile(script);
    }

    @Override
    public void defineVariable(@Nonnull String name, @Nonnull IScriptVariable delegate) {
        Preconditions.checkNotNull(name);
        Preconditions.checkNotNull(delegate);
        this.environment.defineVariable(name, delegate);
    }

    @Override
    public void defineFunction(@Nonnull ScriptFunction function) {
        Preconditions.checkNotNull(function);
        this.environment.defineFunction(function);
    }

    /**
     * An engine with this one's built-in names and no config definitions ({@code def.} names), to define a new set in
     * and compile them with; {@link #adopt} then hands them to this engine all at once. Nothing may be defined in code
     * on this engine while one is in use.
     */
    public ScriptEngine staged() {
        return new ScriptEngine(this.environment.staged());
    }

    /**
     * Replaces this engine's config definitions with a staged engine's, in one step
     */
    public void adopt(ScriptEngine staged) {
        Preconditions.checkNotNull(staged);
        this.environment.adopt(staged.environment);
    }

    /**
     * Adds a config definition of a constant or other variable; its name starts with {@code def.}
     */
    public void define(@Nonnull String name, @Nonnull IScriptVariable variable) {
        Preconditions.checkNotNull(name);
        Preconditions.checkNotNull(variable);
        this.environment.define(name, variable);
    }

    /**
     * Adds a config definition of a function; its name starts with {@code def.}
     */
    public void define(@Nonnull ScriptFunction function) {
        Preconditions.checkNotNull(function);
        this.environment.define(function);
    }

    /**
     * The config definition names ({@code def.}...) a script uses, in the order it uses them first
     *
     * @throws ScriptException if the script can't be read
     */
    public static Set<String> definitionsUsed(String script) {
        return definitionsUsed(script, ScriptDialect.MODERN);
    }

    /**
     * The config definition names ({@code def.}...) a script in this dialect uses, in the order it uses them first:
     * read as the modern dialect, a classic script's {@code =} and {@code %} were errors, and its function was left out
     *
     * @throws ScriptException if the script can't be read
     */
    public static Set<String> definitionsUsed(String script, ScriptDialect dialect) {
        var names = new LinkedHashSet<String>();
        for (var token : new Lexer(script, dialect).getTokens())
            if (token.type() == TokenType.IDENTIFIER && Environment.isDefName(token.lexeme()))
                names.add(token.lexeme());
        return names;
    }

}
