package com.maxim.parser.parselets.impl;

import com.maxim.lexer.Token;
import com.maxim.lexer.TokenType;
import com.maxim.parser.Parser;
import com.maxim.parser.ast.ExpressionNode;
import com.maxim.parser.parselets.PrefixParser;

public class GroupParser implements PrefixParser {
  @Override
  public ExpressionNode parse(Parser parser, Token token) {
    ExpressionNode expr = parser.parseExpression();
    parser.consume(TokenType.RPAREN, "Expect ')' after expression.");
    return expr;
  }
}
