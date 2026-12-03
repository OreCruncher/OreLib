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

// Ported from Dynamic Surroundings' 26.x line (lib/scripting/engine/Token.java).

package org.orecruncher.lib.scripting.engine;

import com.google.common.base.MoreObjects;
import javax.annotation.Nonnull;

/**
 * A lexical token.
 *
 * @param type     Token type
 * @param lexeme   Source text of the token
 * @param literal  Literal value, if any
 * @param line     1-based line number where the token starts
 * @param column   0-based column within {@code line} where the token starts
 * @param position 0-based absolute offset into the script where the token starts
 */
public final class Token {
    private final TokenType type;
    private final String lexeme;
    private final Object literal;
    private final int line;
    private final int column;
    private final int position;

    public Token(TokenType type, String lexeme, Object literal, int line, int column, int position) {
        this.type = type;
        this.lexeme = lexeme;
        this.literal = literal;
        this.line = line;
        this.column = column;
        this.position = position;
    }

    public TokenType type() {
        return this.type;
    }

    public String lexeme() {
        return this.lexeme;
    }

    public Object literal() {
        return this.literal;
    }

    public int line() {
        return this.line;
    }

    public int column() {
        return this.column;
    }

    public int position() {
        return this.position;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || o.getClass() != this.getClass())
            return false;
        var other = (Token) o;
        return java.util.Objects.equals(this.type, other.type) && java.util.Objects.equals(this.lexeme, other.lexeme) && java.util.Objects.equals(this.literal, other.literal) && java.util.Objects.equals(this.line, other.line) && java.util.Objects.equals(this.column, other.column) && java.util.Objects.equals(this.position, other.position);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(this.type, this.lexeme, this.literal, this.line, this.column, this.position);
    }

    @Override
    public @Nonnull String toString() {
        return MoreObjects.toStringHelper(this)
                .add("type", this.type)
                .add("lexeme", this.lexeme)
                .add("literal", this.literal)
                .toString();
    }

    public static Token from(TokenType type, String lexeme, Object literal, int line, int column, int position) {
        return new Token(type, lexeme, literal, line, column, position);
    }

    /**
     * Creates a new token that reports the same source location as {@code at}. Used by the compiler when
     * synthesizing tokens during constant folding.
     */
    public static Token derive(TokenType type, String lexeme, Object literal, Token at) {
        return new Token(type, lexeme, literal, at.line(), at.column(), at.position());
    }
}
