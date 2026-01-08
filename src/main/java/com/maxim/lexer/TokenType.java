package com.maxim.lexer;

public enum TokenType {
    // идентификаторы и литералы
    IDENTIFIER,
    NUMBER,
    STRING("string"),
    STRING_LITERAL,
    LONG_LITERAL,  // числа с суффиксом L (например, 123L)
    TRUE("true"),
    FALSE("false"),

    // ключевые слова
    INT("int"),
    BOOL("boolean"),
    LONG("long"),
    VOID("void"),
    IF("if"),
    ELSE("else"),
    WHILE("while"),
    FOR("for"),
    RETURN("return"),

    // операторы
    PLUS,
    MINUS,
    STAR,
    SLASH,
    PERCENT,
    ASSIGN,

    EQUAL,
    NOT,
    NOT_EQUAL,
    LESS,
    LESS_EQUAL,
    GREATER,
    GREATER_EQUAL,
    AND,
    OR,

    // разделители
    LPAREN,
    RPAREN,
    LBRACE,
    RBRACE,
    COMMA,
    SEMICOLON,

    // конец файла
    EOF;

    public String text;

    TokenType(String text) {
        this.text = text;
    }

    TokenType() {
    }
}
