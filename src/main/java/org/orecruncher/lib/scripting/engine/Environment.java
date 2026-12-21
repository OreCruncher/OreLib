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

// Ported from Dynamic Surroundings' 26.x line (lib/scripting/engine/Environment.java).

package org.orecruncher.lib.scripting.engine;

import org.orecruncher.lib.scripting.ScriptFunction;
import org.orecruncher.lib.scripting.IScriptVariable;

import java.util.*;
import java.util.concurrent.ConcurrentSkipListMap;

/**
 * The names scripts can use. Two layers: the built-in one, defined in code once and never changed (a name defined
 * twice is an error), and the one for definitions from config files ({@code def.} names, see
 * {@link org.orecruncher.lib.scripting.ScriptDefinitions}), replaced as a whole on each reload. Every config
 * definition is named under {@link #DEF_PREFIX} and no built-in one may be, so they can never clash.
 */
public final class Environment {

    /**
     * The start of every name defined in a config file, and of none defined in code
     */
    public static final String DEF_PREFIX = "def.";

    final Map<String, ScriptFunction> functions;
    final Map<String, ScriptVariable> variables;

    // The config files' definitions. A reload fills a staged environment's (see staged()) and hands them over whole
    // with one write (adopt), so a script compiling on another thread meanwhile sees the old set or the new, never
    // part of one
    private volatile ConfigLayer defined = ConfigLayer.empty();

    // The language scripts are read in
    final ScriptDialect dialect;

    Environment() {
        this(ScriptDialect.MODERN);
    }

    Environment(ScriptDialect dialect) {
        this.dialect = dialect;
        this.functions = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        this.variables = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    }

    private Environment(Environment builtIn) {
        // Shared, and only read: the built-in names are all defined before any config definitions are made
        this.dialect = builtIn.dialect;
        this.functions = builtIn.functions;
        this.variables = builtIn.variables;
    }

    /**
     * The language scripts are read in
     */
    public ScriptDialect dialect() {
        return this.dialect;
    }

    /**
     * Whether a name is a variable's, defined in code or by the config files
     */
    boolean isVariable(Token token) {
        return this.variables.containsKey(token.lexeme()) || this.defined.variables().containsKey(token.lexeme());
    }

    /**
     * An environment with the same built-in names and no config definitions, for a reload to define them in before
     * {@link #adopt} hands them over
     */
    Environment staged() {
        return new Environment(this);
    }

    /**
     * Takes a staged environment's config definitions in place of this one's, all at once
     */
    void adopt(Environment staged) {
        this.defined = staged.defined;
    }

    boolean isFunction(Token token) {
        return this.functions.containsKey(token.lexeme()) || this.defined.functions().containsKey(token.lexeme());
    }

    public ScriptFunction getFunction(Token token) {
        var function = this.functions.get(token.lexeme());
        if (function == null)
            function = this.defined.functions().get(token.lexeme());
        if (function != null)
            return function;
        ScriptException.throwException(token, String.format("Unable to locate function '%s'%s", token.lexeme(),
                this.functionHint(token.lexeme())));
        return null;
    }

    public IScriptVariable getVariable(Token token) {
        var variableHandler = this.variables.get(token.lexeme());
        if (variableHandler == null)
            variableHandler = this.defined.variables().get(token.lexeme());
        if (variableHandler != null)
            return variableHandler.handler;
        ScriptException.throwException(token, String.format("Unable to locate variable '%s'%s", token.lexeme(),
                this.variableHint(token.lexeme())));
        return null;
    }

    /**
     * " (did you mean 'x'?)" for the known name nearest a misspelled one, or nothing if none is close
     */
    String suggestion(String name) {
        return NameSuggestions.suggestion(name, this.allNames());
    }

    /**
     * What to add to "Unable to locate variable 'x'": that it is a function, where it is one (a property named without
     * its parentheses was "did you mean 'x'?", itself), else the nearest known name
     */
    String variableHint(String name) {
        if (this.functions.containsKey(name) || this.defined.functions().containsKey(name))
            return String.format(": it is a function, called as '%s()'", name);
        return this.suggestion(name);
    }

    /**
     * What to add to "Unable to locate function 'x'": that it is a variable, where it is one, else the nearest known
     * name
     */
    String functionHint(String name) {
        if (this.variables.containsKey(name) || this.defined.variables().containsKey(name))
            return ": it is a variable, used without '()'";
        return this.suggestion(name);
    }

