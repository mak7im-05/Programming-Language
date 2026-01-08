package com.maxim.parser.parselets;

import com.maxim.lexer.Token;
import com.maxim.parser.Parser;
import com.maxim.parser.ast.ExpressionNode;

/**
 * Парсер для infix-выражений (бинарные операторы, вызовы функций).
 * Вызывается когда токен встречается после левого операнда.
 */
public interface InfixParser {
    ExpressionNode parse(Parser parser, ExpressionNode left, Token token);

    int getPrecedence();
}
