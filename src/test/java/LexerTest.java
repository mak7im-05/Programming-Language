import com.maxim.lexer.Lexer;
import com.maxim.lexer.Token;
import com.maxim.lexer.TokenType;
import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LexerTest {

    @Test
    void testSimpleOperators() {
        Lexer lexer = new Lexer("+-*/%==!=<><=>=;");
        List<Token> tokens = lexer.getTokens();

        assertEquals(TokenType.PLUS, tokens.get(0).tokenType());
        assertEquals(TokenType.MINUS, tokens.get(1).tokenType());
        assertEquals(TokenType.STAR, tokens.get(2).tokenType());
        assertEquals(TokenType.SLASH, tokens.get(3).tokenType());
        assertEquals(TokenType.PERCENT, tokens.get(4).tokenType());
        assertEquals(TokenType.EQUAL_EQUAL, tokens.get(5).tokenType());
        assertEquals(TokenType.NOT_EQUAL, tokens.get(6).tokenType());
        assertEquals(TokenType.LESS, tokens.get(7).tokenType());
        assertEquals(TokenType.GREATER, tokens.get(8).tokenType());
        assertEquals(TokenType.LESS_EQUAL, tokens.get(9).tokenType());
        assertEquals(TokenType.GREATER_EQUAL, tokens.get(10).tokenType());
        assertEquals(TokenType.SEMICOLON, tokens.get(11).tokenType());
    }

    @Test
    void testIdentifiersAndKeywords() {
        Lexer lexer = new Lexer("int x = 42; bool flag = true;");
        List<Token> tokens = lexer.getTokens();

        assertEquals(TokenType.INT, tokens.get(0).tokenType());
        assertEquals(TokenType.IDENTIFIER, tokens.get(1).tokenType());
        assertEquals(TokenType.EQUAL, tokens.get(2).tokenType());
        assertEquals(TokenType.NUMBER, tokens.get(3).tokenType());
        assertEquals(TokenType.SEMICOLON, tokens.get(4).tokenType());

        assertEquals(TokenType.BOOL, tokens.get(5).tokenType());
        assertEquals(TokenType.IDENTIFIER, tokens.get(6).tokenType());
        assertEquals(TokenType.EQUAL, tokens.get(7).tokenType());
        assertEquals(TokenType.TRUE, tokens.get(8).tokenType());
        assertEquals(TokenType.SEMICOLON, tokens.get(9).tokenType());
    }

    @Test
    void testCommentsAreIgnored() {
        Lexer lexer = new Lexer("int x = 5; // comment\nx = 10; /* block */");
        List<Token> tokens = lexer.getTokens();

        assertTrue(tokens.stream().noneMatch(t -> t.lexeme().contains("comment")));
        assertTrue(tokens.stream().noneMatch(t -> t.lexeme().contains("block")));

        assertEquals(TokenType.INT, tokens.get(0).tokenType());
        assertEquals(TokenType.IDENTIFIER, tokens.get(1).tokenType());
        assertEquals(TokenType.EQUAL, tokens.get(2).tokenType());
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
                new Token(TokenType.INT, "int", null, 1, 1),
                new Token(TokenType.IDENTIFIER, "add", null, 1, 5),
                new Token(TokenType.LPAREN, "(", null, 1, 8),
                new Token(TokenType.INT, "int", null, 1, 9),
                new Token(TokenType.IDENTIFIER, "a", null, 1, 13),
                new Token(TokenType.COMMA, ",", null, 1, 14),
                new Token(TokenType.INT, "int", null, 1, 16),
                new Token(TokenType.IDENTIFIER, "b", null, 1, 20),
                new Token(TokenType.RPAREN, ")", null, 1, 21),
                new Token(TokenType.LBRACE, "{", null, 1, 23),
                new Token(TokenType.RETURN, "return", null, 2, 5),
                new Token(TokenType.IDENTIFIER, "a", null, 2, 12),
                new Token(TokenType.PLUS, "+", null, 2, 14),
                new Token(TokenType.IDENTIFIER, "b", null, 2, 16),
                new Token(TokenType.SEMICOLON, ";", null, 2, 17),
                new Token(TokenType.RBRACE, "}", null, 3, 1),
                new Token(TokenType.EOF, "", null, 3, 2)
        };

        assertEquals(expected.length, tokens.size(), "Количество токенов не совпадает");

        for (int i = 0; i < expected.length; i++) {
            Token exp = expected[i];
            Token actual = tokens.get(i);
            assertEquals(exp.tokenType(), actual.tokenType(), "Тип токена не совпадает на позиции " + i);
            assertEquals(exp.lexeme(), actual.lexeme(), "Lexeme не совпадает на позиции " + i);
            assertEquals(exp.literal(), actual.literal(), "Literal не совпадает на позиции " + i);
            assertEquals(exp.line(), actual.line(), "Line не совпадает на позиции " + i);
            assertEquals(exp.column(), actual.column(), "Column не совпадает на позиции " + i);
        }
    }

    @Test
    void testStringToken() {
        Lexer lexer = new Lexer("\"Hello, world!\"");
        List<Token> tokens = lexer.getTokens();

        assertEquals(2, tokens.size());
        assertEquals(TokenType.STRING, tokens.get(0).tokenType());
        assertEquals("Hello, world!", tokens.get(0).literal());
        assertEquals(TokenType.EOF, tokens.get(1).tokenType());
    }
}
