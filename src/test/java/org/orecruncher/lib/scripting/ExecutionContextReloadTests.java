// SPDX-License-Identifier: MIT
// Copyright (c) OreCruncher - https://github.com/OreCruncher/OreLib

package org.orecruncher.lib.scripting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.orecruncher.lib.scripting.ScriptDefinitions.Definition;
import org.orecruncher.lib.scripting.ScriptDefinitions.Section;

/**
 * A compile under way while the definitions are replaced (on another thread) keeps what it made out of the caches
 * used from then on: a stale result or problem stayed until the next reload. A pure function given a constant runs as
 * the script compiles, so {@code gate.hold} stops a compile partway while the test reloads.
 */
public class ExecutionContextReloadTests {

    private static final String SCRIPT = "gate.hold(1) + def.VALUE";

    private ExecutionContext context;
    // Set, the next compile waits in gate.hold until released, then fails as given
    private volatile CountDownLatch entered;
    private volatile CountDownLatch release;
    private volatile String failWith;

    @BeforeEach
    void setUp() {
        this.context = new ExecutionContext("test", new RecordingLog());
        this.context.add(new VariableSet("gate") {
            @Override
            public void configure(IConfigureDefinition config) {
                config.function(this.id("hold")).param(ArgType.NUMBER).pure().handler(args -> {
                    var entered = ExecutionContextReloadTests.this.entered;
                    if (entered != null) {
                        ExecutionContextReloadTests.this.entered = null;
                        entered.countDown();
                        try {
                            assertTrue(ExecutionContextReloadTests.this.release.await(10, TimeUnit.SECONDS));
                        } catch (final InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                        var failure = ExecutionContextReloadTests.this.failWith;
                        if (failure != null)
                            throw new IllegalStateException(failure);
                    }
                    return args.value(0);
                });
            }
        });
        this.define(1D);
    }

    private void define(final double value) {
        var map = new LinkedHashMap<String, Definition>();
        map.put("def.VALUE", new Definition("def.VALUE", Section.CONSTANT, value, "test"));
        List<String> problems = new ArrayList<>();
        this.context.define(new ScriptDefinitions(map), Section.CONDITIONS, problems::add);
        assertTrue(problems.isEmpty(), problems::toString);
    }

    // Compiles SCRIPT on another thread, stopped in gate.hold while the definitions are replaced, then lets it finish
    private Object compileAcrossAReload(final String failure) throws InterruptedException {
        this.failWith = failure;
        this.release = new CountDownLatch(1);
        var entered = new CountDownLatch(1);
        this.entered = entered;
        var result = new AtomicReference<Object>();
        var compiling = new Thread(() -> result.set(this.context.eval(new Script(SCRIPT)).orElse(null)));
        compiling.start();
        assertTrue(entered.await(10, TimeUnit.SECONDS), "the compile never reached gate.hold");
        this.define(2D);
        this.release.countDown();
        compiling.join(10_000);
        assertFalse(compiling.isAlive());
        return result.get();
    }

    @Test
    void aCompileAcrossAReloadLeavesNoProblemBehind() throws InterruptedException {
        this.compileAcrossAReload("compiled with the old definitions");
        // Its problem was put in the shared map after the reload had cleared it, and stayed
        var script = new Script(SCRIPT);
        assertEquals(java.util.Optional.empty(), this.context.compileProblem(script));
        assertTrue(this.context.failingScripts().isEmpty(), () -> this.context.failingScripts().toString());
        assertEquals(3D, this.context.eval(script).orElse(null));
    }

    @Test
    void aCompileAcrossAReloadLeavesNoResultBehind() throws InterruptedException {
        this.compileAcrossAReload(null);
        // Compiled again with the definitions now in place
        assertEquals(3D, this.context.eval(new Script(SCRIPT)).orElse(null));
    }
}
