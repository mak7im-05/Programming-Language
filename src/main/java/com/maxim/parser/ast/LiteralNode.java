package com.maxim.parser.ast;

public class LiteralNode extends ExpressionNode {
    private final Object value;

    public LiteralNode(Object value) {
        this.value = value;
    }

    public Object getValue() {
        return value;
    }
}
