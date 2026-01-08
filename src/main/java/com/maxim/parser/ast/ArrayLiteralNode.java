package com.maxim.parser.ast;

import java.util.List;

/**
 * Литерал массива: [1, 2, 3]
 */
public class ArrayLiteralNode extends ExpressionNode {
    private final List<ExpressionNode> elements;

    public ArrayLiteralNode(List<ExpressionNode> elements) {
        this.elements = elements;
    }

    public List<ExpressionNode> getElements() {
        return elements;
    }
}
