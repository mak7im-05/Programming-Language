package com.maxim.Lexer;


public record Token(TokenType tokenType, String text, int line, int column) {
}
