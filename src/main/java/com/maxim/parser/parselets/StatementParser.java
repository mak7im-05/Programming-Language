package com.maxim.parser.parselets;

import com.maxim.parser.Parser;
import com.maxim.parser.ast.StatementNode;

/**
 * Парсер для statement'ов (if, return, while, и т.д.).
 * Вызывается когда соответствующий ключевой токен встречается в начале statement'а.
 */
@FunctionalInterface
public interface StatementParser {
    StatementNode parse(Parser parser);
}
