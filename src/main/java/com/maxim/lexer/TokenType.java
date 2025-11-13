package com.maxim.lexer;

public enum TokenType {
    // идентификаторы и литералы
    IDENTIFIER, NUMBER,

    // ключевые слова
    INT, STRING, BOOL, TRUE, FALSE,
    IF, ELSE, RETURN,

    // операторы
    PLUS, MINUS, STAR, SLASH, PERCENT,
    EQUAL, EQUAL_EQUAL,
    NOT, NOT_EQUAL,
    LESS, LESS_EQUAL,
    GREATER, GREATER_EQUAL,
    AND_AND, OR_OR,

    // разделители
    LPAREN, RPAREN,
    LBRACE, RBRACE,
    COMMA, SEMICOLON,

    // конец файла
    EOF
}
