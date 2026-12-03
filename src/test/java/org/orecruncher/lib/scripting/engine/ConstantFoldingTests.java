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

// Ported from Dynamic Surroundings' 26.x line (lib/scripting/engine/ConstantFoldingTests.java).

package org.orecruncher.lib.scripting.engine;

import java.util.Arrays;
import com.google.common.collect.ImmutableList;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.orecruncher.lib.scripting.Pair;
import org.orecruncher.lib.scripting.engine.expression.Literal;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.stream.Stream;

public class ConstantFoldingTests {

    private static final List<Pair<String, Boolean>> LOGICAL_TEST_CASES = ImmutableList.of(
            Pair.of("true", true),
            Pair.of("false", false),
            Pair.of("!(!true || !(!false && true))", true),
            Pair.of("!!!!true", true),
            Pair.of("!(true || false)", false),
            Pair.of("!true && !false", false),
            // String conversion to boolean
            Pair.of("!'true'", false),
            Pair.of("!'false'", true),
            Pair.of("'true' || 'false'", true),
            Pair.of("'true' && 'false'", false)
    );

    private static final List<String> NUMERIC_ZERO_TEST_CASES = ImmutableList.of(
            "(5 * 5) * 0",
            "6 * (5 * 0)",
            "6 * (5 * 0) + (9 * 9) * 0",
            "0 + 0"
    );

    private static final List<Pair<String, String>> STRING_TESTS = ImmutableList.of(
            Pair.of("'test'", "test"),
            Pair.of("\"test\"", "test"),
            Pair.of("'first' + 'second'", "firstsecond"),
            Pair.of("'this' + 'is' + 'sparta'", "thisissparta")
    );

    @TestFactory
    public Stream<DynamicTest> logicDynamicTests() {
        var scriptEngine = new ScriptEngine();
        return LOGICAL_TEST_CASES.stream()
                .map(data -> DynamicTest.dynamicTest(String.format("Folding \"%s\"", data.first()), () -> {
                    var expression = scriptEngine.compile(data.first());
                    assertNotNull(expression);
                    assertInstanceOf(Literal.class, expression);
                    assertInstanceOf(Boolean.class, expression.eval());
                    assertEquals(data.second(), expression.eval());
                }));
    }

    @TestFactory
    public Stream<DynamicTest> numericZeroDynamicTests() {
        var scriptEngine = new ScriptEngine();
        return NUMERIC_ZERO_TEST_CASES.stream()
                .map(data -> DynamicTest.dynamicTest(String.format("Folding \"%s\"", data), () -> {
                    var expression = scriptEngine.compile(data);
                    assertNotNull(expression);
                    assertInstanceOf(Literal.class, expression);
                    var result = expression.eval();
                    assertInstanceOf(Double.class, result);
                    assertEquals(0.0D, result);
                }));
    }

    @TestFactory
    public Stream<DynamicTest> stringDynamicTests() {
        var scriptEngine = new ScriptEngine();
        return STRING_TESTS.stream()
                .map(data -> DynamicTest.dynamicTest(String.format("Folding \"%s\"", data.first()), () -> {
                    var expression = scriptEngine.compile(data.first());
                    assertNotNull(expression);
                    assertInstanceOf(Literal.class, expression);
                    assertInstanceOf(String.class, expression.eval());
                    assertEquals(data.second(), expression.eval());
                }));
    }
}
