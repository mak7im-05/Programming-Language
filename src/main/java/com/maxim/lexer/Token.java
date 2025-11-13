package com.maxim.lexer;

public record Token(TokenType tokenType, String lexeme, Object literal, int line, int column) {
}
