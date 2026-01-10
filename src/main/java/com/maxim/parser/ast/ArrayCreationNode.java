package com.maxim.parser.ast;

public class ArrayCreationNode extends ExpressionNode {
    private final String elementType;
    private final ExpressionNode sizeExpression;

    public ArrayCreationNode(String elementType, ExpressionNode sizeExpression) {
        this.elementType = elementType;
        this.sizeExpression = sizeExpression;
    }

    public String getElementType() {
        return elementType;
    }

    public ExpressionNode getSizeExpression() {
        return sizeExpression;
    }
}
