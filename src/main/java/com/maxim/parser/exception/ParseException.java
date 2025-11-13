package com.maxim.parser.exception;

import com.maxim.lexer.Token;

public class ParseException extends RuntimeException {
    private final Token token;

    public ParseException(Token token, String message) {
        super("Parse error at line " + token.line() + ", column " + token.column() + ": " + message);
        this.token = token;
    }

    public Token getToken() {
        return token;
    }
}
