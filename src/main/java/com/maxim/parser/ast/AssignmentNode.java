package com.maxim.parser.ast;

public class AssignmentNode extends ExpressionNode {
  private final ExpressionNode target;
  private final ExpressionNode value;

  public AssignmentNode(ExpressionNode target, ExpressionNode value) {
    this.target = target;
    this.value = value;
  }

  public ExpressionNode getTarget() {
    return target;
  }

  public ExpressionNode getValue() {
    return value;
  }
}
