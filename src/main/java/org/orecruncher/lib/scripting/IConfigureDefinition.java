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

// Ported from Dynamic Surroundings' 26.x line (lib/scripting/IConfigureDefinition.java).

package org.orecruncher.lib.scripting;

import javax.annotation.Nonnull;

import java.util.function.DoubleBinaryOperator;
import java.util.function.DoubleUnaryOperator;
import java.util.function.Supplier;

public interface IConfigureDefinition {

    /**
     * Defines a function from a complete description. Most callers use {@link #function(String)} instead.
     * @param function Description of the function, including its implementation
     */
    void defineFunction(@Nonnull ScriptFunction function);

    /**
     * Starts defining a function with typed parameters. Finish with {@link FunctionBuilder#handler}:
     * <pre>
     * config.function("math.pow")
     *       .param(ArgType.NUMBER).param(ArgType.NUMBER)
     *       .pure()
     *       .handler(args -&gt; Math.pow(args.number(0), args.number(1)));
     * </pre>
     * @param name Name of the function as used in scripts
     * @return Builder for the function's parameters and options
     */
    default FunctionBuilder function(@Nonnull String name) {
        return new FunctionBuilder(name, this::defineFunction);
    }

    /**
     * Defines a function that takes no arguments and returns a value, such as {@code player.isFlying()}.
     * @param name   Name of the function
     * @param getter Supplies the current value
     */
    default void property(@Nonnull String name, @Nonnull Supplier<?> getter) {
        this.function(name).handler(args -> getter.get());
    }

    /**
     * Defines a pure function of one number, such as {@code math.sqrt}.
     */
    default void numberFunction(@Nonnull String name, @Nonnull DoubleUnaryOperator operator) {
        this.function(name)
                .param(ArgType.NUMBER)
                .pure()
                .handler(args -> operator.applyAsDouble(args.number(0)));
    }

    /**
     * Defines a pure function of two numbers, such as {@code math.pow}.
     */
    default void numberFunction(@Nonnull String name, @Nonnull DoubleBinaryOperator operator) {
        this.function(name)
                .param(ArgType.NUMBER).param(ArgType.NUMBER)
                .pure()
                .handler(args -> operator.applyAsDouble(args.number(0), args.number(1)));
    }

    /**
     * Defines a variable reference with an associated delegate that retrieves the value
     * as needed. Once defined the variable does not need further updates as any changes
     * are captured by using the delegate.
     *
     * @param name      Name of the variable to set
     * @param delegate  The delegate use to retrieve the current variable state.
     */
    void defineVariable(@Nonnull String name,  @Nonnull IScriptVariable delegate);
}
