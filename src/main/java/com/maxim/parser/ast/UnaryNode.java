package com.maxim.parser.ast;

import com.maxim.lexer.Token;

public class UnaryNode extends ExpressionNode {
    private final Token operator;
    private final ExpressionNode operand;

    public UnaryNode(Token operator, ExpressionNode operand) {
        this.operator = operator;
        this.operand = operand;
    }
}
