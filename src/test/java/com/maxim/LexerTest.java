package com.maxim;

import com.maxim.lexer.Lexer;
import com.maxim.lexer.Token;
import com.maxim.lexer.TokenType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class LexerTest {

    @Test
    void testSimpleOperators() {
        Lexer lexer = new Lexer("+-*/%==!=<><=>=;=&&||");
        List<Token> tokens = lexer.getTokens();

        assertEquals(TokenType.PLUS, tokens.get(0).tokenType());
        assertEquals(TokenType.MINUS, tokens.get(1).tokenType());
        assertEquals(TokenType.STAR, tokens.get(2).tokenType());
        assertEquals(TokenType.SLASH, tokens.get(3).tokenType());
        assertEquals(TokenType.PERCENT, tokens.get(4).tokenType());
        assertEquals(TokenType.EQUAL, tokens.get(5).tokenType());
        assertEquals(TokenType.NOT_EQUAL, tokens.get(6).tokenType());
        assertEquals(TokenType.LESS, tokens.get(7).tokenType());
        assertEquals(TokenType.GREATER, tokens.get(8).tokenType());
        assertEquals(TokenType.LESS_EQUAL, tokens.get(9).tokenType());
        assertEquals(TokenType.GREATER_EQUAL, tokens.get(10).tokenType());
        assertEquals(TokenType.SEMICOLON, tokens.get(11).tokenType());
        assertEquals(TokenType.ASSIGN, tokens.get(12).tokenType());
        assertEquals(TokenType.AND, tokens.get(13).tokenType());
        assertEquals(TokenType.OR, tokens.get(14).tokenType());
    }

    @Test
    void testSeparators() {
        Lexer lexer = new Lexer("(){};,");
        List<Token> tokens = lexer.getTokens();

        assertEquals(TokenType.LPAREN, tokens.get(0).tokenType());
        assertEquals(TokenType.RPAREN, tokens.get(1).tokenType());
        assertEquals(TokenType.LBRACE, tokens.get(2).tokenType());
        assertEquals(TokenType.RBRACE, tokens.get(3).tokenType());
        assertEquals(TokenType.SEMICOLON, tokens.get(4).tokenType());
        assertEquals(TokenType.COMMA, tokens.get(5).tokenType());
    }

    @Test
    void testIdentifiersAndKeywords() {
        Lexer lexer = new Lexer("int x = 42; boolean flag = true;");
        List<Token> tokens = lexer.getTokens();

        assertEquals(TokenType.INT, tokens.get(0).tokenType());
        assertEquals(TokenType.IDENTIFIER, tokens.get(1).tokenType());
        assertEquals(TokenType.ASSIGN, tokens.get(2).tokenType());
        assertEquals(TokenType.NUMBER, tokens.get(3).tokenType());
        assertEquals(TokenType.SEMICOLON, tokens.get(4).tokenType());

        assertEquals(TokenType.BOOL, tokens.get(5).tokenType());
        assertEquals(TokenType.IDENTIFIER, tokens.get(6).tokenType());
        assertEquals(TokenType.ASSIGN, tokens.get(7).tokenType());
        assertEquals(TokenType.TRUE, tokens.get(8).tokenType());
        assertEquals(TokenType.SEMICOLON, tokens.get(9).tokenType());
    }

    @Test
    void testCommentsAreIgnored() {
        Lexer lexer = new Lexer("int x = 5; // comment\nx = 10; /* block */");
        List<Token> tokens = lexer.getTokens();

        assertTrue(tokens.stream().noneMatch(t -> t.text().contains("comment")));
        assertTrue(tokens.stream().noneMatch(t -> t.text().contains("block")));

        assertEquals(TokenType.INT, tokens.get(0).tokenType());
        assertEquals(TokenType.IDENTIFIER, tokens.get(1).tokenType());
        assertEquals(TokenType.ASSIGN, tokens.get(2).tokenType());
        assertEquals(TokenType.NUMBER, tokens.get(3).tokenType());
    }

    @Test
    void testUnexpectedCharacterThrowsError() {
        Lexer lexer = new Lexer("@");
        RuntimeException exception = assertThrows(RuntimeException.class, lexer::getTokens);
        assertTrue(exception.getMessage().contains("Unexpected character"));
    }

    @Test
    void testUnterminatedBlockComment() {
        Lexer lexer = new Lexer("/* unclosed");
        RuntimeException exception = assertThrows(RuntimeException.class, lexer::getTokens);
        assertTrue(exception.getMessage().contains("Unterminated block comment"));
    }

    @Test
    void testFunctionDeclaration() {
        String code = """
                int add(int a, int b) {
                    return a + b;
                }""";

        Lexer lexer = new Lexer(code);
        List<Token> tokens = lexer.getTokens();

        Token[] expected = {
                new Token(TokenType.INT, "int", 1, 1),
                new Token(TokenType.IDENTIFIER, "add", 1, 5),
                new Token(TokenType.LPAREN, "(", 1, 8),
                new Token(TokenType.INT, "int", 1, 9),
                new Token(TokenType.IDENTIFIER, "a", 1, 13),
                new Token(TokenType.COMMA, ",", 1, 14),
                new Token(TokenType.INT, "int", 1, 16),
                new Token(TokenType.IDENTIFIER, "b", 1, 20),
                new Token(TokenType.RPAREN, ")", 1, 21),
                new Token(TokenType.LBRACE, "{", 1, 23),
                new Token(TokenType.RETURN, "return", 2, 5),
                new Token(TokenType.IDENTIFIER, "a", 2, 12),
                new Token(TokenType.PLUS, "+", 2, 14),
                new Token(TokenType.IDENTIFIER, "b", 2, 16),
                new Token(TokenType.SEMICOLON, ";", 2, 17),
                new Token(TokenType.RBRACE, "}", 3, 1),
                new Token(TokenType.EOF, "", 3, 2)
        };

        assertEquals(expected.length, tokens.size(), "Количество токенов не совпадает");

        for (int i = 0; i < expected.length; i++) {
            Token exp = expected[i];
            Token actual = tokens.get(i);
            assertEquals(exp.tokenType(), actual.tokenType(), "Тип токена не совпадает на позиции " + i);
            assertEquals(exp.text(), actual.text(), "Text не совпадает на позиции " + i);
            assertEquals(exp.line(), actual.line(), "Line не совпадает на позиции " + i);
            assertEquals(exp.column(), actual.column(), "Column не совпадает на позиции " + i);
        }
    }

    @Test
    void testConditionalExpression() {
        String code = """
            if (a > 0) {
                print();
            } else if (a < 0) {
                aboba();
            } else {
                hubabuba();
            }""";

        Lexer lexer = new Lexer(code);
        List<Token> tokens = lexer.getTokens();

        List<TokenType> types = tokens.stream()
                .map(Token::tokenType)
                .toList();

        assertEquals(List.of(
                TokenType.IF,
                TokenType.LPAREN,
                TokenType.IDENTIFIER,
                TokenType.GREATER,
                TokenType.NUMBER,
                TokenType.RPAREN,
                TokenType.LBRACE,

                TokenType.IDENTIFIER, // print
                TokenType.LPAREN,
                TokenType.RPAREN,
                TokenType.SEMICOLON,
                TokenType.RBRACE,

                TokenType.ELSE,
                TokenType.IF,
                TokenType.LPAREN,
                TokenType.IDENTIFIER,
                TokenType.LESS,
                TokenType.NUMBER,
                TokenType.RPAREN,
                TokenType.LBRACE,

                TokenType.IDENTIFIER, // aboba
                TokenType.LPAREN,
                TokenType.RPAREN,
                TokenType.SEMICOLON,
                TokenType.RBRACE,

                TokenType.ELSE,
                TokenType.LBRACE,

                TokenType.IDENTIFIER, // hubabuba
                TokenType.LPAREN,
                TokenType.RPAREN,
                TokenType.SEMICOLON,
                TokenType.RBRACE,

                TokenType.EOF
        ), types);
    }

    @Test
    void testStringToken() {
        Lexer lexer = new Lexer("\"Hello, world!\"");
        List<Token> tokens = lexer.getTokens();

        assertEquals(2, tokens.size());
        assertEquals(TokenType.STRING_LITERAL, tokens.get(0).tokenType());
        assertEquals("Hello, world!", tokens.get(0).text());
        assertEquals(TokenType.EOF, tokens.get(1).tokenType());
    }

    @Test
    void testLongLiteralUppercase() {
        Lexer lexer = new Lexer("123L");
        List<Token> tokens = lexer.getTokens();

        assertEquals(2, tokens.size());
        assertEquals(TokenType.LONG_LITERAL, tokens.get(0).tokenType());
        assertEquals("123L", tokens.get(0).text());
        assertEquals(TokenType.EOF, tokens.get(1).tokenType());
    }

    @Test
    void testLongLiteralInDeclaration() {
        Lexer lexer = new Lexer("long x = 9223372036854775807L;");
        List<Token> tokens = lexer.getTokens();

        assertEquals(TokenType.LONG, tokens.get(0).tokenType());
        assertEquals(TokenType.IDENTIFIER, tokens.get(1).tokenType());
        assertEquals(TokenType.ASSIGN, tokens.get(2).tokenType());
        assertEquals(TokenType.LONG_LITERAL, tokens.get(3).tokenType());
        assertEquals("9223372036854775807L", tokens.get(3).text());
        assertEquals(TokenType.SEMICOLON, tokens.get(4).tokenType());
    }

    @Test
    void testMixedIntAndLongLiterals() {
        Lexer lexer = new Lexer("42 + 100L - 7L");
        List<Token> tokens = lexer.getTokens();

        assertEquals(TokenType.NUMBER, tokens.get(0).tokenType());
        assertEquals("42", tokens.get(0).text());
        assertEquals(TokenType.PLUS, tokens.get(1).tokenType());
        assertEquals(TokenType.LONG_LITERAL, tokens.get(2).tokenType());
        assertEquals("100L", tokens.get(2).text());
        assertEquals(TokenType.MINUS, tokens.get(3).tokenType());
        assertEquals(TokenType.LONG_LITERAL, tokens.get(4).tokenType());
        assertEquals("7L", tokens.get(4).text());
    }

    @Test
    void testArrayBrackets() {
        Lexer lexer = new Lexer("[]");
        List<Token> tokens = lexer.getTokens();

        assertEquals(3, tokens.size());
        assertEquals(TokenType.LBRACKET, tokens.get(0).tokenType());
        assertEquals(TokenType.RBRACKET, tokens.get(1).tokenType());
        assertEquals(TokenType.EOF, tokens.get(2).tokenType());
    }

    @Test
    void testDotOperator() {
        Lexer lexer = new Lexer("arr.length");
        List<Token> tokens = lexer.getTokens();

        assertEquals(4, tokens.size());
        assertEquals(TokenType.IDENTIFIER, tokens.get(0).tokenType());
        assertEquals("arr", tokens.get(0).text());
        assertEquals(TokenType.DOT, tokens.get(1).tokenType());
        assertEquals(TokenType.IDENTIFIER, tokens.get(2).tokenType());
        assertEquals("length", tokens.get(2).text());
    }

    @Test
    void testArrayDeclaration() {
        Lexer lexer = new Lexer("int[] arr = [1, 2, 3];");
        List<Token> tokens = lexer.getTokens();

        assertEquals(TokenType.INT, tokens.get(0).tokenType());
        assertEquals(TokenType.LBRACKET, tokens.get(1).tokenType());
        assertEquals(TokenType.RBRACKET, tokens.get(2).tokenType());
        assertEquals(TokenType.IDENTIFIER, tokens.get(3).tokenType());
        assertEquals(TokenType.ASSIGN, tokens.get(4).tokenType());
        assertEquals(TokenType.LBRACKET, tokens.get(5).tokenType());
        assertEquals(TokenType.NUMBER, tokens.get(6).tokenType());
        assertEquals(TokenType.COMMA, tokens.get(7).tokenType());
        assertEquals(TokenType.NUMBER, tokens.get(8).tokenType());
        assertEquals(TokenType.COMMA, tokens.get(9).tokenType());
        assertEquals(TokenType.NUMBER, tokens.get(10).tokenType());
        assertEquals(TokenType.RBRACKET, tokens.get(11).tokenType());
        assertEquals(TokenType.SEMICOLON, tokens.get(12).tokenType());
    }

    @Test
    void testWhileLoop() {
        Lexer lexer = new Lexer("while (x > 0) { x = x - 1; }");
        List<Token> tokens = lexer.getTokens();

        List<TokenType> types = tokens.stream()
                .map(Token::tokenType)
                .toList();

        assertEquals(List.of(
                TokenType.WHILE,
                TokenType.LPAREN,
                TokenType.IDENTIFIER,    // x
                TokenType.GREATER,
                TokenType.NUMBER,        // 0
                TokenType.RPAREN,
                TokenType.LBRACE,
                TokenType.IDENTIFIER,    // x
                TokenType.ASSIGN,
                TokenType.IDENTIFIER,    // x
                TokenType.MINUS,
                TokenType.NUMBER,        // 1
                TokenType.SEMICOLON,
                TokenType.RBRACE,
                TokenType.EOF
        ), types);

        assertEquals("while", tokens.get(0).text());
        assertEquals("x", tokens.get(2).text());
        assertEquals("0", tokens.get(4).text());
    }

    @Test
    void testForLoop() {
        Lexer lexer = new Lexer("for (int i = 0; i < 10; i = i + 1) { }");
        List<Token> tokens = lexer.getTokens();

        List<TokenType> types = tokens.stream()
                .map(Token::tokenType)
                .toList();

        assertEquals(List.of(
                TokenType.FOR,
                TokenType.LPAREN,
                TokenType.INT,
                TokenType.IDENTIFIER,    // i
                TokenType.ASSIGN,
                TokenType.NUMBER,        // 0
                TokenType.SEMICOLON,
                TokenType.IDENTIFIER,    // i
                TokenType.LESS,
                TokenType.NUMBER,        // 10
                TokenType.SEMICOLON,
                TokenType.IDENTIFIER,    // i
                TokenType.ASSIGN,
                TokenType.IDENTIFIER,    // i
                TokenType.PLUS,
                TokenType.NUMBER,        // 1
                TokenType.RPAREN,
                TokenType.LBRACE,
                TokenType.RBRACE,
                TokenType.EOF
        ), types);

        assertEquals("for", tokens.get(0).text());
        assertEquals("int", tokens.get(2).text());
        assertEquals("i", tokens.get(3).text());
        assertEquals("10", tokens.get(9).text());
    }

    @Test
    void testVoidKeyword() {
        Lexer lexer = new Lexer("void printNumber(int x) { return; }");
        List<Token> tokens = lexer.getTokens();

        assertEquals(TokenType.VOID, tokens.get(0).tokenType());
        assertEquals("void", tokens.get(0).text());
        assertEquals(TokenType.IDENTIFIER, tokens.get(1).tokenType());
        assertEquals("printNumber", tokens.get(1).text());
    }
}
