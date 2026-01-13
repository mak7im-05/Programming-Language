package com.maxim.parser.parselets.impl;

import com.maxim.exception.ParserException;
import com.maxim.lexer.Token;
import com.maxim.parser.Parser;
import com.maxim.parser.Precedence;
import com.maxim.parser.ast.ArrayAccessNode;
import com.maxim.parser.ast.AssignmentNode;
import com.maxim.parser.ast.ExpressionNode;
import com.maxim.parser.ast.IdentifierNode;
import com.maxim.parser.parselets.InfixParser;

public class AssignmentParser implements InfixParser {
  @Override
  public ExpressionNode parse(Parser parser, ExpressionNode left, Token token) {
    ExpressionNode right = parser.parseExpression(Precedence.ASSIGNMENT - 1);
    if (!(left instanceof IdentifierNode) && !(left instanceof ArrayAccessNode)) {
      throw new ParserException(token, "Invalid assignment target.");
    }
    return new AssignmentNode(left, right);
  }

  @Override
  public int getPrecedence() {
    return Precedence.ASSIGNMENT;
  }
}
