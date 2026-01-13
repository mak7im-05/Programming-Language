package com.maxim.parser.parselets;

import com.maxim.lexer.Token;
import com.maxim.parser.Parser;
import com.maxim.parser.ast.ExpressionNode;

public interface InfixParser {
  ExpressionNode parse(Parser parser, ExpressionNode left, Token token);

  int getPrecedence();
}
