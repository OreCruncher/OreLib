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

// Ported from Dynamic Surroundings' 26.x line (lib/threading/RecordingLog), for the scripting tests.

package org.orecruncher.lib.scripting;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

import javax.annotation.Nullable;

/**
 * Records errors and warnings logged by the code under test, from any thread.
 */
public final class RecordingLog implements IScriptLog {

    public static final class Entry {
        private final Level level;
        private final String message;
        @Nullable
        private final Throwable throwable;

        Entry(Level level, String message, @Nullable Throwable throwable) {
            this.level = level;
            this.message = message;
            this.throwable = throwable;
        }

        public Level level() {
            return this.level;
        }

        public String message() {
            return this.message;
        }

        @Nullable
        public Throwable throwable() {
            return this.throwable;
        }
    }

    public final List<Entry> entries = new CopyOnWriteArrayList<>();

    public List<Entry> at(Level level) {
        return this.entries.stream().filter(e -> e.level() == level).collect(Collectors.toList());
    }

    @Override
    public void log(Level level, @Nullable Throwable t, String format, @Nullable Object... params) {
        var message = params == null || params.length == 0 ? format : String.format(format, params);
        this.entries.add(new Entry(level, message, t));
    }
}
