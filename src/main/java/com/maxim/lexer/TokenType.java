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
    NULL("null"),

    // ключевые слова
    INT("int"),
    LONG("long"),
    BOOL("boolean"),
    VOID("void"),
    IF("if"),
    ELSE("else"),
    WHILE("while"),
    FOR("for"),
    RETURN("return"),
    NEW("new"),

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
    LBRACKET,
    RBRACKET,
    COMMA,
    SEMICOLON,
    DOT,

    // конец файла
    EOF;

    public String text;

    TokenType(String text) {
        this.text = text;
    }

    TokenType() {
    }
}
