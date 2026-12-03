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

// Ported from Dynamic Surroundings' 26.x line (lib/text/StringUtils, the part the scripting uses).

package org.orecruncher.lib.scripting.engine;

/**
 * Placing a caret under where a script's problem is, for its message
 */
final class StringUtils {

    private static final String ELLIPSIS = "...";
    private static final int MAX_LENGTH_DEFAULT = 50;

    static final class TruncatedResult {
        private final String text;
        private final String caratLine;

        TruncatedResult(String text, String caratLine) {
            this.text = text;
            this.caratLine = caratLine;
        }

        public String text() {
            return this.text;
        }

        public String caratLine() {
            return this.caratLine;
        }

        @Override
        public String toString() {
            return this.text + "\n" + this.caratLine;
        }
    }

    public static TruncatedResult truncateWithCarat(String text, int focusIndex) {
        return truncateWithCarat(text, focusIndex, MAX_LENGTH_DEFAULT);
    }

    public static TruncatedResult truncateWithCarat(String text, int focusIndex, int maxLength) {
        if (text == null) return null;

        int totalLen = text.codePointCount(0, text.length());
        int ellipsisLen = ELLIPSIS.codePointCount(0, ELLIPSIS.length());

        focusIndex = Math.max(0, Math.min(totalLen - 1, focusIndex));

        if (totalLen <= maxLength) {
            String caratLine = repeat(' ', focusIndex) + "^";
            return new TruncatedResult(text, caratLine);
        }

        int initialContentLen = maxLength - (2 * ellipsisLen);
        if (initialContentLen <= 0) {
            throw new IllegalArgumentException("maxLength too small for ellipses");
        }

        int start = focusIndex - (initialContentLen / 2);
        int end = start + initialContentLen;

        if (start < 0) {
            start = 0;
            end = Math.min(totalLen, maxLength);
        } else if (end > totalLen) {
            end = totalLen;
            start = Math.max(0, totalLen - maxLength);
        }

        boolean needsPrefix = start > 0;
        boolean needsSuffix = end < totalLen;

        int numEllipses = (needsPrefix ? 1 : 0) + (needsSuffix ? 1 : 0);
        int finalContentLen = maxLength - (numEllipses * ellipsisLen);

        start = focusIndex - (finalContentLen / 2);
        end = start + finalContentLen;

        if (start <= 0) {
            start = 0;
            end = finalContentLen;
        } else if (end >= totalLen) {
            end = totalLen;
            start = totalLen - finalContentLen;
        }

        int startByteIdx = text.offsetByCodePoints(0, start);
        int endByteIdx = text.offsetByCodePoints(0, end);

        String prefix = (start > 0) ? ELLIPSIS : "";
        String suffix = (end < totalLen) ? ELLIPSIS : "";
        String truncatedStr = prefix + text.substring(startByteIdx, endByteIdx) + suffix;

        // Calculate offset in code points
        int caratOffset = (focusIndex - start) + prefix.codePointCount(0, prefix.length());
        String caratLine = repeat('-', caratOffset) + "^";

        return new TruncatedResult(truncatedStr, caratLine);
    }

    private static String repeat(char c, int count) {
        final StringBuilder builder = new StringBuilder(Math.max(0, count));
        for (int i = 0; i < count; i++)
            builder.append(c);
        return builder.toString();
    }
}
