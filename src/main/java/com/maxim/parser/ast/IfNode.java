package com.maxim.parser.ast;

public class IfNode extends StatementNode {
    private final ExpressionNode condition;
    private final BlockNode thenBranch;
    private final BlockNode elseBranch;


    public IfNode(ExpressionNode condition, BlockNode thenBranch, BlockNode elseBranch) {
        this.condition = condition;
        this.thenBranch = thenBranch;
        this.elseBranch = elseBranch;
    }

    public ExpressionNode getCondition() {
        return condition;
    }

    public BlockNode getThenBranch() {
        return thenBranch;
    }

    public BlockNode getElseBranch() {
        return elseBranch;
    }
}