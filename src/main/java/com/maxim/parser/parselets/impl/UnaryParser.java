package com.maxim.parser.parselets.impl;

import com.maxim.lexer.Token;
import com.maxim.parser.Parser;
import com.maxim.parser.Precedence;
import com.maxim.parser.ast.ExpressionNode;
import com.maxim.parser.ast.UnaryNode;
import com.maxim.parser.parselets.PrefixParser;

public class UnaryParser implements PrefixParser {
  @Override
  public ExpressionNode parse(Parser parser, Token token) {
    ExpressionNode operand = parser.parseExpression(Precedence.UNARY);
    return new UnaryNode(token, operand);
  }
}
