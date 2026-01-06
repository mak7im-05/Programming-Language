package com.maxim.exception;

import com.maxim.lexer.Token;

public class ParserException extends RuntimeException {

    public ParserException(Token token, String message) {
        super("Parse error at line " + token.line() + ", column " + token.column() + ": " + message);
    }
}
