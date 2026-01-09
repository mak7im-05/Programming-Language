package com.maxim.lexer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Lexer {

    private final Map<String, TokenType> keywords = new HashMap<>();

    private final String code;
    private final List<Token> tokens = new ArrayList<>();

    private int start = 0;
    private int current = 0;

    private int line = 1;
    private int column = 1;

    public Lexer(String code) {
        this.code = code;
        for (var tokenType : TokenType.values()) {
            if (tokenType.text != null) {
                keywords.put(tokenType.text, tokenType);
            }
        }
    }

    public List<Token> getTokens() {
        while (!isAtEnd()) {
            scanToken();
            start = current;
        }

        addToken(TokenType.EOF);
        return tokens;
    }

    private void scanToken() {
        char c = advance();

        switch (c) {
            case ' ':
            case '\t':
            case '\r':
                break;

            case '\n':
                line++;
                column = 1;
                break;

            case '"':
                parseString();
                break;

            case '(':
                addToken(TokenType.LPAREN);
                break;
            case ')':
                addToken(TokenType.RPAREN);
                break;
            case '{':
                addToken(TokenType.LBRACE);
                break;
            case '}':
                addToken(TokenType.RBRACE);
                break;
            case '[':
                addToken(TokenType.LBRACKET);
                break;
            case ']':
                addToken(TokenType.RBRACKET);
                break;
            case ',':
                addToken(TokenType.COMMA);
                break;
            case ';':
                addToken(TokenType.SEMICOLON);
                break;
            case '.':
                addToken(TokenType.DOT);
                break;
            case '+':
                addToken(TokenType.PLUS);
                break;
            case '-':
                addToken(TokenType.MINUS);
                break;
            case '*':
                addToken(TokenType.STAR);
                break;
            case '%':
                addToken(TokenType.PERCENT);
                break;

            case '=':
                addToken(match('=') ? TokenType.EQUAL : TokenType.ASSIGN);
                break;

            case '!':
                addToken(match('=') ? TokenType.NOT_EQUAL : TokenType.NOT);
                break;

            case '<':
                addToken(match('=') ? TokenType.LESS_EQUAL : TokenType.LESS);
                break;

            case '>':
                addToken(match('=') ? TokenType.GREATER_EQUAL : TokenType.GREATER);
                break;

            case '&':
                if (match('&')) addToken(TokenType.AND);
                else error("Unexpected '&'. Did you mean && ?");
                break;

            case '|':
                if (match('|')) addToken(TokenType.OR);
                else error("Unexpected '|'. Did you mean || ?");
                break;

            case '/':
                if (match('/')) {
                    skipLineComment();
                } else if (match('*')) {
                    skipBlockComment();
                } else {
                    addToken(TokenType.SLASH);
                }
                break;

            default:
                if (isDigit(c)) {
                    number();
                } else if (isChar(c)) {
                    identifier();
                } else {
                    error("Unexpected character: '" + c + "'");
                }
                break;
        }
    }

    private void parseString() {
        while (!isAtEnd() && peek() != '"') {
            if (peek() == '\n') {
                error("Unterminated string literal on the same line");
            }
            advance();
        }

        if (isAtEnd()) {
            error("Unterminated string literal");
        }

        advance();
        start++;
        current--;
        addToken(TokenType.STRING_LITERAL);
        start--;
        current++;
    }

    private void number() {
        while (isDigit(peek())) {
            advance();
        }

        if (peek() == 'L') {
            advance();
            addToken(TokenType.LONG_LITERAL);
        } else {
            addToken(TokenType.NUMBER);
        }
    }

    private void identifier() {
        while (isCharNumeric(peek())) {
            advance();
        }

        String text = code.substring(start, current);

        TokenType type = keywords.getOrDefault(text, TokenType.IDENTIFIER);
        addToken(type);
    }

    private void skipLineComment() {
        while (!isAtEnd() && peek() != '\n') {
            advance();
        }
    }

    private void skipBlockComment() {
        while (!isAtEnd()) {
            if (peek() == '*' && peekNext() == '/') {
                advance();
                advance();
                return;
            }
            if (peek() == '\n') {
                line++;
                column = 1;
            }
            advance();
        }
        error("Unterminated block comment");
    }

    private boolean match(char expected) {
        if (isAtEnd()) return false;
        if (code.charAt(current) != expected) return false;

        current++;
        column++;
        return true;
    }

    private char peek() {
        if (isAtEnd()) return '\0';
        return code.charAt(current);
    }

    private char peekNext() {
        if (current + 1 >= code.length()) return '\0';
        return code.charAt(current + 1);
    }

    private boolean isAtEnd() {
        return current >= code.length();
    }

    private char advance() {
        current++;
        column++;
        return code.charAt(current - 1);
    }

    private void addToken(TokenType type) {
        String text = code.substring(start, current);
        tokens.add(new Token(type, text, line, column - (current - start)));
    }

    private boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private boolean isChar(char c) {
        return (c >= 'a' && c <= 'z') ||
                (c >= 'A' && c <= 'Z') ||
                c == '_';
    }

    private boolean isCharNumeric(char c) {
        return isChar(c) || isDigit(c);
    }

    private void error(String message) {
        throw new RuntimeException("Ошибка в синтаксисе (" + line + ", column " + column + " ): " + message);
    }
}