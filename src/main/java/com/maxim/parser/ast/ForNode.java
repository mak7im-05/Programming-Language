package com.maxim.parser.ast;

public class ForNode extends StatementNode {
    private final ASTNode initializer;
    private final ExpressionNode condition;
    private final ExpressionNode update;
    private final BlockNode body;

    public ForNode(ASTNode initializer, ExpressionNode condition, ExpressionNode update, BlockNode body) {
        this.initializer = initializer;
        this.condition = condition;
        this.update = update;
        this.body = body;
    }

    public ASTNode getInitializer() {
        return initializer;
    }

    public ExpressionNode getCondition() {
        return condition;
    }

    public ExpressionNode getUpdate() {
        return update;
    }

    public BlockNode getBody() {
        return body;
    }
}
