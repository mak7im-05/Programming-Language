package com.maxim.parser;

import com.maxim.exception.ParserException;
import com.maxim.lexer.Token;
import com.maxim.lexer.TokenType;
import com.maxim.parser.ast.*;

import java.util.ArrayList;
import java.util.List;

public class Parser {
    private final List<Token> tokens;
    private int current = 0;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
    }

    public ProgramNode parseProgram() {
        List<ASTNode> nodes = new ArrayList<>();
        while (!isAtEnd()) {
            nodes.add(parseDeclaration());
        }
        return new ProgramNode(nodes);
    }

    private ASTNode parseDeclaration() {
        try {
            if (check(TokenType.INT, TokenType.STRING, TokenType.BOOL)) {
                Token typeToken = advance();

                if (check(TokenType.IDENTIFIER) && peekNext().tokenType() == TokenType.LPAREN) {
                    return parseFunction(typeToken);
                } else {
                    return parseVarDecl(typeToken);
                }
            }
            return parseStatement();
        } catch (ParserException e) {
            synchronize();
            return null;
        }
    }

    private FunctionNode parseFunction(Token returnType) {
        Token name = consume(new TokenType[]{TokenType.IDENTIFIER}, "Expect function name.");

        consume(new TokenType[]{TokenType.LPAREN}, "Expect '(' after function name.");

        List<ParameterNode> params = new ArrayList<>();
        if (!check(TokenType.RPAREN)) {
            do {
                Token paramType = consume(new TokenType[]{TokenType.INT, TokenType.STRING, TokenType.BOOL}, "Expect parameter type.");
                Token paramName = consume(new TokenType[]{TokenType.IDENTIFIER}, "Expect parameter name.");
                params.add(new ParameterNode(paramType.tokenType(), paramName.text()));
            } while (match(TokenType.COMMA));
        }

        consume(new TokenType[]{TokenType.RPAREN}, "Expect ')' after parameters.");

        BlockNode body = parseBlock();

        return new FunctionNode(name.text(), returnType.text(), params, body);
    }


    private BlockNode parseBlock() {
        consume(TokenType.LBRACE, "Expect '{' to start block.");
        List<StatementNode> statements = new ArrayList<>();
        while (!check(TokenType.RBRACE) && !isAtEnd()) {
            statements.add((StatementNode) parseDeclaration());
        }
        consume(TokenType.RBRACE, "Expect '}' after block.");
        return new BlockNode(statements);
    }

    private StatementNode parseStatement() {
        if (match(TokenType.INT, TokenType.STRING, TokenType.BOOL))
            return parseVarDecl(previous());

        if (match(TokenType.IF)) return parseIfStmt();
        if (match(TokenType.WHILE)) return parseWhileStmt();
        if (match(TokenType.FOR)) return parseForStmt();
        if (match(TokenType.RETURN)) return parseReturnStmt();

        return parseExprStatement();
    }


    private VariableNode parseVarDecl(Token typeToken) {
        Token name = consume(TokenType.IDENTIFIER, "Expect variable name after type.");

        ExpressionNode initializer = null;
        if (match(TokenType.ASSIGN)) {
            initializer = parseExpression();
        }

        consume(TokenType.SEMICOLON, "Expect ';' after variable declaration.");

        return new VariableNode(typeToken.text(), name.text(), initializer);
    }

    private VariableNode parseVarDeclWithoutSemicolon(Token typeToken) {
        Token name = consume(TokenType.IDENTIFIER, "Expect variable name after type.");

        ExpressionNode initializer = null;
        if (match(TokenType.ASSIGN)) {
            initializer = parseExpression();
        }

        return new VariableNode(typeToken.text(), name.text(), initializer);
    }


    private IfNode parseIfStmt() {
        consume(TokenType.LPAREN, "Expect '(' after 'if'.");
        ExpressionNode condition = parseExpression();
        consume(TokenType.RPAREN, "Expect ')' after if condition.");
        BlockNode thenBranch = parseBlock();
        BlockNode elseBranch = null;
        if (match(TokenType.ELSE)) {
            elseBranch = parseBlock();
        }
        return new IfNode(condition, thenBranch, elseBranch);
    }

    private WhileNode parseWhileStmt() {
        consume(TokenType.LPAREN, "Expect '(' after 'while'.");
        ExpressionNode condition = parseExpression();
        consume(TokenType.RPAREN, "Expect ')' after while condition.");
        BlockNode body = parseBlock();
        return new WhileNode(condition, body);
    }

    private ForNode parseForStmt() {
        consume(TokenType.LPAREN, "Expect '(' after 'for'.");

        ASTNode initializer = null;
        if (match(TokenType.SEMICOLON)) {
            initializer = null;
        } else if (match(TokenType.INT, TokenType.STRING, TokenType.BOOL)) {
            initializer = parseVarDeclWithoutSemicolon(previous());
            consume(TokenType.SEMICOLON, "Expect ';' after for loop initializer.");
        } else {
            ExpressionNode expr = parseExpression();
            consume(TokenType.SEMICOLON, "Expect ';' after for loop initializer.");
            initializer = new ExpressionStatementNode(expr);
        }

        ExpressionNode condition = null;
        if (!check(TokenType.SEMICOLON)) {
            condition = parseExpression();
        }
        consume(TokenType.SEMICOLON, "Expect ';' after for loop condition.");

        ExpressionNode increment = null;
        if (!check(TokenType.RPAREN)) {
            increment = parseExpression();
        }
        consume(TokenType.RPAREN, "Expect ')' after for clauses.");

        BlockNode body = parseBlock();

        return new ForNode(initializer, condition, increment, body);
    }

    private ReturnNode parseReturnStmt() {
        ExpressionNode value = parseExpression();
        consume(TokenType.SEMICOLON, "Expect ';' after return value.");
        return new ReturnNode(value);
    }

    private ExpressionStatementNode parseExprStatement() {
        ExpressionNode expr = parseExpression();
        consume(TokenType.SEMICOLON, "Expect ';' after expression.");
        return new ExpressionStatementNode(expr);
    }

    private ExpressionNode parseExpression() {
        return parseAssignment();
    }

    private ExpressionNode parseAssignment() {
        ExpressionNode expr = parseLogicOr();

        if (match(TokenType.ASSIGN)) {
            Token equals = previous();
            ExpressionNode value = parseAssignment();

            if (expr instanceof IdentifierNode) {
                return new BinaryNode(expr, equals, value);
            }

            throw new ParserException(equals, "Invalid assignment target.");
        }

        return expr;
    }

    private ExpressionNode parseLogicOr() {
        ExpressionNode expr = parseLogicAnd();
        while (match(TokenType.OR)) {
            Token op = previous();
            ExpressionNode right = parseLogicAnd();
            expr = new BinaryNode(expr, op, right);
        }
        return expr;
    }

    private ExpressionNode parseLogicAnd() {
        ExpressionNode expr = parseEquality();
        while (match(TokenType.AND)) {
            Token op = previous();
            ExpressionNode right = parseEquality();
            expr = new BinaryNode(expr, op, right);
        }
        return expr;
    }

    private ExpressionNode parseEquality() {
        ExpressionNode expr = parseComparison();
        while (match(TokenType.EQUAL, TokenType.NOT_EQUAL)) {
            Token op = previous();
            ExpressionNode right = parseComparison();
            expr = new BinaryNode(expr, op, right);
        }
        return expr;
    }

    private ExpressionNode parseComparison() {
        ExpressionNode expr = parseTerm();
        while (match(TokenType.LESS, TokenType.LESS_EQUAL, TokenType.GREATER, TokenType.GREATER_EQUAL)) {
            Token op = previous();
            ExpressionNode right = parseTerm();
            expr = new BinaryNode(expr, op, right);
        }
        return expr;
    }

    private ExpressionNode parseTerm() {
        ExpressionNode expr = parseFactor();
        while (match(TokenType.PLUS, TokenType.MINUS)) {
            Token op = previous();
            ExpressionNode right = parseFactor();
            expr = new BinaryNode(expr, op, right);
        }
        return expr;
    }

    private ExpressionNode parseFactor() {
        ExpressionNode expr = parseUnary();
        while (match(TokenType.STAR, TokenType.SLASH, TokenType.PERCENT)) {
            Token op = previous();
            ExpressionNode right = parseUnary();
            expr = new BinaryNode(expr, op, right);
        }
        return expr;
    }

    private ExpressionNode parseUnary() {
        if (match(TokenType.NOT, TokenType.MINUS)) {
            Token op = previous();
            ExpressionNode right = parseUnary();
            return new UnaryNode(op, right);
        }
        return parseCallOrPrimary();
    }

    private ExpressionNode parseCallOrPrimary() {
        if (match(TokenType.NUMBER)) return new LiteralNode(Integer.parseInt(previous().text()));
        if (match(TokenType.TRUE)) return new LiteralNode(true);
        if (match(TokenType.FALSE)) return new LiteralNode(false);
        if (match(TokenType.IDENTIFIER)) {
            Token ident = previous();
            if (match(TokenType.LPAREN)) {
                List<ExpressionNode> args = new ArrayList<>();
                if (!check(TokenType.RPAREN)) {
                    do {
                        args.add(parseExpression());
                    } while (match(TokenType.COMMA));
                }
                consume(TokenType.RPAREN, "Expect ')' after arguments.");
                return new CallNode(new IdentifierNode(ident.text()), args);
            } else {
                return new IdentifierNode(ident.text());
            }
        }
        if (match(TokenType.LPAREN)) {
            ExpressionNode expr = parseExpression();
            consume(TokenType.RPAREN, "Expect ')' after expression.");
            return expr;
        }
        throw error(peek(), "Expect expression.");
    }

    private boolean match(TokenType... types) {
        for (TokenType t : types) {
            if (check(t)) {
                advance();
                return true;
            }
        }
        return false;
    }

    private boolean check(TokenType type) {
        if (isAtEnd()) return false;
        return peek().tokenType() == type;
    }

    private boolean check(TokenType... types) {
        if (isAtEnd()) return false;
        for (TokenType type : types) {
            if (peek().tokenType() == type) return true;
        }
        return false;
    }

    private Token advance() {
        if (!isAtEnd()) current++;
        return previous();
    }

    private boolean isAtEnd() {
        return peek().tokenType() == TokenType.EOF;
    }

    private Token peek() {
        return tokens.get(current);
    }

    private Token peekNext() {
        if (current + 1 >= tokens.size()) return tokens.getLast();
        return tokens.get(current + 1);
    }

    private Token previous() {
        return tokens.get(current - 1);
    }

    private Token consume(TokenType type, String message) {
        if (check(type)) return advance();
        throw error(peek(), message);
    }

    private Token consume(TokenType[] types, String message) {
        for (TokenType type : types) {
            if (check(type)) return advance();
        }
        throw error(peek(), message);
    }

    private ParserException error(Token token, String message) {
        //TODO add logs
        throw new ParserException(token, message);
    }

    private void synchronize() {
        advance();
        while (!isAtEnd()) {
            if (previous().tokenType() == TokenType.SEMICOLON) return;
            switch (peek().tokenType()) {
                case INT:
                case STRING:
                case BOOL:
                case IF:
                case FOR:
                case WHILE:
                case RETURN:
                    return;
            }

            advance();
        }
    }
}


