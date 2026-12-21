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

// Ported from Dynamic Surroundings' 26.x line (lib/logging/IModLog, the part the scripting uses).

package org.orecruncher.lib.scripting;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import org.orecruncher.lib.logging.ModLog;

/**
 * Where the scripting's messages go: 26.x's IModLog, cut to what the scripting uses. {@link #of} sends them to an
 * OreLib {@link ModLog}.
 */
public interface IScriptLog {

    enum Level {
        DEBUG, INFO, WARN, ERROR
    }

    void log(Level level, @Nullable Throwable t, String format, @Nullable Object... params);

    default void info(final String msg, @Nullable final Object... params) {
        this.log(Level.INFO, null, msg, params);
    }

    default void warn(final String msg, @Nullable final Object... params) {
        this.log(Level.WARN, null, msg, params);
    }

    default void error(final Throwable e, final String msg, @Nullable final Object... params) {
        this.log(Level.ERROR, e, msg, params);
    }

    /**
     * Messages to an OreLib log
     */
    static IScriptLog of(@Nonnull final ModLog log) {
        return (level, t, format, params) -> {
            switch (level) {
                case DEBUG -> log.debug(format, params);
                case INFO -> log.info(format, params);
                case WARN -> log.warn(format, params);
                case ERROR -> {
                    final String message = params == null || params.length == 0 ? format : String.format(format, params);
                    if (t != null)
                        log.error(message, t);
                    else
                        log.warn(message);
                }
            }
        };
    }
}
