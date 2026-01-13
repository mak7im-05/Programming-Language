package com.maxim.lexer;

public enum TokenType {
  IDENTIFIER,
  NUMBER,
  STRING("string"),
  STRING_LITERAL,
  LONG_LITERAL,
  TRUE("true"),
  FALSE("false"),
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
  LPAREN,
  RPAREN,
  LBRACE,
  RBRACE,
  LBRACKET,
  RBRACKET,
  COMMA,
  SEMICOLON,
  DOT,
  EOF;
  public String text;

  TokenType(String text) {
    this.text = text;
  }

  TokenType() {}
}
