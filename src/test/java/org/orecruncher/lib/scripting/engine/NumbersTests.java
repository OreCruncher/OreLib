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

// Ported from Dynamic Surroundings' 26.x line (lib/scripting/engine/NumbersTests.java).

package org.orecruncher.lib.scripting.engine;

import java.util.Arrays;
import com.google.common.collect.ImmutableList;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.orecruncher.lib.scripting.Pair;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

public class NumbersTests {

    private static final List<Pair<String, Object>> TEST_DATA = ImmutableList.of(
            Pair.of("1", 1.0D),
            Pair.of("1.0", 1.0D),
            Pair.of("-1", -1.0D),
            Pair.of("-1.0", -1.0D),
            Pair.of("1 + -1", 0D),
            Pair.of("-Math.PI", -Math.PI),
            Pair.of("Math.PI * 2 - Math.TAU", 0D),
            Pair.of("Math.PI * 0", 0D)
    );

    @TestFactory
    public Stream<DynamicTest> numbersDynamicTests() {
        var scriptEngine = new ScriptEngine();
        return TEST_DATA.stream()
                .map(data -> DynamicTest.dynamicTest(String.format("Evaluating \"%s\"", data.first()), () -> {
                    var expression = scriptEngine.compile(data.first());
                    assertNotNull(expression);
                    assertEquals(data.second(), expression.eval());
                }));
    }
}
