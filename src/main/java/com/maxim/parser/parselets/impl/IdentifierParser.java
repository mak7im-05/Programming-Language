package com.maxim.parser.parselets.impl;

import com.maxim.lexer.Token;
import com.maxim.parser.Parser;
import com.maxim.parser.ast.ExpressionNode;
import com.maxim.parser.ast.IdentifierNode;
import com.maxim.parser.parselets.PrefixParser;

public class IdentifierParser implements PrefixParser {
  @Override
  public ExpressionNode parse(Parser parser, Token token) {
    return new IdentifierNode(token.text());
  }
}
