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

// Ported from Dynamic Surroundings' 26.x line (lib/scripting/engine/expression/Variable.java).

package org.orecruncher.lib.scripting.engine.expression;

import com.google.common.base.MoreObjects;
import javax.annotation.Nonnull;
import org.orecruncher.lib.scripting.IScriptVariable;
import org.orecruncher.lib.scripting.engine.Environment;
import org.orecruncher.lib.scripting.engine.ScriptException;
import org.orecruncher.lib.scripting.engine.Token;

public final class Variable implements Expression {
    private final Token name;
    private final IScriptVariable variable;

    public Variable(Token name, IScriptVariable variable) {
        this.name = name;
        this.variable = variable;
    }

    public Token name() {
        return this.name;
    }

    public IScriptVariable variable() {
        return this.variable;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || o.getClass() != this.getClass())
            return false;
        var other = (Variable) o;
        return java.util.Objects.equals(this.name, other.name) && java.util.Objects.equals(this.variable, other.variable);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(this.name, this.variable);
    }

    public static Variable from(Environment environment, Token name) {
        var variable = environment.getVariable(name);
        return new Variable(name, variable);
    }

    @Override
    public Object eval() {
        try {
            return this.variable.getValue();
        } catch (ScriptException e) {
            throw ScriptException.locate(this.name, e);
        }
    }

    @Override
    public @Nonnull String toString() {
        return MoreObjects.toStringHelper(this)
                .add("name", this.name.lexeme())
                .toString();
    }
}
