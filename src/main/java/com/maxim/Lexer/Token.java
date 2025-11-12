package com.maxim.Lexer;


public record Token(TokenType tokenType, String lexeme, Object literal, int line, int column) {
}
