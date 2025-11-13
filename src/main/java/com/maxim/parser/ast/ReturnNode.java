package com.maxim.parser.ast;

public class ReturnNode extends StatementNode {
    private final ExpressionNode value;

    public ReturnNode(ExpressionNode value) {
        this.value = value;
    }

    public ExpressionNode getValue() {
        return value;
    }
}
