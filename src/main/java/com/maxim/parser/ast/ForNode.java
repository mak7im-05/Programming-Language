package com.maxim.parser.ast;

public class ForNode extends StatementNode {
    private final ASTNode initializer;
    private final ExpressionNode condition;
    private final ExpressionNode increment;
    private final BlockNode body;

    public ForNode(ASTNode initializer, ExpressionNode condition, ExpressionNode increment, BlockNode body) {
        this.initializer = initializer;
        this.condition = condition;
        this.increment = increment;
        this.body = body;
    }

    public ASTNode getInitializer() {
        return initializer;
    }

    public ExpressionNode getCondition() {
        return condition;
    }

    public ExpressionNode getIncrement() {
        return increment;
    }

    public BlockNode getBody() {
        return body;
    }
}
