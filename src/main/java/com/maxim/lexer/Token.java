package com.maxim.lexer;

public record Token(TokenType tokenType, String text, int line, int column) {
}
