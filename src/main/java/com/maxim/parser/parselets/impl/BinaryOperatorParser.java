package com.maxim.parser.parselets.impl;

import com.maxim.lexer.Token;
import com.maxim.parser.parselets.InfixParser;
import com.maxim.parser.Parser;
import com.maxim.parser.ast.BinaryNode;
import com.maxim.parser.ast.ExpressionNode;

/**
 * Парсит бинарные операторы: +, -, *, /, ==, и т.д.
 */
public class BinaryOperatorParser implements InfixParser {
    private final int precedence;
    private final boolean rightAssociative;

    public BinaryOperatorParser(int precedence, boolean rightAssociative) {
        this.precedence = precedence;
        this.rightAssociative = rightAssociative;
    }

    public BinaryOperatorParser(int precedence) {
        this(precedence, false);
    }

    @Override
    public ExpressionNode parse(Parser parser, ExpressionNode left, Token token) {
        // Для правоассоциативных операторов уменьшаем приоритет на 1
        int nextPrecedence = rightAssociative ? precedence - 1 : precedence;
        ExpressionNode right = parser.parseExpression(nextPrecedence);
        return new BinaryNode(left, token, right);
    }

    @Override
    public int getPrecedence() {
        return precedence;
    }
}
