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

// Ported from Dynamic Surroundings' 26.x line (lib/scripting/ICallCompiler.java).

package org.orecruncher.lib.scripting;

import javax.annotation.Nullable;
import org.orecruncher.lib.scripting.engine.expression.Call;
import org.orecruncher.lib.scripting.engine.expression.Expression;

/**
 * Lets a function compile its calls to a specialized expression node instead of the standard call, for example a
 * conditional that evaluates only the selected branch without allocating anything. Set with
 * {@link FunctionBuilder#compileWith(ICallCompiler)}.
 */
@FunctionalInterface
public interface ICallCompiler {

    /**
     * @param call The standard call, with constant arguments already converted
     * @return The node to use in place of the call, or null to use the call itself
     */
    @Nullable Expression compile(Call call);
}
