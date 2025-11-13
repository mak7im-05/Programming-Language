package com.maxim.parser.ast;

public class VariableNode extends StatementNode {
    private final String type;
    private final String name;
    private final ExpressionNode initializer;

    public VariableNode(String type, String name, ExpressionNode initializer) {
        this.type = type;
        this.name = name;
        this.initializer = initializer;
    }

    @Override
    public String toString() {
        return "VariableNode{" +
                "type='" + type + '\'' +
                ", name='" + name + '\'' +
                ", initializer=" + initializer +
                '}';
    }

    public String getType() {
        return type;
    }

    public String getName() {
        return name;
    }

    public ExpressionNode getInitializer() {
        return initializer;
    }
}
