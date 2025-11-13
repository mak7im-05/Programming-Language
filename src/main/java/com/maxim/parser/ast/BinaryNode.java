package com.maxim.parser.ast;

import com.maxim.lexer.Token;

public class BinaryNode extends ExpressionNode {
    private final ExpressionNode left;
    private final Token operator;
    private final ExpressionNode right;

    public BinaryNode(ExpressionNode left, Token operator, ExpressionNode right) {
        this.left = left;
        this.operator = operator;
        this.right = right;
    }

    public ExpressionNode getLeft() {
        return left;
    }

    public Token getOperator() {
        return operator;
    }

    public ExpressionNode getRight() {
        return right;
    }
}
