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

// Ported from Dynamic Surroundings' 26.x line (lib/scripting/engine/expression/Unary.java).

package org.orecruncher.lib.scripting.engine.expression;

import com.google.common.base.MoreObjects;
import javax.annotation.Nonnull;
import org.orecruncher.lib.scripting.engine.ClassicValues;
import org.orecruncher.lib.scripting.engine.ScriptDialect;
import org.orecruncher.lib.scripting.engine.ScriptException;
import org.orecruncher.lib.scripting.engine.ScriptHelpers;
import org.orecruncher.lib.scripting.engine.Token;

public final class Unary implements Expression {
    private final Token operator;
    private final Expression right;
    private final IUnaryOperationHandler function;

    public Unary(Token operator, Expression right, IUnaryOperationHandler function) {
        this.operator = operator;
        this.right = right;
        this.function = function;
    }

    public Token operator() {
        return this.operator;
    }

    public Expression right() {
        return this.right;
    }

    public IUnaryOperationHandler function() {
        return this.function;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || o.getClass() != this.getClass())
            return false;
        var other = (Unary) o;
        return java.util.Objects.equals(this.operator, other.operator) && java.util.Objects.equals(this.right, other.right) && java.util.Objects.equals(this.function, other.function);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(this.operator, this.right, this.function);
    }

    /**
     * The operator in a dialect: {@link ScriptDialect#CLASSIC} reads its operand as OreLib's older engine did
     * ({@link ClassicValues}), as its binary operators do: a boolean negates as 1 or 0 ({@code -!FALSE} is -1), and
     * {@code !} takes any value, a number true unless 0 and text only if it says TRUE
     */
    public static Unary from(Token operator, Expression right, ScriptDialect dialect) {
        if (dialect != ScriptDialect.CLASSIC)
            return from(operator, right);
        return new Unary(operator, right, getClassicFunction(operator));
    }

    private static IUnaryOperationHandler getClassicFunction(Token operator) {
        return switch (operator.type()) {
            case NOT -> o -> !ClassicValues.asBoolean(o.eval());
            case NEG -> o -> {
                var value = o.eval();
                try {
                    // As 0 - x: -x gave -0.0 for FALSE or 0, which Float.compare puts below 0
                    return ClassicValues.number(0F - ClassicValues.asNumber(value));
                } catch (NumberFormatException e) {
                    ScriptException.throwException(operator, String.format("Operand of '%s' is not a number", operator.lexeme()));
                    return null;
                }
            };
            default -> {
                ScriptException.throwException(operator, String.format("Unknown unary operator type '%s'", operator.lexeme()));
                yield null;
            }
        };
    }

    public static Unary from(Token operator, Expression right) {
        var function = getFunction(operator);
        return new Unary(operator, right, function);
    }

    @Override
    public Object eval() {
        return this.function.eval(this.right);
    }

    @Override
    public @Nonnull String toString() {
        return MoreObjects.toStringHelper(this)
                .add("operator", this.operator.lexeme())
                .toString();
    }

    private static IUnaryOperationHandler getFunction(Token operator) {
        return switch (operator.type()) {
            case NOT -> o -> !toBoolean(operator, o.eval());
            case NEG -> o -> -toDouble(operator, o.eval());
            default -> {
                ScriptException.throwException(operator, String.format("Unknown unary operator type '%s'", operator.lexeme()));
                yield null;
            }
        };
    }

    // Conversions do not use exceptions internally: a failure throws exactly one ScriptException, with the
    // operator's location. Numbers and booleans take a fast path that avoids boxing.

    private static double toDouble(Token operator, Object value) {
        if (value instanceof Number n)
            return n.doubleValue();
        var converted = ScriptHelpers.tryToDouble(value);
        if (converted != null)
            return converted;
        ScriptException.throwException(operator, "Operand must be a number or value that converts to a number");
        return 0D;
    }

    private static boolean toBoolean(Token operator, Object value) {
        if (value instanceof Boolean b)
            return b;
        var converted = ScriptHelpers.tryToBoolean(value);
        if (converted != null)
            return converted;
        ScriptException.throwException(operator, "Operand must be a boolean or value that converts to a boolean");
        return false;
    }

    @FunctionalInterface
    interface IUnaryOperationHandler {
        Object eval(Expression expr1);
    }
}