    /**
     * Every name known: variables' and functions', defined in code and by the config files, for suggesting one
     */
    private java.util.List<String> allNames() {
        var names = new java.util.ArrayList<String>(this.variables.keySet());
        names.addAll(this.functions.keySet());
        names.addAll(this.defined.variables().keySet());
        names.addAll(this.defined.functions().keySet());
        return names;
    }

    void defineFunction(ScriptFunction function) {
        var name = function.name();
        checkBuiltInName(name, "function");
        if (this.functions.containsKey(name))
            ScriptException.throwException(String.format("Function already defined for name '%s'", name));
        if (this.variables.containsKey(name))
            ScriptException.throwException(String.format("A variable has been previously defined with the name '%s'", name));
        this.functions.put(name, function);
    }

    void defineVariable(String name, IScriptVariable handler) {
        checkBuiltInName(name, "variable");
        if (this.variables.containsKey(name))
            ScriptException.throwException(String.format("Variable already defined for name '%s'", name));
        if (this.functions.containsKey(name))
            ScriptException.throwException(String.format("A function has been previously defined with the name '%s'", name));
        this.variables.put(name, ScriptVariable.from(name, handler));
    }

    private static void checkBuiltInName(String name, String what) {
        if (Definitions.KEYWORDS.containsKey(name))
            ScriptException.throwException(String.format("Cannot use a keyword to name a %s '%s'", what, name));
        if (isDefName(name))
            ScriptException.throwException(String.format("'%s' is kept for config definitions: a %s defined in code can't start with it",
                    DEF_PREFIX, what));
    }

    /**
     * Whether a name is one of the config files' ({@code def.}...)
     */
    public static boolean isDefName(String name) {
        return name.regionMatches(true, 0, DEF_PREFIX, 0, DEF_PREFIX.length());
    }

    /**
     * Adds a config definition of a function, replacing any of the name
     */
    void define(ScriptFunction function) {
        var name = function.name();
        checkDefName(name);
        this.defined.variables().remove(name);
        this.defined.functions().put(name, function);
    }

    /**
     * Adds a config definition of a variable, replacing any of the name
     */
    void define(String name, IScriptVariable handler) {
        checkDefName(name);
        this.defined.functions().remove(name);
        this.defined.variables().put(name, ScriptVariable.from(name, handler));
    }

    private static void checkDefName(String name) {
        if (!isDefName(name))
            ScriptException.throwException(String.format("A config definition's name must start with '%s': '%s'", DEF_PREFIX, name));
    }

    // Concurrent: a staged set is filled on the reload's thread, and an adopted one read on any
    private static final class ConfigLayer {
        private final Map<String, ScriptFunction> functions;
        private final Map<String, ScriptVariable> variables;

        private ConfigLayer(Map<String, ScriptFunction> functions, Map<String, ScriptVariable> variables) {
            this.functions = functions;
            this.variables = variables;
        }

        public Map<String, ScriptFunction> functions() {
            return this.functions;
        }

        public Map<String, ScriptVariable> variables() {
            return this.variables;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o)
                return true;
            if (o == null || o.getClass() != this.getClass())
                return false;
            var other = (ConfigLayer) o;
            return java.util.Objects.equals(this.functions, other.functions) && java.util.Objects.equals(this.variables, other.variables);
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(this.functions, this.variables);
        }

        @Override
        public String toString() {
            return "ConfigLayer[" + "functions=" + this.functions + ", " + "variables=" + this.variables + "]";
        }

        static ConfigLayer empty() {
            return new ConfigLayer(new ConcurrentSkipListMap<>(String.CASE_INSENSITIVE_ORDER),
                    new ConcurrentSkipListMap<>(String.CASE_INSENSITIVE_ORDER));
        }
    }

    static final class ScriptVariable {
        private final String name;
        private final IScriptVariable handler;

        ScriptVariable(String name, IScriptVariable handler) {
            this.name = name;
            this.handler = handler;
        }

        public String name() {
            return this.name;
        }

        public IScriptVariable handler() {
            return this.handler;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o)
                return true;
            if (o == null || o.getClass() != this.getClass())
                return false;
            var other = (ScriptVariable) o;
            return java.util.Objects.equals(this.name, other.name) && java.util.Objects.equals(this.handler, other.handler);
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(this.name, this.handler);
        }

        @Override
        public String toString() {
            return "ScriptVariable[" + "name=" + this.name + ", " + "handler=" + this.handler + "]";
        }

        public static ScriptVariable from(String name, IScriptVariable handler) {
            return new ScriptVariable(name, handler);
        }
    }
}
