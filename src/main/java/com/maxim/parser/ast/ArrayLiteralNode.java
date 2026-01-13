package com.maxim.parser.ast;

import java.util.List;

public class ArrayLiteralNode extends ExpressionNode {
  private final List<LiteralNode> elements;

  public ArrayLiteralNode(List<LiteralNode> elements) {
    this.elements = elements;
  }

  public List<LiteralNode> getElements() {
    return elements;
  }
}
