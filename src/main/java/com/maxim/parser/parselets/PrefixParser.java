package com.maxim.parser.parselets;

import com.maxim.lexer.Token;
import com.maxim.parser.Parser;
import com.maxim.parser.ast.ExpressionNode;

@FunctionalInterface
public interface PrefixParser {
  ExpressionNode parse(Parser parser, Token token);
}
