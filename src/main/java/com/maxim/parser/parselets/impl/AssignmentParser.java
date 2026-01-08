package com.maxim.parser.parselets.impl;

import com.maxim.exception.ParserException;
import com.maxim.lexer.Token;
import com.maxim.parser.Precedence;
import com.maxim.parser.Parser;
import com.maxim.parser.ast.BinaryNode;
import com.maxim.parser.ast.ExpressionNode;
import com.maxim.parser.ast.IdentifierNode;
import com.maxim.parser.parselets.InfixParser;

/**
 * Парсит операцию присваивания: =
 * Присваивание является правоассоциативным оператором с низким приоритетом.
 */
public class AssignmentParser implements InfixParser {

    @Override
    public ExpressionNode parse(Parser parser, ExpressionNode left, Token token) {
        // Присваивание правоассоциативно, поэтому уменьшаем приоритет на 1
        ExpressionNode right = parser.parseExpression(Precedence.ASSIGNMENT - 1);
        
        // Проверяем, что левая часть - это идентификатор
        if (!(left instanceof IdentifierNode)) {
            throw new ParserException(token, "Invalid assignment target.");
        }
        
        return new BinaryNode(left, token, right);
    }

    @Override
    public int getPrecedence() {
        return Precedence.ASSIGNMENT;
    }
}
