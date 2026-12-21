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

// Ported from Dynamic Surroundings' 26.x line (lib/scripting/ScriptFunction.java).

package org.orecruncher.lib.scripting;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Describes a script function: its parameters, how many arguments it accepts, and how the engine may treat it.
 * Usually created with {@link IConfigureDefinition#function(String)}.
 *
 * @param name        Function name as used in scripts, such as "math.round"
 * @param parameters  Declared parameters; the first {@code minArgs} are required, the rest optional
 * @param minArgs     Minimum number of arguments
 * @param varArgType  Type of any further arguments, or null if no further arguments are accepted
 * @param pure        The result depends only on the arguments. Calls whose arguments are all constants are
 *                    evaluated once at compile time.
 * @param lazy        Arguments are evaluated only when the handler requests them
 * @param handler     Implementation
 * @param compiler    Optional specialized compilation of calls, or null for the standard call
 */
public final class ScriptFunction {
    private final String name;
    private final List<ArgType<?>> parameters;
    private final int minArgs;
    private final @Nullable ArgType<?> varArgType;
    private final boolean pure;
    private final boolean lazy;
    private final IScriptFunctionHandler handler;
    private final @Nullable ICallCompiler compiler;

    public ScriptFunction(String name, List<ArgType<?>> parameters, int minArgs, @Nullable ArgType<?> varArgType, boolean pure, boolean lazy, IScriptFunctionHandler handler, @Nullable ICallCompiler compiler) {
        this.name = name;
        this.parameters = parameters;
        this.minArgs = minArgs;
        this.varArgType = varArgType;
        this.pure = pure;
        this.lazy = lazy;
        this.handler = handler;
        this.compiler = compiler;
    }

    public String name() {
        return this.name;
    }

    public List<ArgType<?>> parameters() {
        return this.parameters;
    }

    public int minArgs() {
        return this.minArgs;
    }

    public ArgType<?> varArgType() {
        return this.varArgType;
    }

    public boolean pure() {
        return this.pure;
    }

    public boolean lazy() {
        return this.lazy;
    }

    public IScriptFunctionHandler handler() {
        return this.handler;
    }

    public ICallCompiler compiler() {
        return this.compiler;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || o.getClass() != this.getClass())
            return false;
        var other = (ScriptFunction) o;
        return java.util.Objects.equals(this.name, other.name) && java.util.Objects.equals(this.parameters, other.parameters) && java.util.Objects.equals(this.minArgs, other.minArgs) && java.util.Objects.equals(this.varArgType, other.varArgType) && java.util.Objects.equals(this.pure, other.pure) && java.util.Objects.equals(this.lazy, other.lazy) && java.util.Objects.equals(this.handler, other.handler) && java.util.Objects.equals(this.compiler, other.compiler);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(this.name, this.parameters, this.minArgs, this.varArgType, this.pure, this.lazy, this.handler, this.compiler);
    }

    @Override
    public String toString() {
        return "ScriptFunction[" + "name=" + this.name + ", " + "parameters=" + this.parameters + ", " + "minArgs=" + this.minArgs + ", " + "varArgType=" + this.varArgType + ", " + "pure=" + this.pure + ", " + "lazy=" + this.lazy + ", " + "handler=" + this.handler + ", " + "compiler=" + this.compiler + "]";
    }

    public ScriptFunction(String name, List<ArgType<?>> parameters, int minArgs, @Nullable ArgType<?> varArgType,
                          boolean pure, boolean lazy, IScriptFunctionHandler handler) {
        this(name, parameters, minArgs, varArgType, pure, lazy, handler, null);
    }

    /**
     * @return Maximum number of arguments, or -1 if unlimited
     */
    public int maxArgs() {
        return this.varArgType == null ? this.parameters.size() : -1;
    }

    /**
     * @return Type of the argument at the index
     */
    public ArgType<?> parameterType(int index) {
        return index < this.parameters.size() ? this.parameters.get(index) : this.varArgType;
    }

    /**
     * @return A signature for documentation, such as "math.round(number, [whole number])"
     */
    public String signature() {
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < this.parameters.size(); i++) {
            var type = this.parameters.get(i).name();
            parts.add(i < this.minArgs ? type : "[" + type + "]");
        }
        if (this.varArgType != null)
            parts.add(this.varArgType.name() + "...");
        return this.name + "(" + String.join(", ", parts) + ")";
    }
}
