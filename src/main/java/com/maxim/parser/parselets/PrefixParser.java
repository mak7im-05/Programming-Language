package com.maxim.parser.parselets;

import com.maxim.lexer.Token;
import com.maxim.parser.Parser;
import com.maxim.parser.ast.ExpressionNode;

/**
 * Парсер для prefix-выражений (литералы, идентификаторы, унарные операторы, скобки).
 * Вызывается когда токен встречается в начале выражения.
 */
@FunctionalInterface
public interface PrefixParser {
    ExpressionNode parse(Parser parser, Token token);
}
