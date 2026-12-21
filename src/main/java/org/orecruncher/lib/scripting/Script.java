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

// Ported from Dynamic Surroundings' 26.x line (lib/scripting/Script.java).

package org.orecruncher.lib.scripting;

import com.google.common.base.Preconditions;
import javax.annotation.Nullable;
import org.orecruncher.lib.scripting.engine.expression.Expression;

public class Script {

    /**
     * Default script that always returns true.
     */
    public static final Script TRUE = new Script("true");

    private final String script;

    // Compiled expressions resolve variables and functions against a specific ExecutionContext, so the cache
    // records which context (and which version of its definitions) produced it. Held in a single immutable
    // record so readers on other threads always see a consistent triple.
    private volatile CompiledState compiledState;

    public Script(String script) {
        Preconditions.checkNotNull(script);
        this.script = script;
    }

    /**
     * Retrieves the result of a previous compilation if it was produced by the given context at the given
     * definition generation.
     * @param owner      Context performing the evaluation
     * @param generation Current definition generation of that context
     * @return Compiled script, or null if there is none for this context and generation.
     */
    @Nullable Expression getCompiledExpression(Object owner, int generation) {
        var state = this.compiledState;
        if (state != null && state.owner == owner && state.generation == generation)
            return state.expression;
        return null;
    }

    /**
     * Sets the state of the script with the result of a compilation.
     * @param owner      Context that compiled the script
     * @param generation Definition generation of that context at compile time
     * @param compiled   Compiled script to cache, or null to clear
     */
    void setCompiledScript(Object owner, int generation, @Nullable Expression compiled) {
        this.compiledState = compiled == null ? null : new CompiledState(owner, generation, compiled);
    }

    /**
     * Obtains the string version of the script for compilation
     * @return The script to be compiled.
     */
    public String asString() {
        return this.script;
    }

    @Override
    public String toString() {
        return this.script;
    }

    @Override
    public int hashCode() {
        return this.script.hashCode();
    }

    @Override
    public boolean equals(Object o) {
        if (o instanceof Script s) {
            return s.script.equals(this.script);
        }
        return false;
    }

    private static final class CompiledState {
        private final Object owner;
        private final int generation;
        private final Expression expression;

        private CompiledState(Object owner, int generation, Expression expression) {
            this.owner = owner;
            this.generation = generation;
            this.expression = expression;
        }

        public Object owner() {
            return this.owner;
        }

        public int generation() {
            return this.generation;
        }

        public Expression expression() {
            return this.expression;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o)
                return true;
            if (o == null || o.getClass() != this.getClass())
                return false;
            var other = (CompiledState) o;
            return java.util.Objects.equals(this.owner, other.owner) && java.util.Objects.equals(this.generation, other.generation) && java.util.Objects.equals(this.expression, other.expression);
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(this.owner, this.generation, this.expression);
        }

        @Override
        public String toString() {
            return "CompiledState[" + "owner=" + this.owner + ", " + "generation=" + this.generation + ", " + "expression=" + this.expression + "]";
        }
    }
}
