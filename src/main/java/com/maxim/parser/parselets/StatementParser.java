package com.maxim.parser.parselets;

import com.maxim.parser.Parser;
import com.maxim.parser.ast.StatementNode;

@FunctionalInterface
public interface StatementParser {
  StatementNode parse(Parser parser);
}
