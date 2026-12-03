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

// Ported from Dynamic Surroundings' 26.x line (lib/scripting/engine/expression/Binary.java).

package org.orecruncher.lib.scripting.engine.expression;

import com.google.common.base.MoreObjects;
import javax.annotation.Nonnull;
import org.orecruncher.lib.scripting.engine.ClassicValues;
import org.orecruncher.lib.scripting.engine.ScriptDialect;
import org.orecruncher.lib.scripting.engine.ScriptException;
import org.orecruncher.lib.scripting.engine.ScriptHelpers;
import org.orecruncher.lib.scripting.engine.Token;

public final class Binary implements Expression {
    private final Expression left;
    private final Token operator;
    private final Expression right;
    private final IBinaryOperationHandler function;

    public Binary(Expression left, Token operator, Expression right, IBinaryOperationHandler function) {
        this.left = left;
        this.operator = operator;
        this.right = right;
        this.function = function;
    }

    public Expression left() {
        return this.left;
    }

    public Token operator() {
        return this.operator;
    }

    public Expression right() {
        return this.right;
    }

    public IBinaryOperationHandler function() {
        return this.function;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || o.getClass() != this.getClass())
            return false;
        var other = (Binary) o;
        return java.util.Objects.equals(this.left, other.left) && java.util.Objects.equals(this.operator, other.operator) && java.util.Objects.equals(this.right, other.right) && java.util.Objects.equals(this.function, other.function);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(this.left, this.operator, this.right, this.function);
    }

    /**
     * The operator in a dialect: {@link ScriptDialect#CLASSIC} reads and combines values as OreLib's older engine did
     * ({@link ClassicValues})
     */
    public static Binary from(Expression left, Token operator, Expression right, ScriptDialect dialect) {
        if (dialect != ScriptDialect.CLASSIC)
            return from(left, operator, right);
        return new Binary(left, operator, right, getClassicFunction(operator));
    }

    private static IBinaryOperationHandler getClassicFunction(Token operator) {
        return switch (operator.type()) {
            case NOT_EQUAL -> (l, r) -> ClassicValues.compare(l.eval(), r.eval()) != 0;
            case EQUAL_EQUAL -> (l, r) -> ClassicValues.compare(l.eval(), r.eval()) == 0;
            case GREATER -> (l, r) -> ClassicValues.compare(l.eval(), r.eval()) > 0;
            case GREATER_EQUAL -> (l, r) -> ClassicValues.compare(l.eval(), r.eval()) >= 0;
            case LESS -> (l, r) -> ClassicValues.compare(l.eval(), r.eval()) < 0;
            case LESS_EQUAL -> (l, r) -> ClassicValues.compare(l.eval(), r.eval()) <= 0;
            case PLUS -> (l, r) -> classic(operator, () -> ClassicValues.add(l.eval(), r.eval()));
            case MINUS -> (l, r) -> classic(operator, () -> ClassicValues.number(ClassicValues.asNumber(l.eval()) - ClassicValues.asNumber(r.eval())));
            case STAR -> (l, r) -> classic(operator, () -> ClassicValues.number(ClassicValues.asNumber(l.eval()) * ClassicValues.asNumber(r.eval())));
            case SLASH -> (l, r) -> classic(operator, () -> ClassicValues.number(ClassicValues.asNumber(l.eval()) / ClassicValues.asNumber(r.eval())));
            case PERCENT -> (l, r) -> classic(operator, () -> ClassicValues.number(ClassicValues.asNumber(l.eval()) % ClassicValues.asNumber(r.eval())));
            case CONDITIONAL_OR -> (l, r) -> ClassicValues.asBoolean(l.eval()) || ClassicValues.asBoolean(r.eval());
            case CONDITIONAL_AND -> (l, r) -> ClassicValues.asBoolean(l.eval()) && ClassicValues.asBoolean(r.eval());
            default -> {
                ScriptException.throwException(operator, String.format("Unknown binary operator type '%s'", operator.lexeme()));
                yield null;
            }
        };
    }

    // Text that isn't a number where one is needed fails at the operator
    private static Object classic(Token operator, java.util.function.Supplier<Object> operation) {
        try {
            return operation.get();
        } catch (NumberFormatException e) {
            ScriptException.throwException(operator, String.format("Operand of '%s' is not a number", operator.lexeme()));
            return null;
        }
    }

    public static Binary from(Expression left, Token operator, Expression right) {
        var function = getFunction(operator);
        return new Binary(left, operator, right, function);
    }

    private static IBinaryOperationHandler getFunction(Token operator) {
        return switch (operator.type()) {
            case NOT_EQUAL -> (l, r) -> !ScriptHelpers.isEqual(l.eval(), r.eval());
            case EQUAL_EQUAL -> (l, r) -> ScriptHelpers.isEqual(l.eval(), r.eval());
            case GREATER -> (l, r) -> toDouble(operator, l.eval(), true) > toDouble(operator, r.eval(), false);
            case GREATER_EQUAL -> (l, r) -> toDouble(operator, l.eval(), true) >= toDouble(operator, r.eval(), false);
            case LESS -> (l, r) -> toDouble(operator, l.eval(), true) < toDouble(operator, r.eval(), false);
            case LESS_EQUAL -> (l, r) -> toDouble(operator, l.eval(), true) <= toDouble(operator, r.eval(), false);
            case MINUS -> (l, r) -> toDouble(operator, l.eval(), true) - toDouble(operator, r.eval(), false);
            case PLUS -> (l, r) -> {
                var leftValue = l.eval();
                var rightValue = r.eval();
                if (leftValue instanceof Number n1 && rightValue instanceof Number n2) {
                    return n1.doubleValue() + n2.doubleValue();
                }

                if (leftValue instanceof String || rightValue instanceof String) {
                    return ScriptHelpers.toStringValue(leftValue) + ScriptHelpers.toStringValue(rightValue);
                }
                ScriptException.throwException(operator, String.format("Incompatible operands for operator '%s'", operator.lexeme()));
                return null;
            };
            case SLASH -> (l, r) -> toDouble(operator, l.eval(), true) / toDouble(operator, r.eval(), false);
            case STAR -> (l, r) -> toDouble(operator, l.eval(), true) * toDouble(operator, r.eval(), false);
            case CONDITIONAL_OR -> (l, r) -> toBoolean(operator, l.eval(), true) || toBoolean(operator, r.eval(), false);
            case CONDITIONAL_AND -> (l, r) -> toBoolean(operator, l.eval(), true) && toBoolean(operator, r.eval(), false);
            default -> {
                ScriptException.throwException(operator, String.format("Unknown binary operator type '%s'", operator.lexeme()));
                yield null;
            }
        };
    }

    @Override
    public Object eval() {
        // Defer evaluation of operands. Depending on the operator both may not need to be
        // evaluated (such as && and ||).
        return this.function.eval(this.left, this.right);
    }

    @Override
    public @Nonnull String toString() {
        return MoreObjects.toStringHelper(this)
                .add("operator", this.operator.lexeme())
                .toString();
    }

    // Conversions do not use exceptions internally: a failure throws exactly one ScriptException, with the
    // operator's location. Numbers take a fast path that avoids boxing.

    private static double toDouble(Token operator, Object value, boolean leftOperand) {
        if (value instanceof Number n)
            return n.doubleValue();
        var converted = ScriptHelpers.tryToDouble(value);
        if (converted != null)
            return converted;
        ScriptException.throwException(operator, String.format("%s operand must be a number or value that converts to a number", leftOperand ? "Left" : "Right"));
        return 0D;
    }

    private static boolean toBoolean(Token operator, Object value, boolean leftOperand) {
        if (value instanceof Boolean b)
            return b;
        var converted = ScriptHelpers.tryToBoolean(value);
        if (converted != null)
            return converted;
        ScriptException.throwException(operator, String.format("%s operand must be a boolean or value that converts to a boolean", leftOperand ? "Left" : "Right"));
        return false;
    }

    @FunctionalInterface
    interface IBinaryOperationHandler {
        Object eval(Expression expr1, Expression expr2);
    }
}
